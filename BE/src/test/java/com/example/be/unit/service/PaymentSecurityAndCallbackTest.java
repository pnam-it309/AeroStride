package com.example.be.unit.service;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.order.repository.*;
import com.example.be.core.payment.PaymentOrderFinalizer;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.controller.PaymentController;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.core.payment.dto.PaymentResponse;
import com.example.be.entity.GiaoDichThanhToan;
import com.example.be.entity.HoaDon;
import com.example.be.entity.PhuongThucThanhToan;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.repository.GiaoDichThanhToanRepository;
import com.example.be.repository.PhuongThucThanhToanRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentSecurityAndCallbackTest {

    @Mock
    private PaymentService paymentService;
    @Mock
    private PaymentOrderFinalizer paymentOrderFinalizer;

    @InjectMocks
    private PaymentController paymentController;

    @Mock
    private CustomerOrderHoaDonRepository hoaDonRepository;
    @Mock
    private CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock
    private CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock
    private CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    @Mock
    private CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Test
    void confirmOrderPayment_requiresAdminOrStaffPreAuthorize() throws NoSuchMethodException {
        Method method = PaymentController.class.getMethod("confirmOrderPayment", String.class);
        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize, "confirmOrderPayment must have @PreAuthorize");
        assertEquals(VaiTro.PRE_AUTH_ADMIN_STAFF, preAuthorize.value());
    }

    @Test
    void vnpayCallback_rejectsInvalidSignature() {
        Map<String, String> params = Map.of("vnp_ResponseCode", "00");
        when(paymentService.verifyPayment(params)).thenReturn(false);

        ResponseEntity<ApiResponse<String>> res = paymentController.vnpayCallback(params);
        assertNotNull(res.getBody());
        assertFalse(res.getBody().isSuccess());
        assertEquals(400, res.getBody().getStatus());
        verifyNoInteractions(paymentOrderFinalizer);
    }

    @Test
    void vnpayCallback_rejectsAmountMismatchAndDoesNotMarkPaid() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_Amount", "10000"); // 100 VND
        params.put("vnp_TxnRef", "order-1");
        params.put("vnp_OrderInfo", "Thanh toan");

        when(paymentService.verifyPayment(params)).thenReturn(true);
        doThrow(new IllegalArgumentException("Số tiền thanh toán không khớp"))
                .when(paymentOrderFinalizer).verifyCallbackAmount("order-1", new BigDecimal("100"));

        ResponseEntity<ApiResponse<String>> res = paymentController.vnpayCallback(params);
        assertNotNull(res.getBody());
        assertFalse(res.getBody().isSuccess());
        assertEquals(400, res.getBody().getStatus());
        verify(paymentOrderFinalizer, never()).markPaid(any(), any());
    }

    @Test
    void vnpayCallback_propagatesExceptionWhenMarkPaidFails() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_Amount", "50000000");
        params.put("vnp_TxnRef", "order-1");
        params.put("vnp_OrderInfo", "Thanh toan");

        when(paymentService.verifyPayment(params)).thenReturn(true);
        doNothing().when(paymentOrderFinalizer).verifyCallbackAmount("order-1", new BigDecimal("500000"));
        doThrow(new RuntimeException("DB write error")).when(paymentOrderFinalizer).markPaid("order-1", params);

        assertThrows(RuntimeException.class, () -> paymentController.vnpayCallback(params));
    }

    @Test
    void verifyCallbackAmount_validatesOrderTotalAndPosPrefix() {
        PaymentOrderFinalizer realFinalizer = new PaymentOrderFinalizer(
                hoaDonRepository, hoaDonChiTietRepository, chiTietSanPhamRepository,
                giaoDichRepository, lichSuRepository, eventPublisher);

        HoaDon hd = new HoaDon();
        hd.setId("order-1");
        hd.setTongTienSauGiam(new BigDecimal("500000"));
        when(hoaDonRepository.findById("order-1")).thenReturn(Optional.of(hd));

        assertDoesNotThrow(() -> realFinalizer.verifyCallbackAmount("order-1", new BigDecimal("500000")));
        assertThrows(IllegalArgumentException.class,
                () -> realFinalizer.verifyCallbackAmount("order-1", new BigDecimal("100000")));

        HoaDon posHd = new HoaDon();
        posHd.setMaHoaDon("HD001");
        posHd.setTongTienSauGiam(new BigDecimal("400000"));
        when(hoaDonRepository.findById("HD001_1700000000")).thenReturn(Optional.empty());
        when(hoaDonRepository.findByMaHoaDon("HD001")).thenReturn(Optional.of(posHd));

        assertDoesNotThrow(() -> realFinalizer.verifyCallbackAmount("HD001_1700000000", new BigDecimal("200000")));
        assertThrows(IllegalArgumentException.class,
                () -> realFinalizer.verifyCallbackAmount("HD001_1700000000", new BigDecimal("450000")));

        // verifyOrderAmountIfPresent rejects mismatched existing order but permits unknown synthetic IDs
        assertThrows(IllegalArgumentException.class,
                () -> realFinalizer.verifyOrderAmountIfPresent("order-1", new BigDecimal("100000")));
        when(hoaDonRepository.findById("unknown-ref")).thenReturn(Optional.empty());
        assertDoesNotThrow(() -> realFinalizer.verifyOrderAmountIfPresent("unknown-ref", new BigDecimal("100000")));
    }

    @Test
    void createPayment_rejectsTamperedOrderAmountBeforeSigningUrl() {
        PaymentRequest req = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("1000"))
                .orderInfo("Thanh toan")
                .build();

        doThrow(new IllegalArgumentException("Số tiền thanh toán không khớp"))
                .when(paymentOrderFinalizer).verifyOrderAmountIfPresent("order-1", new BigDecimal("1000"));

        assertThrows(IllegalArgumentException.class, () -> paymentController.createPayment(req));
        verify(paymentService, never()).createPaymentUrl(any());
    }

    @Test
    void createPayment_returnsPendingUrlWhenValid() {
        PaymentRequest req = PaymentRequest.builder()
                .orderId("order-1")
                .amount(new BigDecimal("500000"))
                .orderInfo("Thanh toan")
                .build();

        doNothing().when(paymentOrderFinalizer).verifyOrderAmountIfPresent("order-1", new BigDecimal("500000"));
        when(paymentService.createPaymentUrl(req)).thenReturn("https://vnpay.test/pay?x=1");

        ResponseEntity<ApiResponse<PaymentResponse>> res = paymentController.createPayment(req);
        assertNotNull(res.getBody());
        assertEquals("https://vnpay.test/pay?x=1", res.getBody().getData().getPaymentUrl());
        assertEquals("PENDING", res.getBody().getData().getStatus());
    }

    @Test
    void getPaymentStatistics_usesAggregateQueryAndExcludesUncollectedCodAtXacNhan() {
        GiaoDichThanhToanRepository repo = mock(GiaoDichThanhToanRepository.class);
        PhuongThucThanhToanRepository ptRepo = mock(PhuongThucThanhToanRepository.class);
        PaymentController controller = new PaymentController(
                paymentService, paymentOrderFinalizer, null, repo, ptRepo);

        // 1. Aggregate query fast path avoids loading full table
        List<Object[]> aggRows = java.util.Collections.singletonList(new Object[]{
                new BigDecimal("900000"), new BigDecimal("500000"), 2L, 1L, new BigDecimal("100000")
        });
        when(repo.aggregatePaymentStatistics(anyLong())).thenReturn(aggRows);

        Map<String, Object> aggStats = controller.getPaymentStatistics().getBody().getData();
        assertEquals(new BigDecimal("900000"), aggStats.get("totalRevenue"));
        assertEquals(2L, aggStats.get("successfulPayments"));
        verify(repo, never()).findAllByOrderByNgayTaoDesc();

        // 2. Paginated fallback & resolveTransactionStatus: COD at XAC_NHAN is pending, not success
        when(repo.aggregatePaymentStatistics(anyLong())).thenReturn(List.of());
        PhuongThucThanhToan codPt = new PhuongThucThanhToan();
        codPt.setTen("COD");

        HoaDon codConfirmed = HoaDon.builder().maHoaDon("HD-COD-1").trangThai(OrderStatus.XAC_NHAN).build();
        GiaoDichThanhToan codPendingTx = GiaoDichThanhToan.builder()
                .hoaDon(codConfirmed)
                .phuongThucThanhToan(codPt)
                .loaiGiaoDich("COD")
                .soTien(new BigDecimal("400000"))
                .build();
        codPendingTx.setTrangThai(TrangThai.DANG_HOAT_DONG);
        codPendingTx.setNgayTao(System.currentTimeMillis());

        HoaDon codCompleted = HoaDon.builder().maHoaDon("HD-COD-2").trangThai(OrderStatus.HOAN_THANH).build();
        GiaoDichThanhToan codDoneTx = GiaoDichThanhToan.builder()
                .hoaDon(codCompleted)
                .phuongThucThanhToan(codPt)
                .loaiGiaoDich("COD")
                .soTien(new BigDecimal("600000"))
                .build();
        codDoneTx.setTrangThai(TrangThai.DANG_HOAT_DONG);
        codDoneTx.setNgayTao(System.currentTimeMillis());

        when(repo.searchTransactions(isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(codPendingTx, codDoneTx)));

        Map<String, Object> fallbackStats = controller.getPaymentStatistics().getBody().getData();
        assertEquals(1L, fallbackStats.get("successfulPayments"));
        assertEquals(new BigDecimal("600000"), fallbackStats.get("totalRevenue"));
        verify(repo, never()).findAllByOrderByNgayTaoDesc();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> txDtos = (List<Map<String, Object>>) controller.getTransactions(0, 10, null)
                .getBody().getData().get("content");
        assertEquals("pending", txDtos.get(0).get("status"));
        assertEquals("success", txDtos.get(1).get("status"));
    }
}
