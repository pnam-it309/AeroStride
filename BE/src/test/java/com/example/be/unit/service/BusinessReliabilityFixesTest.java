package com.example.be.unit.service;

import com.example.be.core.common.repository.IdempotencyRecordRepository;
import com.example.be.core.common.service.IdempotencyService;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.core.payment.PaymentOrderFinalizer;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.controller.PaymentController;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.entity.*;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.payment.VnPayServiceImpl;
import com.example.be.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BusinessReliabilityFixesTest {

    @Mock private IdempotencyRecordRepository idempotencyRecordRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private PhieuGiamGiaRepository phieuGiamGiaRepository;
    @Mock private PhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;
    @Mock private PaymentService paymentService;
    @Mock private PaymentOrderFinalizer paymentOrderFinalizer;
    @Mock private GiaoDichThanhToanRepository giaoDichRepository;
    @Mock private PhuongThucThanhToanRepository phuongThucRepository;

    @Test
    void idempotency_executeIdempotentClaimsFirstAndReplaysCompletedResponse() {
        IdempotencyService service = new IdempotencyService(idempotencyRecordRepository, new ObjectMapper());
        AtomicInteger executions = new AtomicInteger(0);

        when(idempotencyRecordRepository.deleteByIdempotencyKeyAndScopeAndExpiresAtBefore(anyString(), anyString(), anyLong()))
                .thenReturn(0L);
        when(idempotencyRecordRepository.saveAndFlush(any(IdempotencyRecord.class)))
                .thenAnswer(inv -> inv.getArgument(0))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        Map<String, Object> first = service.executeIdempotent(
                "idem-1",
                "CHECKOUT:user1",
                Map.class,
                () -> {
                    executions.incrementAndGet();
                    return Map.of("orderId", "hd-1");
                },
                60_000L
        ).body();
        assertEquals("hd-1", first.get("orderId"));
        assertEquals(1, executions.get());

        IdempotencyRecord cached = IdempotencyRecord.builder()
                .idempotencyKey("idem-1")
                .scope("CHECKOUT:user1")
                .responseStatus(200)
                .responseBody("{\"orderId\":\"hd-1\"}")
                .expiresAt(System.currentTimeMillis() + 60_000L)
                .build();
        when(idempotencyRecordRepository.findByIdempotencyKeyAndScope("idem-1", "CHECKOUT:user1"))
                .thenReturn(Optional.of(cached));

        Map<String, Object> replayed = service.executeIdempotent(
                "idem-1",
                "CHECKOUT:user1",
                Map.class,
                () -> {
                    executions.incrementAndGet();
                    return Map.of("orderId", "hd-2");
                },
                60_000L
        ).body();
        assertEquals("hd-1", replayed.get("orderId"));
        assertEquals(1, executions.get(), "Duplicate key must replay without executing supplier again");
    }

    @Test
    void vnPayService_mapsDeepLinkReturnUrlToMobileBridgeAndRejectsUntrustedUrl() {
        VnPayServiceImpl vnPayService = new VnPayServiceImpl();
        ReflectionTestUtils.setField(vnPayService, "vnpUrl", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        ReflectionTestUtils.setField(vnPayService, "baseUrl", "https://api.aerostride.me");
        ReflectionTestUtils.setField(vnPayService, "clientIp", "127.0.0.1");
        ReflectionTestUtils.setField(vnPayService, "apiPrefix", "/api/v1");
        ReflectionTestUtils.setField(vnPayService, "tmnCode", "TESTCODE01");
        ReflectionTestUtils.setField(vnPayService, "hashSecret", "SUPER_SECRET_KEY_FOR_UNIT_TEST_123456");

        String url = vnPayService.createPaymentUrl(PaymentRequest.builder()
                .orderId("ord-99")
                .amount(new BigDecimal("150000"))
                .orderInfo("Mobile order")
                .returnUrl("aerostride://orders/ord-99")
                .build());
        String decoded = URLDecoder.decode(URI.create(url).getRawQuery(), StandardCharsets.UTF_8);
        assertTrue(decoded.contains("vnp_ReturnUrl=https://api.aerostride.me/api/v1/payment/vnpay-mobile-callback"));

        assertThrows(IllegalArgumentException.class, () -> vnPayService.createPaymentUrl(PaymentRequest.builder()
                .orderId("ord-99")
                .amount(new BigDecimal("150000"))
                .returnUrl("https://evil.example.com/steal")
                .build()));
    }

    @Test
    void paymentController_mobileBridgeAndAdminEndpointsWork() {
        PaymentController controller = new PaymentController(
                paymentService, paymentOrderFinalizer, null, giaoDichRepository, phuongThucRepository);

        when(paymentService.verifyPayment(anyMap())).thenReturn(true);
        ResponseEntity<Void> okRedirect = controller.vnpayMobileCallback(Map.of(
                "vnp_TxnRef", "ord-1",
                "vnp_ResponseCode", "00",
                "vnp_Amount", "50000000",
                "vnp_OrderInfo", "Thanh toan ord-1"
        ));
        assertEquals(HttpStatus.FOUND, okRedirect.getStatusCode());
        assertEquals("aerostride://orders/ord-1?vnpay=success", String.valueOf(okRedirect.getHeaders().getLocation()));
        verify(paymentOrderFinalizer).verifyCallbackAmount("ord-1", new BigDecimal("500000"));
        verify(paymentOrderFinalizer).markPaid(eq("ord-1"), anyMap());

        KhachHang kh = new KhachHang();
        kh.setTen("Nguyen Van A");
        HoaDon hd = HoaDon.builder().maHoaDon("HD-01").khachHang(kh).trangThai(OrderStatus.HOAN_THANH).build();
        PhuongThucThanhToan pt = new PhuongThucThanhToan();
        pt.setId("pt-1");
        pt.setMa("VNPAY");
        pt.setTen("VNPay");
        pt.setTrangThai(TrangThai.DANG_HOAT_DONG);
        GiaoDichThanhToan gd = GiaoDichThanhToan.builder()
                .maGiaoDichThanhToan("GD-1")
                .maGiaoDichNgoai("VNP-999")
                .hoaDon(hd)
                .phuongThucThanhToan(pt)
                .soTien(new BigDecimal("500000"))
                .build();
        gd.setId("gd-1");
        gd.setTrangThai(TrangThai.NGUNG_HOAT_DONG);
        gd.setNgayTao(System.currentTimeMillis());

        when(phuongThucRepository.findAll()).thenReturn(List.of(pt));
        when(giaoDichRepository.searchTransactions(isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(gd)));
        when(giaoDichRepository.findAllByOrderByNgayTaoDesc()).thenReturn(List.of(gd));

        assertEquals(1, controller.getPaymentMethods().getBody().getData().size());
        assertEquals(1L, controller.getTransactions(0, 10, null).getBody().getData().get("totalElements"));
        assertEquals(1L, controller.getPaymentStatistics().getBody().getData().get("successfulPayments"));
    }

    @Test
    void loyaltyService_atomicDeductionRejectsConcurrentOverSpendAndUsesUuidCodes() {
        LoyaltyService loyaltyService = new LoyaltyService(
                khachHangRepository, phieuGiamGiaRepository, phieuGiamGiaCaNhanRepository);

        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("vip1");
        kh.setDiemTichLuy(500);
        kh.setHangThanhVien("BAC");

        when(khachHangRepository.findByTenTaiKhoan("vip1")).thenReturn(Optional.of(kh));
        when(khachHangRepository.deductLoyaltyPointsIfEnough("kh-1", 100)).thenReturn(0);

        assertThrows(BusinessException.class, () -> loyaltyService.redeemVoucherByUsername("vip1", "VOUCHER_50K"));
        verify(phieuGiamGiaRepository, never()).save(any());

        when(khachHangRepository.deductLoyaltyPointsIfEnough("kh-1", 100)).thenReturn(1);
        when(phieuGiamGiaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(phieuGiamGiaCaNhanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> r1 = loyaltyService.redeemVoucherByUsername("vip1", "VOUCHER_50K");
        Map<String, Object> r2 = loyaltyService.redeemVoucherByUsername("vip1", "VOUCHER_50K");
        assertNotEquals(r1.get("voucherCode"), r2.get("voucherCode"));
        assertEquals("BAC", kh.getHangThanhVien());
    }
}
