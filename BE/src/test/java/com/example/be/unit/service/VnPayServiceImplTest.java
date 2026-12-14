package com.example.be.unit.service;

import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.infrastructure.payment.VnPayServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VnPayServiceImplTest {

    private VnPayServiceImpl vnPayService;

    @BeforeEach
    void setUp() {
        vnPayService = new VnPayServiceImpl();
        ReflectionTestUtils.setField(vnPayService, "vnpUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(vnPayService, "baseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(vnPayService, "clientIp", "127.0.0.1");
        ReflectionTestUtils.setField(vnPayService, "apiPrefix", "/api/v1");
    }

    @Test
    void createAndVerify_rejectsWhenSecretsMissing() {
        ReflectionTestUtils.setField(vnPayService, "tmnCode", "");
        ReflectionTestUtils.setField(vnPayService, "hashSecret", "");

        PaymentRequest req = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("100000"))
                .orderInfo("Thanh toan")
                .build();

        assertThrows(IllegalStateException.class, () -> vnPayService.createPaymentUrl(req));
        assertFalse(vnPayService.verifyPayment(Map.of("vnp_SecureHash", "abc", "vnp_Amount", "10000000")));
    }

    @Test
    void createAndVerify_roundTripSucceedsWhenConfigured() {
        ReflectionTestUtils.setField(vnPayService, "tmnCode", "TESTCODE01");
        ReflectionTestUtils.setField(vnPayService, "hashSecret", "SUPER_SECRET_KEY_FOR_UNIT_TEST_123456");

        PaymentRequest req = PaymentRequest.builder()
                .orderId("order-123")
                .amount(new BigDecimal("250000"))
                .orderInfo("Thanh toan don hang HD123")
                .returnUrl("http://localhost:5173/order/success/order-123")
                .build();

        String paymentUrl = vnPayService.createPaymentUrl(req);
        assertTrue(paymentUrl.startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?"));

        URI uri = URI.create(paymentUrl);
        Map<String, String> params = new HashMap<>();
        for (String pair : uri.getRawQuery().split("&")) {
            int idx = pair.indexOf('=');
            String k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
            String v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
            params.put(k, v);
        }

        assertTrue(vnPayService.verifyPayment(params));

        params.put("vnp_Amount", "100");
        assertFalse(vnPayService.verifyPayment(params));
    }
}
