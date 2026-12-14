package com.example.be.core.payment.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.PaymentOrderFinalizer;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.core.payment.dto.PaymentResponse;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.PAYMENT)
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentOrderFinalizer paymentOrderFinalizer;

    @PostMapping("/create")
    @RateLimit(limit = 10, windowSeconds = 60)
    public ResponseEntity<ApiResponse<PaymentResponse>> createPayment(@RequestBody PaymentRequest request) {
        if (request != null) {
            paymentOrderFinalizer.verifyOrderAmountIfPresent(request.getOrderId(), request.getAmount());
        }
        String paymentUrl = paymentService.createPaymentUrl(request);
        PaymentResponse response = PaymentResponse.builder()
                .paymentUrl(paymentUrl)
                .status("PENDING")
                .build();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/vnpay-callback")
    public ResponseEntity<ApiResponse<String>> vnpayCallback(@RequestParam Map<String, String> params) {
        log.info("VNPay callback received metadata: {}", params);

        // SECURITY FIX: Verify VNPay signature first
        boolean isValid = paymentService.verifyPayment(params);

        if (!isValid) {
            log.warn("VNPay callback rejected - invalid signature");
            return ResponseEntity.ok(ApiResponse.error(400, "Invalid VNPay signature"));
        }

        // SECURITY FIX: Verify response code indicates successful payment
        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        if (vnp_ResponseCode == null || !vnp_ResponseCode.equals("00")) {
            log.warn("VNPay payment failed with response code: {}", vnp_ResponseCode);
            String safeCode = (vnp_ResponseCode != null && vnp_ResponseCode.matches("^[A-Za-z0-9]{1,10}$"))
                    ? vnp_ResponseCode
                    : "UNKNOWN";
            return ResponseEntity.ok(ApiResponse.error(400, "Payment Failed with code: " + safeCode));
        }

        // SECURITY FIX: Verify payment details match order
        try {
            validateCallbackDetails(params);
        } catch (IllegalArgumentException e) {
            log.warn("VNPay callback validation failed: {}", e.getMessage());
            return ResponseEntity.ok(ApiResponse.error(400, "Payment validation failed"));
        }

        // Payment successful - persist payment status into DB
        paymentOrderFinalizer.markPaid(params.get("vnp_TxnRef"), params);
        return ResponseEntity.ok(ApiResponse.success("Payment Successful"));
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

    /**
     * Validates callback details to ensure payment matches the expected order
     * SECURITY: Prevents payment hijacking and unauthorized payment confirmations
     */
    private void validateCallbackDetails(Map<String, String> params) {
        // Verify response code
        String vnp_ResponseCode = params.get("vnp_ResponseCode");
        if (vnp_ResponseCode == null || vnp_ResponseCode.isEmpty()) {
            throw new IllegalArgumentException("Response code is missing");
        }
        if (!vnp_ResponseCode.equals("00")) {
            throw new IllegalArgumentException("Invalid response code: " + vnp_ResponseCode);
        }

        // Verify amount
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

        // Verify transaction reference (Order ID)
        String vnp_TxnRef = params.get("vnp_TxnRef");
        if (vnp_TxnRef == null || vnp_TxnRef.isEmpty()) {
            throw new IllegalArgumentException("Transaction reference (Order ID) is missing");
        }

        // Verify paid amount (vnp_Amount / 100) matches order total in DB
        BigDecimal paidVnd = BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(100));
        paymentOrderFinalizer.verifyCallbackAmount(vnp_TxnRef, paidVnd);

        // Verify order info format
        String vnp_OrderInfo = params.get("vnp_OrderInfo");
        if (vnp_OrderInfo == null || vnp_OrderInfo.isEmpty()) {
            throw new IllegalArgumentException("Order info is missing");
        }

        // Verify transaction status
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
