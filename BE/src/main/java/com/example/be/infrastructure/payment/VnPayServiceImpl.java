package com.example.be.infrastructure.payment;

import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.dto.PaymentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class VnPayServiceImpl implements PaymentService {

    @Value("${vnpay.tmn_code}")
    private String tmnCode;

    @Value("${vnpay.hash_secret}")
    private String hashSecret;

    @Value("${vnpay.url}")
    private String vnpUrl;

    @Value("${app.base_url}")
    private String baseUrl;

    @Value("${vnpay.client_ip}")
    private String clientIp;

    @Value("${app.api_prefix}")
    private String apiPrefix;

    @Value("${allowed.origin:}")
    private String allowedOrigin;

    @Value("${app.frontend_url:}")
    private String frontendUrl;

    @Override
    public String createPaymentUrl(PaymentRequest request) {
        // SECURITY FIX: Validate input parameters
        validatePaymentRequest(request);

        log.info("Generating VNPay URL for order: {}", request.getOrderId());

        String vnp_Version = "2.1.0";
        String vnp_Command = "pay";
        String vnp_TmnCode = getEffectiveTmnCode();

        // POS frontend needs VNPay to return to the browser origin so it can verify
        // the callback and only then finalize the invoice.
        String returnUrl = request.getReturnUrl() != null && !request.getReturnUrl().isBlank()
                ? validateAndNormalizeReturnUrl(request.getReturnUrl().trim())
                : baseUrl + apiPrefix + "/payment/vnpay-callback";

        // VNPay amount is multiplied by 100
        long amount = request.getAmount().multiply(new BigDecimal(100)).longValue();

        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", vnp_Version);
        vnp_Params.put("vnp_Command", vnp_Command);
        vnp_Params.put("vnp_TmnCode", vnp_TmnCode);
        vnp_Params.put("vnp_Amount", String.valueOf(amount));
        vnp_Params.put("vnp_CurrCode", "VND");
        vnp_Params.put("vnp_TxnRef", request.getOrderId());
        vnp_Params.put("vnp_OrderInfo", request.getOrderInfo());
        vnp_Params.put("vnp_OrderType", "other");
        vnp_Params.put("vnp_Locale", "vn");
        vnp_Params.put("vnp_ReturnUrl", returnUrl);
        vnp_Params.put("vnp_IpAddr", clientIp != null && !clientIp.isBlank() ? clientIp : "127.0.0.1");

        TimeZone tz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        Calendar cld = Calendar.getInstance(tz);
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        formatter.setTimeZone(tz);
        String vnp_CreateDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        cld.add(Calendar.MINUTE, 30);
        String vnp_ExpireDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        for (String fieldName : fieldNames) {
            String fieldValue = vnp_Params.get(fieldName);
            if (fieldValue != null && !fieldValue.isBlank()) {
                if (!hashData.isEmpty()) {
                    hashData.append('&');
                    query.append('&');
                }
                hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8));
                query.append(URLEncoder.encode(fieldName, StandardCharsets.UTF_8)).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8));
            }
        }

        String queryUrl = query.toString();
        String vnp_SecureHash = hmacSHA512(getEffectiveHashSecret(), hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;

        return getEffectiveVnpUrl() + "?" + queryUrl;
    }

    /**
     * Validates payment request parameters before sending to VNPay
     * SECURITY: Prevents invalid or malicious payment requests
     */
    private void validatePaymentRequest(PaymentRequest request) {
        // Validate Order ID
        if (request.getOrderId() == null || request.getOrderId().trim().isEmpty()) {
            throw new IllegalArgumentException("Order ID cannot be empty");
        }

        if (request.getOrderId().length() > 100) {
            throw new IllegalArgumentException("Order ID exceeds maximum length");
        }

        // Validate Amount
        if (request.getAmount() == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }

        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than 0");
        }

        // VNPay maximum amount limit (1,000,000,000 VND)
        BigDecimal maxAmount = new BigDecimal("1000000000.00");
        if (request.getAmount().compareTo(maxAmount) > 0) {
            throw new IllegalArgumentException("Tổng số tiền thanh toán (" + String.format("%,.0f", request.getAmount()) + " VNĐ) vượt quá giới hạn giao dịch tối đa của VNPay (1,000,000,000 VNĐ). Vui lòng thử sản phẩm có giá trị dưới 1 tỷ VNĐ.");
        }

        // Validate Order Info
        if (request.getOrderInfo() == null || request.getOrderInfo().trim().isEmpty()) {
            throw new IllegalArgumentException("Order info cannot be empty");
        }

        if (request.getOrderInfo().length() > 1000) {
            throw new IllegalArgumentException("Order info exceeds maximum length");
        }

        log.info("Payment request validation successful for order: {} with amount: {}",
                request.getOrderId(), request.getAmount());
    }

    /**
     * Prevents open redirect via arbitrary vnp_ReturnUrl values.
     * Supports trusted web origins (http/https) and AeroStride mobile deep links
     * (bridged through /payment/vnpay-mobile-callback so VNPay can redirect cleanly).
     */
    String validateAndNormalizeReturnUrl(String rawReturnUrl) {
        if (rawReturnUrl == null || rawReturnUrl.isBlank() || rawReturnUrl.contains("\r") || rawReturnUrl.contains("\n")) {
            throw new IllegalArgumentException("Return URL không hợp lệ");
        }
        final URI uri;
        try {
            uri = URI.create(rawReturnUrl);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Return URL không hợp lệ");
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Return URL không hợp lệ");
        }
        String lowerScheme = scheme.toLowerCase(Locale.ROOT);
        if ("aerostride".equals(lowerScheme)) {
            if ((host == null || host.isBlank()) && (uri.getPath() == null || uri.getPath().isBlank())) {
                throw new IllegalArgumentException("Deep-link Return URL không hợp lệ");
            }
            return buildMobileBridgeCallbackUrl();
        }
        if ("exp".equals(lowerScheme)) {
            if (host == null || !isLocalDevHost(host.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Expo Return URL chỉ hỗ trợ máy chủ phát triển cục bộ");
            }
            return buildMobileBridgeCallbackUrl();
        }
        if (host == null) {
            throw new IllegalArgumentException("Return URL không hợp lệ");
        }
        if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
            throw new IllegalArgumentException("Return URL chỉ hỗ trợ giao thức http hoặc https");
        }
        if (!isAllowedReturnHost(host.toLowerCase(Locale.ROOT), uri)) {
            throw new IllegalArgumentException("Return URL không thuộc tên miền được phép");
        }
        return rawReturnUrl;
    }

    private String buildMobileBridgeCallbackUrl() {
        String normalizedBase = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "http://localhost:8080";
        String normalizedPrefix = apiPrefix != null ? apiPrefix : "/api/v1";
        if (!normalizedPrefix.startsWith("/")) {
            normalizedPrefix = "/" + normalizedPrefix;
        }
        return normalizedBase + normalizedPrefix + "/payment/vnpay-mobile-callback";
    }

    private boolean isLocalDevHost(String host) {
        return "localhost".equals(host)
                || "127.0.0.1".equals(host)
                || "10.0.2.2".equals(host)
                || host.startsWith("192.168.")
                || host.startsWith("10.");
    }

    private boolean isAllowedReturnHost(String host, URI candidate) {
        if ("localhost".equals(host) || "127.0.0.1".equals(host)
                || "aerostride.me".equals(host) || host.endsWith(".aerostride.me")
                || (host.startsWith("aerostride") && host.endsWith(".onrender.com"))) {
            return true;
        }
        if (matchesConfiguredOrigin(baseUrl, candidate) || matchesConfiguredOrigin(frontendUrl, candidate)) {
            return true;
        }
        if (allowedOrigin != null && !allowedOrigin.isBlank()) {
            for (String origin : allowedOrigin.split(",")) {
                if (matchesConfiguredOrigin(origin.trim(), candidate)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean matchesConfiguredOrigin(String configured, URI candidate) {
        if (configured == null || configured.isBlank()) {
            return false;
        }
        try {
            URI allowed = URI.create(configured);
            return allowed.getHost() != null
                    && allowed.getHost().equalsIgnoreCase(candidate.getHost())
                    && (allowed.getPort() == -1 || allowed.getPort() == candidate.getPort());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public boolean verifyPayment(Map<String, String> params) {
        log.info("Verifying VNPay signature");

        // Extract secure hash before removing it from params
        String vnp_SecureHash = params.get("vnp_SecureHash");
        if (vnp_SecureHash == null || vnp_SecureHash.isEmpty()) {
            log.error("VNPay secure hash is missing from callback");
            return false;
        }

        String effectiveSecret = getEffectiveHashSecretOrNull();
        if (effectiveSecret == null) {
            log.error("VNPay hash_secret is not configured");
            return false;
        }

        // Create a copy of params to avoid modifying the original
        Map<String, String> paramsCopy = new HashMap<>(params);
        paramsCopy.remove("vnp_SecureHashType");
        paramsCopy.remove("vnp_SecureHash");

        List<String> fieldNames = new ArrayList<>(paramsCopy.keySet());
        Collections.sort(fieldNames);

        StringBuilder hashData = new StringBuilder();
        for (String fieldName : fieldNames) {
            String fieldValue = paramsCopy.get(fieldName);
            if (fieldValue != null && !fieldValue.isBlank()) {
                if (!hashData.isEmpty()) {
                    hashData.append('&');
                }
                hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.UTF_8));
            }
        }

        String checkSum = hmacSHA512(effectiveSecret, hashData.toString());
        byte[] expectedHash = checkSum.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] providedHash = vnp_SecureHash.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        boolean isValid = MessageDigest.isEqual(expectedHash, providedHash);

        if (!isValid) {
            log.warn("VNPay signature verification failed for txnRef={}", params.get("vnp_TxnRef"));
        } else {
            log.info("VNPay signature verification successful");
        }

        return isValid;
    }

    private String getEffectiveTmnCode() {
        if (tmnCode != null && !tmnCode.isBlank() && !tmnCode.contains("your_vnp_")) {
            return tmnCode.trim();
        }
        throw new IllegalStateException("VNPay TMN Code (vnpay.tmn_code) is not configured");
    }

    private String getEffectiveHashSecret() {
        String secret = getEffectiveHashSecretOrNull();
        if (secret != null) {
            return secret;
        }
        throw new IllegalStateException("VNPay Hash Secret (vnpay.hash_secret) is not configured");
    }

    private String getEffectiveHashSecretOrNull() {
        if (hashSecret != null && !hashSecret.isBlank() && !hashSecret.contains("your_vnp_")) {
            return hashSecret.trim();
        }
        return null;
    }

    private String getEffectiveVnpUrl() {
        if (vnpUrl != null && !vnpUrl.isBlank() && !vnpUrl.contains("your_vnp_")) {
            return vnpUrl.trim();
        }
        return "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    }

    private String hmacSHA512(final String key, final String data) {
        try {
            if (key == null || data == null) {
                return "";
            }
            final Mac hmac512 = Mac.getInstance("HmacSHA512");
            byte[] hmacKeyBytes = key.getBytes(StandardCharsets.UTF_8);
            final SecretKeySpec secretKeySpec = new SecretKeySpec(hmacKeyBytes, "HmacSHA512");
            hmac512.init(secretKeySpec);
            byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
            byte[] result = hmac512.doFinal(dataBytes);
            StringBuilder sb = new StringBuilder(2 * result.length);
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception ex) {
            log.error("Error hashing VNPay request: {}", ex.getMessage());
            return "";
        }
    }
}
