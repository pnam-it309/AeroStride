package com.example.be.core.payment.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.common.service.IdempotencyService;
import com.example.be.core.payment.PaymentOrderFinalizer;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.core.payment.dto.PaymentResponse;
import com.example.be.entity.GiaoDichThanhToan;
import com.example.be.entity.HoaDon;
import com.example.be.entity.PhuongThucThanhToan;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.PaymentConstants;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.repository.GiaoDichThanhToanRepository;
import com.example.be.repository.PhuongThucThanhToanRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.PAYMENT)
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentOrderFinalizer paymentOrderFinalizer;
    private final IdempotencyService idempotencyService;
    private final GiaoDichThanhToanRepository giaoDichRepository;
    private final PhuongThucThanhToanRepository phuongThucRepository;

    @Autowired
    public PaymentController(
            PaymentService paymentService,
            PaymentOrderFinalizer paymentOrderFinalizer,
            @Autowired(required = false) IdempotencyService idempotencyService,
            @Autowired(required = false) @Qualifier("giaoDichThanhToanRepository") GiaoDichThanhToanRepository giaoDichRepository,
            @Autowired(required = false) @Qualifier("phuongThucThanhToanRepository") PhuongThucThanhToanRepository phuongThucRepository
    ) {
        this.paymentService = paymentService;
        this.paymentOrderFinalizer = paymentOrderFinalizer;
        this.idempotencyService = idempotencyService;
        this.giaoDichRepository = giaoDichRepository;
        this.phuongThucRepository = phuongThucRepository;
    }

    public PaymentController(
            PaymentService paymentService,
            PaymentOrderFinalizer paymentOrderFinalizer,
            IdempotencyService idempotencyService
    ) {
        this(paymentService, paymentOrderFinalizer, idempotencyService, null, null);
    }

    public PaymentController(PaymentService paymentService, PaymentOrderFinalizer paymentOrderFinalizer) {
        this(paymentService, paymentOrderFinalizer, null, null, null);
    }

    public ResponseEntity<ApiResponse<PaymentResponse>> createPayment(PaymentRequest request) {
        return createPayment(request, null);
    }

    @PostMapping("/create")
    @RateLimit(limit = 10, windowSeconds = 60)
    public ResponseEntity<ApiResponse<PaymentResponse>> createPayment(
            @RequestBody PaymentRequest request,
            @RequestHeader(value = IdempotencyService.HEADER_NAME, required = false) String idempotencyKey
    ) {
        String orderScope = IdempotencyService.scopedKey(
                IdempotencyService.SCOPE_PAYMENT_CREATE,
                request != null ? request.getOrderId() : null);

        if (idempotencyService != null && idempotencyKey != null && !idempotencyKey.isBlank()) {
            IdempotencyService.ExecutionResult<PaymentResponse> result = idempotencyService.executeIdempotent(
                    idempotencyKey,
                    orderScope,
                    PaymentResponse.class,
                    () -> initiatePayment(request),
                    IdempotencyService.PAYMENT_TTL_MS
            );
            return ResponseEntity.ok(ApiResponse.success(result.body()));
        }
        return ResponseEntity.ok(ApiResponse.success(initiatePayment(request)));
    }

    private PaymentResponse initiatePayment(PaymentRequest request) {
        if (request != null) {
            paymentOrderFinalizer.verifyOrderAmountIfPresent(request.getOrderId(), request.getAmount());
        }
        String paymentUrl = paymentService.createPaymentUrl(request);
        return PaymentResponse.builder()
                .paymentUrl(paymentUrl)
                .status("PENDING")
                .build();
    }

    @GetMapping("/vnpay-callback")
    public ResponseEntity<ApiResponse<String>> vnpayCallback(@RequestParam Map<String, String> params) {
        log.info("VNPay callback received metadata: {}", params);

        boolean isValid = paymentService.verifyPayment(params);

        if (!isValid) {
            log.warn("VNPay callback rejected - invalid signature");
            return ResponseEntity.ok(ApiResponse.error(400, "Invalid VNPay signature"));
        }

        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        if (vnp_ResponseCode == null || !vnp_ResponseCode.equals("00")) {
            log.warn("VNPay payment failed with response code: {}", vnp_ResponseCode);
            String safeCode = sanitizeCode(vnp_ResponseCode);
            return ResponseEntity.ok(ApiResponse.error(400, "Payment Failed with code: " + safeCode));
        }

        try {
            validateCallbackDetails(params);
        } catch (IllegalArgumentException e) {
            log.warn("VNPay callback validation failed: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(400, "Payment validation failed"));
        }

        paymentOrderFinalizer.markPaid(params.get("vnp_TxnRef"), params);
        return ResponseEntity.ok(ApiResponse.success("Payment Successful"));
    }

    /**
     * HTTP callback bridge for Mobile VNPay flow.
     * Verifies VNPay signature, finalizes the order, and redirects via deep-link back to the app.
     */
    @GetMapping("/vnpay-mobile-callback")
    public ResponseEntity<Void> vnpayMobileCallback(@RequestParam Map<String, String> params) {
        String rawTxnRef = params != null ? params.get("vnp_TxnRef") : null;
        String safeOrderId = (rawTxnRef != null && rawTxnRef.matches("^[A-Za-z0-9_-]{1,64}$")) ? rawTxnRef : "";
        String baseDeepLink = safeOrderId.isEmpty() ? "aerostride://orders" : "aerostride://orders/" + safeOrderId;

        if (params == null || !paymentService.verifyPayment(params)) {
            log.warn("Mobile VNPay callback rejected - invalid signature for txnRef={}", rawTxnRef);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(baseDeepLink + "?vnpay=failed&code=INVALID_SIGNATURE"))
                    .build();
        }

        String responseCode = params.get("vnp_ResponseCode");
        if (!"00".equals(responseCode)) {
            String safeCode = sanitizeCode(responseCode);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(baseDeepLink + "?vnpay=failed&code=" + safeCode))
                    .build();
        }

        try {
            validateCallbackDetails(params);
            paymentOrderFinalizer.markPaid(rawTxnRef, params);
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(baseDeepLink + "?vnpay=success"))
                    .build();
        } catch (IllegalArgumentException e) {
            log.warn("Mobile VNPay callback validation failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(baseDeepLink + "?vnpay=failed&code=VALIDATION_FAILED"))
                    .build();
        }
    }

    /**
     * Server-to-Server VNPay Instant Payment Notification (IPN) endpoint.
     * Returns official VNPay JSON contract: {"RspCode": "00|01|02|04|97|99", "Message": "..."}.
     */
    @GetMapping("/vnpay-ipn")
    public ResponseEntity<Map<String, String>> vnpayIpn(@RequestParam Map<String, String> params) {
        log.info("VNPay IPN received for txnRef={}", params != null ? params.get("vnp_TxnRef") : null);
        try {
            if (params == null || !paymentService.verifyPayment(params)) {
                log.warn("VNPay IPN rejected: invalid checksum");
                return ResponseEntity.ok(Map.of("RspCode", "97", "Message", "Invalid Checksum"));
            }

            String txnRef = params.get("vnp_TxnRef");
            String rawAmount = params.get("vnp_Amount");
            if (txnRef == null || txnRef.isBlank() || rawAmount == null || rawAmount.isBlank()) {
                return ResponseEntity.ok(Map.of("RspCode", "04", "Message", "Invalid Amount"));
            }

            long amountMinor;
            try {
                amountMinor = Long.parseLong(rawAmount);
                if (amountMinor <= 0) {
                    return ResponseEntity.ok(Map.of("RspCode", "04", "Message", "Invalid Amount"));
                }
            } catch (NumberFormatException e) {
                return ResponseEntity.ok(Map.of("RspCode", "04", "Message", "Invalid Amount"));
            }

            BigDecimal paidVnd = BigDecimal.valueOf(amountMinor).divide(BigDecimal.valueOf(100));
            String responseCode = params.get("vnp_ResponseCode");
            String txnStatus = params.get("vnp_TransactionStatus");
            boolean paid = "00".equals(responseCode) && (txnStatus == null || "00".equals(txnStatus));

            PaymentOrderFinalizer.IpnOrderCheckStatus checkStatus =
                    paymentOrderFinalizer.processIpn(txnRef, paidVnd, paid, params);

            if (checkStatus == PaymentOrderFinalizer.IpnOrderCheckStatus.ORDER_NOT_FOUND) {
                return ResponseEntity.ok(Map.of("RspCode", "01", "Message", "Order not Found"));
            }
            if (checkStatus == PaymentOrderFinalizer.IpnOrderCheckStatus.INVALID_AMOUNT) {
                return ResponseEntity.ok(Map.of("RspCode", "04", "Message", "Invalid Amount"));
            }
            if (checkStatus == PaymentOrderFinalizer.IpnOrderCheckStatus.ALREADY_CONFIRMED) {
                return ResponseEntity.ok(Map.of("RspCode", "02", "Message", "Order already confirmed"));
            }

            if (!paid) {
                log.info("VNPay IPN acknowledged non-success status for txnRef={}, responseCode={}, txnStatus={}",
                        txnRef, responseCode, txnStatus);
            }
            return ResponseEntity.ok(Map.of("RspCode", "00", "Message", "Confirm Success"));
        } catch (Exception e) {
            log.error("VNPay IPN unexpected error: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("RspCode", "99", "Message", "Unknown error"));
        }
    }

    @PostMapping("/confirm-order/{orderId}")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<String>> confirmOrderPayment(@PathVariable String orderId) {
        log.info("Manual/QR confirmation for online VNPay order: {}", orderId);
        Map<String, String> dummyParams = new java.util.HashMap<>();
        dummyParams.put("vnp_TransactionNo", "QR_CONFIRM_" + System.currentTimeMillis());
        dummyParams.put("vnp_TxnRef", orderId);
        paymentOrderFinalizer.markPaid(orderId, dummyParams);
        return ResponseEntity.ok(ApiResponse.success("Order confirmed successfully"));
    }

    @GetMapping("/transactions")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search
    ) {
        if (giaoDichRepository == null) {
            return ResponseEntity.ok(ApiResponse.success(Map.of("content", List.of(), "totalElements", 0)));
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String kw = search != null ? search.trim() : null;
        Page<GiaoDichThanhToan> result = giaoDichRepository.searchTransactions(kw, PageRequest.of(safePage, safeSize));
        List<Map<String, Object>> content = result.getContent().stream().map(this::toTransactionDto).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("content", content);
        body.put("totalElements", result.getTotalElements());
        body.put("totalPages", result.getTotalPages());
        body.put("number", result.getNumber());
        body.put("size", result.getSize());
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @GetMapping("/methods")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getPaymentMethods() {
        if (phuongThucRepository == null) {
            return ResponseEntity.ok(ApiResponse.success(List.of()));
        }
        List<Map<String, Object>> methods = phuongThucRepository.findAll().stream().map(pt -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", pt.getId());
            m.put("code", pt.getMa());
            m.put("name", pt.getTen());
            String upper = pt.getTen() != null ? pt.getTen().toUpperCase() : "";
            m.put("icon", upper.contains("VNPAY") || upper.contains("CHUYEN") || upper.contains("QR") ? "mdi-credit-card" : "mdi-cash");
            m.put("description", upper.contains("VNPAY") ? "Cổng thanh toán trực tuyến VNPay" : "Thanh toán bằng tiền mặt / COD");
            boolean active = pt.getTrangThai() == null || pt.getTrangThai() == TrangThai.DANG_HOAT_DONG;
            m.put("status", active ? "active" : "inactive");
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(methods));
    }

    @GetMapping("/statistics")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPaymentStatistics() {
        if (giaoDichRepository == null) {
            return ResponseEntity.ok(ApiResponse.success(Map.of(
                    "totalRevenue", BigDecimal.ZERO,
                    "todayRevenue", BigDecimal.ZERO,
                    "successfulPayments", 0L,
                    "failedPayments", 0L,
                    "refundAmount", BigDecimal.ZERO
            )));
        }
        long startOfTodayMs = LocalDate.now(ZoneId.systemDefault())
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();

        List<Object[]> summaryRows = giaoDichRepository.aggregatePaymentStatistics(startOfTodayMs);
        if (summaryRows != null && !summaryRows.isEmpty() && summaryRows.get(0) != null && summaryRows.get(0).length >= 5) {
            Object[] row = summaryRows.get(0);
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalRevenue", toBigDecimal(row[0]));
            stats.put("todayRevenue", toBigDecimal(row[1]));
            stats.put("successfulPayments", toLong(row[2]));
            stats.put("failedPayments", toLong(row[3]));
            stats.put("refundAmount", toBigDecimal(row[4]));
            return ResponseEntity.ok(ApiResponse.success(stats));
        }

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal todayRevenue = BigDecimal.ZERO;
        BigDecimal refundAmount = BigDecimal.ZERO;
        long successful = 0L;
        long failed = 0L;

        int pageIdx = 0;
        Page<GiaoDichThanhToan> batch;
        do {
            batch = giaoDichRepository.searchTransactions(null, PageRequest.of(pageIdx, 200));
            if (batch == null) {
                break;
            }
            for (GiaoDichThanhToan gd : batch.getContent()) {
                String status = resolveTransactionStatus(gd);
                BigDecimal amount = gd.getSoTien() != null ? gd.getSoTien() : BigDecimal.ZERO;
                if ("success".equals(status)) {
                    successful++;
                    totalRevenue = totalRevenue.add(amount);
                    if (gd.getNgayTao() != null && gd.getNgayTao() >= startOfTodayMs) {
                        todayRevenue = todayRevenue.add(amount);
                    }
                } else if ("failed".equals(status)) {
                    failed++;
                } else if ("refunded".equals(status)) {
                    HoaDon hd = gd.getHoaDon();
                    BigDecimal refunded = (hd != null && hd.getPhiHoanHang() != null) ? hd.getPhiHoanHang() : amount;
                    refundAmount = refundAmount.add(refunded);
                }
            }
            pageIdx++;
        } while (batch.hasNext());

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRevenue", totalRevenue);
        stats.put("todayRevenue", todayRevenue);
        stats.put("successfulPayments", successful);
        stats.put("failedPayments", failed);
        stats.put("refundAmount", refundAmount);
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal bd) return bd;
        if (value instanceof Number num) return new BigDecimal(num.toString());
        return new BigDecimal(value.toString());
    }

    private long toLong(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number num) return num.longValue();
        return Long.parseLong(value.toString());
    }

    private Map<String, Object> toTransactionDto(GiaoDichThanhToan gd) {
        HoaDon hd = gd.getHoaDon();
        String customerName = "Khách lẻ";
        if (hd != null) {
            if (hd.getKhachHang() != null && hd.getKhachHang().getTen() != null && !hd.getKhachHang().getTen().isBlank()) {
                customerName = hd.getKhachHang().getTen();
            } else if (hd.getTenNguoiNhan() != null && !hd.getTenNguoiNhan().isBlank()) {
                customerName = hd.getTenNguoiNhan();
            }
        }
        String methodName = gd.getPhuongThucThanhToan() != null && gd.getPhuongThucThanhToan().getTen() != null
                ? gd.getPhuongThucThanhToan().getTen()
                : (gd.getLoaiGiaoDich() != null ? gd.getLoaiGiaoDich() : "Khác");

        String code = gd.getMaGiaoDichNgoai() != null && !gd.getMaGiaoDichNgoai().isBlank()
                ? gd.getMaGiaoDichNgoai()
                : (gd.getMaGiaoDichThanhToan() != null && !gd.getMaGiaoDichThanhToan().isBlank()
                        ? gd.getMaGiaoDichThanhToan()
                        : (hd != null && hd.getMaHoaDon() != null ? hd.getMaHoaDon() : gd.getId()));

        Map<String, Object> dto = new LinkedHashMap<>();
        dto.put("id", gd.getId());
        dto.put("transactionCode", code);
        dto.put("externalCode", gd.getMaGiaoDichNgoai());
        dto.put("orderId", hd != null ? hd.getId() : null);
        dto.put("orderCode", hd != null ? hd.getMaHoaDon() : null);
        dto.put("customerName", customerName);
        dto.put("amount", gd.getSoTien() != null ? gd.getSoTien() : BigDecimal.ZERO);
        dto.put("paymentMethod", methodName);
        dto.put("transactionType", gd.getLoaiGiaoDich());
        dto.put("status", resolveTransactionStatus(gd));
        dto.put("note", gd.getGhiChu());
        dto.put("createdAt", gd.getNgayTao() != null ? Instant.ofEpochMilli(gd.getNgayTao()).toString() : null);
        return dto;
    }

    private String resolveTransactionStatus(GiaoDichThanhToan gd) {
        HoaDon hd = gd.getHoaDon();
        if (hd != null && Boolean.TRUE.equals(hd.getDaHoanPhi())) {
            return "refunded";
        }
        if (hd != null && (hd.getTrangThai() == OrderStatus.DA_HUY || hd.getTrangThai() == OrderStatus.HOAN_DON)) {
            return "failed";
        }
        boolean hasExternalTxn = gd.getMaGiaoDichNgoai() != null && !gd.getMaGiaoDichNgoai().isBlank();
        if (gd.getTrangThai() == TrangThai.NGUNG_HOAT_DONG || hasExternalTxn) {
            return "success";
        }
        boolean isCash = PaymentConstants.isCashOrCod(gd);
        if (hd != null) {
            if (hd.getTrangThai() == OrderStatus.HOAN_THANH) {
                return "success";
            }
            if (!isCash && hd.getTrangThai() == OrderStatus.XAC_NHAN) {
                return "success";
            }
        }
        return "pending";
    }

    private String sanitizeCode(String rawCode) {
        return (rawCode != null && rawCode.matches("^[A-Za-z0-9]{1,10}$")) ? rawCode : "UNKNOWN";
    }

    /**
     * Validates callback details to ensure payment matches the expected order
     * SECURITY: Prevents payment hijacking and unauthorized payment confirmations
     */
    private void validateCallbackDetails(Map<String, String> params) {
        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        if (vnp_ResponseCode == null || vnp_ResponseCode.isEmpty()) {
            throw new IllegalArgumentException("Response code is missing");
        }
        if (!vnp_ResponseCode.equals("00")) {
            throw new IllegalArgumentException("Invalid response code: " + vnp_ResponseCode);
        }

        String vnp_Amount = params.get("vnp_Amount");
        if (vnp_Amount == null || vnp_Amount.isEmpty()) {
            throw new IllegalArgumentException("Amount is missing from callback");
        }
        long amount;
        try {
            amount = Long.parseLong(vnp_Amount);
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be greater than 0");
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid amount format: " + vnp_Amount);
        }

        String vnp_TxnRef = params.get("vnp_TxnRef");
        if (vnp_TxnRef == null || vnp_TxnRef.isEmpty()) {
            throw new IllegalArgumentException("Transaction reference (Order ID) is missing");
        }

        BigDecimal paidVnd = BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(100));
        paymentOrderFinalizer.verifyCallbackAmount(vnp_TxnRef, paidVnd);

        String vnp_OrderInfo = params.get("vnp_OrderInfo");
        if (vnp_OrderInfo == null || vnp_OrderInfo.isEmpty()) {
            throw new IllegalArgumentException("Order info is missing");
        }

        String vnp_TransactionStatus = params.get("vnp_TransactionStatus");
        if (vnp_TransactionStatus != null) {
            String cleanStatus = vnp_TransactionStatus.trim().replace("\"", "");
            if (!cleanStatus.equals("00") && !cleanStatus.equals("0")) {
                throw new IllegalArgumentException("Invalid transaction status: " + vnp_TransactionStatus);
            }
        }

        log.info("VNPay callback validation successful for order: {} with amount: {}", vnp_TxnRef, vnp_Amount);
    }
}
