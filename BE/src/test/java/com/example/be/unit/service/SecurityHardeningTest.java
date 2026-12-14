package com.example.be.unit.service;

import com.example.be.core.customer.order.repository.CustomerOrderChiTietSanPhamRepository;
import com.example.be.core.customer.order.repository.CustomerOrderGiaoDichThanhToanRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonChiTietRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonRepository;
import com.example.be.core.customer.order.repository.CustomerOrderLichSuTrangThaiHoaDonRepository;
import com.example.be.core.notification.EmailService;
import com.example.be.core.payment.PaymentOrderFinalizer;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.controller.PaymentController;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.HoaDonChiTiet;
import com.example.be.entity.PasswordResetOtp;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.config.ratelimit.RateLimiterAspect;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.config.I18nConfig;
import com.example.be.infrastructure.exceptions.GlobalExceptionHandler;
import com.example.be.infrastructure.exceptions.support.DefaultErrorResponseFactory;
import com.example.be.infrastructure.exceptions.support.I18nErrorMessageResolver;
import com.example.be.infrastructure.exceptions.support.MdcTraceIdProvider;
import com.example.be.infrastructure.exceptions.support.StructuredErrorLogger;
import com.example.be.infrastructure.exceptions.RateLimitException;
import com.example.be.infrastructure.payment.VnPayServiceImpl;
import com.example.be.infrastructure.security.service.PasswordResetService;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.repository.PasswordResetOtpRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.annotation.Annotation;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityHardeningTest {

    @Mock private PasswordResetOtpRepository otpRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private NhanVienRepository nhanVienRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;

    @Mock private StringRedisTemplate redisTemplate;

    @Mock private CustomerOrderHoaDonRepository hoaDonRepository;
    @Mock private CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock private CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    @Mock private CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @Mock private PaymentService paymentService;
    @Mock private PaymentOrderFinalizer paymentOrderFinalizer;

    @AfterEach
    void clearRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void vnpayCreatePaymentUrl_rejectsUntrustedReturnUrlOpenRedirect() {
        VnPayServiceImpl service = new VnPayServiceImpl();
        ReflectionTestUtils.setField(service, "tmnCode", "TESTTMN");
        ReflectionTestUtils.setField(service, "hashSecret", "TESTSECRET1234567890");
        ReflectionTestUtils.setField(service, "vnpUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(service, "baseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(service, "apiPrefix", "/api/v1");
        ReflectionTestUtils.setField(service, "clientIp", "127.0.0.1");
        ReflectionTestUtils.setField(service, "allowedOrigin", "http://localhost:5173");

        PaymentRequest evil = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("100000"))
                .orderInfo("Test order")
                .returnUrl("https://evil.com/steal")
                .build();
        assertThrows(IllegalArgumentException.class, () -> service.createPaymentUrl(evil));

        PaymentRequest evilRender = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("100000"))
                .orderInfo("Test order")
                .returnUrl("https://attacker.onrender.com/steal")
                .build();
        assertThrows(IllegalArgumentException.class, () -> service.createPaymentUrl(evilRender));

        PaymentRequest jsScheme = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("100000"))
                .orderInfo("Test order")
                .returnUrl("javascript:alert(1)")
                .build();
        assertThrows(IllegalArgumentException.class, () -> service.createPaymentUrl(jsScheme));

        PaymentRequest allowed = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("100000"))
                .orderInfo("Test order")
                .returnUrl("https://aerostride.me/order/success/order-1")
                .build();
        String url = service.createPaymentUrl(allowed);
        assertTrue(url.contains("vnp_ReturnUrl=https%3A%2F%2Faerostride.me%2Forder%2Fsuccess%2Forder-1"));
    }

    @Test
    void passwordResetService_verifiesOtpConstantTimeAndRejectsWrongOrExpired() {
        PasswordResetService service = new PasswordResetService(
                otpRepository, khachHangRepository, nhanVienRepository, passwordEncoder, emailService);

        PasswordResetOtp activeOtp = PasswordResetOtp.builder()
                .email("user@example.com")
                .accountType("CUSTOMER")
                .otpCode("123456")
                .expiresAt(System.currentTimeMillis() + 60_000L)
                .used(false)
                .build();
        when(otpRepository.findTopByEmailIgnoreCaseAndAccountTypeAndUsedFalseOrderByNgayTaoDesc("user@example.com", "CUSTOMER"))
                .thenReturn(Optional.of(activeOtp));

        assertDoesNotThrow(() -> service.verifyOtp("user@example.com", "CUSTOMER", "123456"));
        assertThrows(BusinessException.class, () -> service.verifyOtp("user@example.com", "CUSTOMER", "654321"));

        activeOtp.setExpiresAt(System.currentTimeMillis() - 1_000L);
        assertThrows(BusinessException.class, () -> service.verifyOtp("user@example.com", "CUSTOMER", "123456"));
    }

    @Test
    void rateLimiterAspect_enforcesLocalFallbackWhenRedisUnavailable() {
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis down"));
        RateLimiterAspect aspect = new RateLimiterAspect(redisTemplate);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr("10.0.0.5");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        RateLimit limit2 = new RateLimit() {
            @Override public int limit() { return 2; }
            @Override public int windowSeconds() { return 60; }
            @Override public Class<? extends Annotation> annotationType() { return RateLimit.class; }
        };

        assertDoesNotThrow(() -> aspect.checkRateLimit(limit2));
        assertDoesNotThrow(() -> aspect.checkRateLimit(limit2));
        assertThrows(RateLimitException.class, () -> aspect.checkRateLimit(limit2));
    }

    @Test
    void paymentOrderFinalizer_usesAtomicDeductStockForOnlineOrder() {
        PaymentOrderFinalizer finalizer = new PaymentOrderFinalizer(
                hoaDonRepository, hoaDonChiTietRepository, chiTietSanPhamRepository,
                giaoDichRepository, lichSuRepository, eventPublisher);

        HoaDon order = new HoaDon();
        order.setId("ord-atomic-1");
        order.setOrderType(OrderType.ONLINE);
        order.setTrangThai(OrderStatus.CHO_XAC_NHAN);
        order.setTongTienSauGiam(new BigDecimal("250000"));

        ChiTietSanPham variant = new ChiTietSanPham();
        variant.setId("ctsp-atomic-1");
        variant.setSoLuong(10);

        HoaDonChiTiet detail = new HoaDonChiTiet();
        detail.setChiTietSanPham(variant);
        detail.setSoLuong(2);

        when(hoaDonRepository.findById("ord-atomic-1")).thenReturn(Optional.of(order));
        when(giaoDichRepository.findAllByHoaDon(order)).thenReturn(List.of());
        when(hoaDonChiTietRepository.findAllByHoaDon(order)).thenReturn(List.of(detail));
        when(chiTietSanPhamRepository.deductStock("ctsp-atomic-1", 2)).thenReturn(1);

        finalizer.markPaid("ord-atomic-1", Map.of("vnp_TransactionNo", "TX1", "vnp_TxnRef", "ord-atomic-1"));

        verify(chiTietSanPhamRepository).deductStock("ctsp-atomic-1", 2);
        verify(chiTietSanPhamRepository, never()).saveAndFlush(any());
    }

    @Test
    void globalExceptionHandler_andPaymentController_doNotLeakInternalDetails() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler(
                new I18nErrorMessageResolver(new I18nConfig().messageSource()),
                new StructuredErrorLogger(),
                new DefaultErrorResponseFactory(),
                new MdcTraceIdProvider()
        );
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/test");

        var jsonResp = handler.handleHttpMessageNotReadableException(
                new HttpMessageNotReadableException("Cannot deserialize com.example.be.SecretDto", (org.springframework.http.HttpInputMessage) null), req);
        assertFalse(jsonResp.getBody().getMessage().contains("com.example.be"));

        var methodResp = handler.handleMethodNotSupportedException(
                new HttpRequestMethodNotSupportedException("DELETE"), req);
        assertFalse(methodResp.getBody().getMessage().contains("DELETE"));

        PaymentController controller = new PaymentController(paymentService, paymentOrderFinalizer);
        Map<String, String> badCodeParams = Map.of("vnp_ResponseCode", "<script>alert(1)</script>");
        when(paymentService.verifyPayment(badCodeParams)).thenReturn(true);
        var payResp = controller.vnpayCallback(badCodeParams);
        assertEquals("Payment Failed with code: UNKNOWN", payResp.getBody().getMessage());
    }
}
