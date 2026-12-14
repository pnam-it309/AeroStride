package com.example.be.core.payment;

import com.example.be.core.common.repository.IdempotencyRecordRepository;
import com.example.be.core.common.service.IdempotencyService;
import com.example.be.core.customer.order.repository.CustomerOrderChiTietSanPhamRepository;
import com.example.be.core.customer.order.repository.CustomerOrderGiaoDichThanhToanRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonChiTietRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonRepository;
import com.example.be.core.customer.order.repository.CustomerOrderLichSuTrangThaiHoaDonRepository;
import com.example.be.core.customer.order.repository.InventoryReservationRepository;
import com.example.be.core.customer.order.service.InventoryReservationService;
import com.example.be.core.payment.controller.PaymentController;
import com.example.be.core.payment.dto.PaymentResponse;
import com.example.be.entity.HoaDon;
import com.example.be.entity.IdempotencyRecord;
import com.example.be.entity.InventoryReservation;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.constants.ReservationStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommerceV2ReliabilityTest {

    @Mock private InventoryReservationRepository reservationRepository;
    @Mock private CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock private CustomerOrderHoaDonRepository hoaDonRepository;
    @Mock private CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    @Mock private CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private PaymentService paymentService;
    @Mock private PaymentOrderFinalizer paymentOrderFinalizer;
    @Mock private IdempotencyRecordRepository idempotencyRecordRepository;

    @Test
    void inventoryReservation_reserveCommitReleaseAndExpire() {
        InventoryReservationService service = new InventoryReservationService(
                reservationRepository, chiTietSanPhamRepository);

        when(chiTietSanPhamRepository.deductStock("ctsp-1", 2)).thenReturn(1);
        service.reserveForOrder("hd-1", Map.of("ctsp-1", 2), 60_000L);
        verify(reservationRepository, times(1)).save(any(InventoryReservation.class));

        when(chiTietSanPhamRepository.deductStock("ctsp-2", 5)).thenReturn(0);
        assertThrows(BusinessException.class,
                () -> service.reserveForOrder("hd-2", Map.of("ctsp-2", 5), 60_000L));

        InventoryReservation active = InventoryReservation.builder()
                .id("res-1")
                .hoaDonId("hd-1")
                .chiTietSanPhamId("ctsp-1")
                .soLuong(2)
                .status(ReservationStatus.ACTIVE)
                .expiresAt(System.currentTimeMillis() - 1000L)
                .build();

        when(reservationRepository.findByHoaDonIdAndStatus("hd-1", ReservationStatus.ACTIVE))
                .thenReturn(List.of(active));
        assertTrue(service.commitForOrder("hd-1"));
        assertEquals(ReservationStatus.COMMITTED, active.getStatus());

        active.setStatus(ReservationStatus.ACTIVE);
        when(reservationRepository.findByStatusAndExpiresAtBefore(eq(ReservationStatus.ACTIVE), any()))
                .thenReturn(List.of(active));
        Set<String> expiredOrders = service.releaseExpiredReservations();
        assertTrue(expiredOrders.contains("hd-1"));
        assertEquals(ReservationStatus.EXPIRED, active.getStatus());
        verify(chiTietSanPhamRepository, times(1)).restoreStock("ctsp-1", 2);
    }

    @Test
    void markPaid_usesPessimisticLockAndSkipsDoubleDeductionWhenReservationCommitted() {
        InventoryReservationService mockResService = mock(InventoryReservationService.class);
        PaymentOrderFinalizer finalizer = new PaymentOrderFinalizer(
                hoaDonRepository, hoaDonChiTietRepository, chiTietSanPhamRepository,
                giaoDichRepository, lichSuRepository, eventPublisher, mockResService);

        HoaDon hd = new HoaDon();
        hd.setId("hd-lock-1");
        hd.setTrangThai(OrderStatus.CHO_XAC_NHAN);
        hd.setOrderType(OrderType.ONLINE);
        hd.setTongTienSauGiam(new BigDecimal("500000"));

        when(hoaDonRepository.findByIdWithLock("hd-lock-1")).thenReturn(Optional.of(hd));
        when(giaoDichRepository.findAllByHoaDon(hd)).thenReturn(List.of());
        when(mockResService.commitForOrder("hd-lock-1")).thenReturn(true);

        finalizer.markPaid("hd-lock-1", Map.of("vnp_TransactionNo", "TX1", "vnp_TxnRef", "hd-lock-1"));

        assertEquals(OrderStatus.XAC_NHAN, hd.getTrangThai());
        verify(hoaDonRepository, times(1)).findByIdWithLock("hd-lock-1");
        verify(mockResService, times(1)).commitForOrder("hd-lock-1");
        verify(chiTietSanPhamRepository, never()).deductStock(any(), anyInt());
    }

    @Test
    void vnpayIpn_returnsOfficialRspCodes() {
        PaymentController controller = new PaymentController(paymentService, paymentOrderFinalizer, null);

        // 97 - Invalid Checksum
        Map<String, String> badSig = Map.of("vnp_TxnRef", "hd-1", "vnp_Amount", "50000000");
        when(paymentService.verifyPayment(badSig)).thenReturn(false);
        ResponseEntity<Map<String, String>> r97 = controller.vnpayIpn(badSig);
        assertEquals("97", r97.getBody().get("RspCode"));

        // 01 - Order not Found
        Map<String, String> validParams = Map.of(
                "vnp_TxnRef", "hd-missing",
                "vnp_Amount", "50000000",
                "vnp_ResponseCode", "00",
                "vnp_TransactionStatus", "00"
        );
        when(paymentService.verifyPayment(validParams)).thenReturn(true);
        when(paymentOrderFinalizer.processIpn("hd-missing", new BigDecimal("500000"), true, validParams))
                .thenReturn(PaymentOrderFinalizer.IpnOrderCheckStatus.ORDER_NOT_FOUND);
        assertEquals("01", controller.vnpayIpn(validParams).getBody().get("RspCode"));

        // 04 - Invalid Amount
        when(paymentOrderFinalizer.processIpn("hd-missing", new BigDecimal("500000"), true, validParams))
                .thenReturn(PaymentOrderFinalizer.IpnOrderCheckStatus.INVALID_AMOUNT);
        assertEquals("04", controller.vnpayIpn(validParams).getBody().get("RspCode"));

        // 02 - Already Confirmed
        when(paymentOrderFinalizer.processIpn("hd-missing", new BigDecimal("500000"), true, validParams))
                .thenReturn(PaymentOrderFinalizer.IpnOrderCheckStatus.ALREADY_CONFIRMED);
        assertEquals("02", controller.vnpayIpn(validParams).getBody().get("RspCode"));

        // 00 - Confirm Success
        when(paymentOrderFinalizer.processIpn("hd-missing", new BigDecimal("500000"), true, validParams))
                .thenReturn(PaymentOrderFinalizer.IpnOrderCheckStatus.CONFIRMED);
        assertEquals("00", controller.vnpayIpn(validParams).getBody().get("RspCode"));
    }

    @Test
    void processIpn_isAtomicUnderPessimisticLockAndRejectsReplay() {
        InventoryReservationService mockResService = mock(InventoryReservationService.class);
        PaymentOrderFinalizer finalizer = new PaymentOrderFinalizer(
                hoaDonRepository, hoaDonChiTietRepository, chiTietSanPhamRepository,
                giaoDichRepository, lichSuRepository, eventPublisher, mockResService);

        HoaDon hd = new HoaDon();
        hd.setId("hd-ipn-1");
        hd.setTrangThai(OrderStatus.CHO_XAC_NHAN);
        hd.setOrderType(OrderType.ONLINE);
        hd.setTongTienSauGiam(new BigDecimal("500000"));

        when(hoaDonRepository.findByIdWithLock("hd-ipn-1")).thenReturn(Optional.of(hd));
        when(giaoDichRepository.findAllByHoaDon(hd)).thenReturn(List.of());
        when(mockResService.commitForOrder("hd-ipn-1")).thenReturn(true);

        Map<String, String> params = Map.of("vnp_TransactionNo", "TX-IPN-1", "vnp_TxnRef", "hd-ipn-1");
        PaymentOrderFinalizer.IpnOrderCheckStatus first =
                finalizer.processIpn("hd-ipn-1", new BigDecimal("500000"), true, params);
        assertEquals(PaymentOrderFinalizer.IpnOrderCheckStatus.CONFIRMED, first);
        assertEquals(OrderStatus.XAC_NHAN, hd.getTrangThai());

        // Second concurrent IPN sees locked row already XAC_NHAN -> ALREADY_CONFIRMED (RspCode 02)
        PaymentOrderFinalizer.IpnOrderCheckStatus replay =
                finalizer.processIpn("hd-ipn-1", new BigDecimal("500000"), true, params);
        assertEquals(PaymentOrderFinalizer.IpnOrderCheckStatus.ALREADY_CONFIRMED, replay);
        verify(hoaDonRepository, times(2)).findByIdWithLock("hd-ipn-1");
    }

    @Test
    void inventoryReservation_adjustForOrderHandlesIncreaseAndDecreaseDeltas() {
        InventoryReservationService service = new InventoryReservationService(
                reservationRepository, chiTietSanPhamRepository);

        InventoryReservation res = InventoryReservation.builder()
                .id("res-adj-1")
                .hoaDonId("hd-adj")
                .chiTietSanPhamId("ctsp-1")
                .soLuong(2)
                .status(ReservationStatus.ACTIVE)
                .build();
        when(reservationRepository.findByHoaDonIdAndStatus("hd-adj", ReservationStatus.ACTIVE))
                .thenReturn(List.of(res));

        // Increase 2 -> 4 deducts delta +2
        when(chiTietSanPhamRepository.deductStock("ctsp-1", 2)).thenReturn(1);
        service.adjustForOrder("hd-adj", Map.of("ctsp-1", 4));
        assertEquals(4, res.getSoLuong());
        verify(chiTietSanPhamRepository, times(1)).deductStock("ctsp-1", 2);

        // Decrease 4 -> 1 restores delta 3
        service.adjustForOrder("hd-adj", Map.of("ctsp-1", 1));
        assertEquals(1, res.getSoLuong());
        verify(chiTietSanPhamRepository, times(1)).restoreStock("ctsp-1", 3);
    }

    @Test
    void idempotencyService_isolatesPrincipalsAndPurgesExpired() {
        String scopeUserA = IdempotencyService.scopedKey(IdempotencyService.SCOPE_CHECKOUT, "alice@test.com");
        String scopeUserB = IdempotencyService.scopedKey(IdempotencyService.SCOPE_CHECKOUT, "bob@test.com");
        String scopeGuest = IdempotencyService.scopedKey(IdempotencyService.SCOPE_CHECKOUT, null);

        assertNotEquals(scopeUserA, scopeUserB);
        assertNotEquals(scopeUserA, scopeGuest);
        assertTrue(scopeUserA.length() <= 64);

        IdempotencyService service = new IdempotencyService(idempotencyRecordRepository, new ObjectMapper());
        when(idempotencyRecordRepository.deleteByExpiresAtBefore(any())).thenReturn(3L);
        assertEquals(3L, service.purgeExpired());
    }

    @Test
    void idempotencyService_cachesAndReplaysResponse() {
        IdempotencyService service = new IdempotencyService(idempotencyRecordRepository, new ObjectMapper());
        PaymentResponse payload = PaymentResponse.builder()
                .paymentUrl("https://vnpay.test/pay")
                .status("PENDING")
                .build();

        service.saveResponse("key-123", IdempotencyService.SCOPE_PAYMENT_CREATE, 200, payload, 60_000L);
        verify(idempotencyRecordRepository, times(1)).save(any(IdempotencyRecord.class));

        IdempotencyRecord stored = IdempotencyRecord.builder()
                .id("PAYMENT_CREATE:key-123")
                .idempotencyKey("key-123")
                .scope(IdempotencyService.SCOPE_PAYMENT_CREATE)
                .responseStatus(200)
                .responseBody("{\"paymentUrl\":\"https://vnpay.test/pay\",\"status\":\"PENDING\"}")
                .expiresAt(System.currentTimeMillis() + 60_000L)
                .build();
        when(idempotencyRecordRepository.findByIdempotencyKeyAndScope("key-123", IdempotencyService.SCOPE_PAYMENT_CREATE))
                .thenReturn(Optional.of(stored));

        Optional<PaymentResponse> replayed = service.findCachedResponse(
                "key-123", IdempotencyService.SCOPE_PAYMENT_CREATE, PaymentResponse.class);
        assertTrue(replayed.isPresent());
        assertEquals("https://vnpay.test/pay", replayed.get().getPaymentUrl());
    }
}
