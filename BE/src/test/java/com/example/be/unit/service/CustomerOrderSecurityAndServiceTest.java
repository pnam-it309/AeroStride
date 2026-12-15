package com.example.be.unit.service;

import com.example.be.core.customer.order.model.response.CustomerOrderResponse;
import com.example.be.core.customer.order.repository.*;
import com.example.be.core.customer.order.service.impl.CustomerOrderServiceImpl;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietDotGiamGiaRepository;
import com.example.be.core.payment.PaymentService;
import com.example.be.core.payment.dto.PaymentRequest;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.DiaChiRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerOrderSecurityAndServiceTest {

    @Mock private CustomerOrderHoaDonRepository hoaDonRepository;
    @Mock private CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock private CustomerOrderKhachHangRepository khachHangRepository;
    @Mock private CustomerOrderPhieuGiamGiaRepository phieuGiamGiaRepository;
    @Mock private CustomerOrderPhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;
    @Mock private CustomerSanPhamChiTietDotGiamGiaRepository chiTietDotGiamGiaRepository;
    @Mock private CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    @Mock private CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    @Mock private CustomerOrderPhuongThucThanhToanRepository phuongThucRepository;
    @Mock private PaymentService paymentService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private DiaChiRepository diaChiRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CustomerOrderServiceImpl service;

    private KhachHang owner;
    private KhachHang attacker;
    private HoaDon order;

    @BeforeEach
    void setUp() {
        owner = new KhachHang();
        owner.setId("kh-1");
        owner.setTenTaiKhoan("owner1");
        owner.setTen("Owner");

        attacker = new KhachHang();
        attacker.setId("kh-2");
        attacker.setTenTaiKhoan("attacker1");

        order = HoaDon.builder()
                .maHoaDon("HD-1001")
                .khachHang(owner)
                .trangThai(OrderStatus.CHO_XAC_NHAN)
                .orderType(OrderType.ONLINE)
                .tongTien(new BigDecimal("500000"))
                .phiVanChuyen(new BigDecimal("30000"))
                .tongTienSauGiam(new BigDecimal("530000"))
                .soDienThoaiNguoiNhan("0912345678")
                .listsHoaDonChiTiet(new HashSet<>())
                .listsGiaoDichThanhToan(new HashSet<>())
                .build();
        order.setId("hd-1001");
    }

    @Test
    void getOrderDetail_rejectsAnonymousAndOtherCustomers() {
        BusinessException unauth = assertThrows(BusinessException.class,
                () -> service.getOrderDetail("hd-1001", null));
        assertEquals(HttpStatus.UNAUTHORIZED, unauth.getStatus());

        when(hoaDonRepository.findById("hd-1001")).thenReturn(Optional.of(order));
        when(khachHangRepository.findByTenTaiKhoan("attacker1")).thenReturn(Optional.of(attacker));

        BusinessException forbidden = assertThrows(BusinessException.class,
                () -> service.getOrderDetail("hd-1001", "attacker1"));
        assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatus());

        when(khachHangRepository.findByTenTaiKhoan("owner1")).thenReturn(Optional.of(owner));
        when(hoaDonChiTietRepository.findAllByHoaDon(order)).thenReturn(List.of());
        when(lichSuRepository.findAllByHoaDonOrderByNgayTaoDesc(order)).thenReturn(List.of());

        CustomerOrderResponse res = service.getOrderDetail("hd-1001", "owner1");
        assertEquals("HD-1001", res.getMaHoaDon());
    }

    @Test
    void trackOrder_requiresBothOrderCodeAndMatchingPhone() {
        assertThrows(BusinessException.class, () -> service.trackOrder("HD-1001", null));
        assertThrows(BusinessException.class, () -> service.trackOrder(null, "0912345678"));

        when(hoaDonRepository.findByMaHoaDon("HD-1001")).thenReturn(Optional.of(order));
        BusinessException wrongPhone = assertThrows(BusinessException.class,
                () -> service.trackOrder("HD-1001", "0999999999"));
        assertEquals(HttpStatus.FORBIDDEN, wrongPhone.getStatus());

        when(hoaDonChiTietRepository.findAllByHoaDon(order)).thenReturn(List.of());
        when(lichSuRepository.findAllByHoaDonOrderByNgayTaoDesc(order)).thenReturn(List.of());
        CustomerOrderResponse res = service.trackOrder("HD-1001", "0912345678");
        assertEquals("HD-1001", res.getMaHoaDon());
    }

    @Test
    void createVnPayUrl_checksOwnershipAndDoesNotDoubleChargeShipping() {
        assertThrows(BusinessException.class,
                () -> service.createVnPayUrl("hd-1001", "http://localhost/return", "anonymousUser"));

        when(hoaDonRepository.findById("hd-1001")).thenReturn(Optional.of(order));
        when(khachHangRepository.findByTenTaiKhoan("owner1")).thenReturn(Optional.of(owner));
        when(paymentService.createPaymentUrl(any(PaymentRequest.class))).thenReturn("https://vnpay.test/pay");

        String url = service.createVnPayUrl("hd-1001", "http://localhost/return", "owner1");
        assertEquals("https://vnpay.test/pay", url);

        ArgumentCaptor<PaymentRequest> captor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).createPaymentUrl(captor.capture());
        assertEquals(new BigDecimal("530000"), captor.getValue().getAmount());
    }

    @Test
    void checkout_blocksAnonymousGuestFromUsingPersonalVoucherEvenIfPhoneMatchesCustomer() {
        com.example.be.entity.ChiTietSanPham ctsp = com.example.be.entity.ChiTietSanPham.builder()
                .giaBan(new BigDecimal("400000"))
                .soLuong(5)
                .xoaMem(false)
                .build();
        ctsp.setId("ctsp-1");
        ctsp.setTrangThai(com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG);

        com.example.be.entity.PhieuGiamGia personalVoucher = new com.example.be.entity.PhieuGiamGia();
        personalVoucher.setId("pgg-personal");
        personalVoucher.setMa("VIP100K");
        personalVoucher.setHinhThuc(com.example.be.infrastructure.constants.HinhThucPhieuGiamGia.CA_NHAN.name());
        personalVoucher.setLoaiPhieu("TIEN_MAT");
        personalVoucher.setSoTienGiam(new BigDecimal("100000"));
        personalVoucher.setTrangThai(com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG);
        personalVoucher.setSoLuong(1);

        owner.setSdt("0912345678");
        when(khachHangRepository.findFirstBySdt("0912345678")).thenReturn(Optional.of(owner));
        when(chiTietSanPhamRepository.findById("ctsp-1")).thenReturn(Optional.of(ctsp));
        when(chiTietDotGiamGiaRepository.findAllByChiTietSanPhamIdIn(anyList())).thenReturn(List.of());
        when(phieuGiamGiaRepository.findById("pgg-personal")).thenReturn(Optional.of(personalVoucher));

        com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest req =
                new com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest();
        com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest.CartItem item =
                new com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest.CartItem();
        item.setIdChiTietSanPham("ctsp-1");
        item.setSoLuong(1);
        item.setGiaDuKien(new BigDecimal("400000"));
        req.setItems(List.of(item));
        req.setTenNguoiNhan("Attacker");
        req.setSoDienThoai("0912345678");
        req.setEmail("owner@aerostride.me");
        req.setDiaChi("123 Test");
        req.setTinhThanh("Ha Noi");
        req.setQuanHuyen("Nam Tu Liem");
        req.setPhuongXa("My Dinh 2");
        req.setIdPhieuGiamGia("pgg-personal");
        req.setPhuongThucThanhToan("COD");

        for (String guestUser : new String[]{null, "", "anonymousUser"}) {
            BusinessException ex = assertThrows(BusinessException.class, () -> service.checkout(req, guestUser));
            assertTrue(ex.getMessage().contains("đăng nhập"));
        }
        verify(phieuGiamGiaCaNhanRepository, never()).markUsedIfUnused(anyString(), anyLong());
    }

    @Test
    void codOrder_disallowsRepayFlagAndBlocksCreateVnPayUrl() {
        com.example.be.entity.GiaoDichThanhToan codTx = com.example.be.entity.GiaoDichThanhToan.builder()
                .hoaDon(order)
                .loaiGiaoDich(com.example.be.infrastructure.constants.PaymentConstants.METHOD_COD)
                .build();
        order.getListsGiaoDichThanhToan().add(codTx);

        when(hoaDonRepository.findById("hd-1001")).thenReturn(Optional.of(order));
        when(khachHangRepository.findByTenTaiKhoan("owner1")).thenReturn(Optional.of(owner));
        when(hoaDonChiTietRepository.findAllByHoaDon(order)).thenReturn(List.of());
        when(lichSuRepository.findAllByHoaDonOrderByNgayTaoDesc(order)).thenReturn(List.of());

        CustomerOrderResponse detail = service.getOrderDetail("hd-1001", "owner1");
        assertTrue(detail.isLaTienMat());
        assertFalse(detail.isChoPhepThanhToanLai());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.createVnPayUrl("hd-1001", "http://localhost/return", "owner1"));
        assertTrue(ex.getMessage().contains("COD"));
        verify(paymentService, never()).createPaymentUrl(any());
    }

    @Test
    void checkout_withTienMatMethodRecordsCodTransactionAndDisallowsRepay() {
        com.example.be.entity.ChiTietSanPham ctsp = com.example.be.entity.ChiTietSanPham.builder()
                .giaBan(new BigDecimal("600000"))
                .soLuong(5)
                .xoaMem(false)
                .build();
        ctsp.setId("ctsp-1");
        ctsp.setTrangThai(com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG);

        com.example.be.entity.PhuongThucThanhToan ptCash = new com.example.be.entity.PhuongThucThanhToan();
        ptCash.setId("pt1");
        ptCash.setTen("Tiền mặt");

        when(khachHangRepository.findByTenTaiKhoan("owner1")).thenReturn(Optional.of(owner));
        when(chiTietSanPhamRepository.findById("ctsp-1")).thenReturn(Optional.of(ctsp));
        when(chiTietDotGiamGiaRepository.findAllByChiTietSanPhamIdIn(anyList())).thenReturn(List.of());
        when(hoaDonRepository.save(any(HoaDon.class))).thenAnswer(inv -> {
            HoaDon saved = inv.getArgument(0);
            saved.setId("hd-tienmat");
            return saved;
        });
        when(phuongThucRepository.findAll()).thenReturn(List.of(ptCash));
        when(giaoDichRepository.save(any(com.example.be.entity.GiaoDichThanhToan.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(hoaDonChiTietRepository.findAllByHoaDon(any(HoaDon.class))).thenReturn(List.of());
        when(lichSuRepository.findAllByHoaDonOrderByNgayTaoDesc(any(HoaDon.class))).thenReturn(List.of());

        com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest req =
                new com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest();
        com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest.CartItem item =
                new com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest.CartItem();
        item.setIdChiTietSanPham("ctsp-1");
        item.setSoLuong(1);
        item.setGiaDuKien(new BigDecimal("600000"));
        req.setItems(List.of(item));
        req.setTenNguoiNhan("Owner");
        req.setSoDienThoai("0912345678");
        req.setDiaChi("123 Test");
        req.setTinhThanh("Ha Noi");
        req.setQuanHuyen("Nam Tu Liem");
        req.setPhuongXa("My Dinh 2");
        req.setPhuongThucThanhToan("TIEN_MAT");

        CustomerOrderResponse res = service.checkout(req, "owner1");
        assertTrue(res.isLaTienMat());
        assertFalse(res.isChoPhepThanhToanLai());

        ArgumentCaptor<com.example.be.entity.GiaoDichThanhToan> gdCaptor =
                ArgumentCaptor.forClass(com.example.be.entity.GiaoDichThanhToan.class);
        verify(giaoDichRepository).save(gdCaptor.capture());
        assertEquals(com.example.be.infrastructure.constants.PaymentConstants.METHOD_COD,
                gdCaptor.getValue().getLoaiGiaoDich());
        assertEquals(ptCash, gdCaptor.getValue().getPhuongThucThanhToan());
    }
}
