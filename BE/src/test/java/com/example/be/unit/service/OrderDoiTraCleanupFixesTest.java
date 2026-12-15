package com.example.be.unit.service;

import com.example.be.core.admin.doitra.model.request.AdminDoiTraActionRequest;
import com.example.be.core.admin.doitra.service.impl.AdminDoiTraServiceImpl;
import com.example.be.core.admin.hoadon.repository.AdminHoaDonRepository;
import com.example.be.core.admin.hoadon.service.impl.AdminHoaDonServiceImpl;
import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.common.events.OrderPlacedEvent;
import com.example.be.core.customer.doitra.model.request.CustomerDoiTraRequest;
import com.example.be.core.customer.doitra.service.impl.CustomerDoiTraServiceImpl;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest;
import com.example.be.core.customer.order.model.response.CustomerOrderResponse;
import com.example.be.core.customer.order.repository.*;
import com.example.be.core.customer.order.service.InventoryReservationService;
import com.example.be.core.customer.order.service.impl.CustomerOrderServiceImpl;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietDotGiamGiaRepository;
import com.example.be.core.notification.EmailService;
import com.example.be.core.payment.PaymentService;
import com.example.be.entity.*;
import com.example.be.infrastructure.constants.HinhThucPhieuGiamGia;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.jobs.OrderCleanupJob;
import com.example.be.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderDoiTraCleanupFixesTest {

    @Mock private CustomerOrderHoaDonRepository custHoaDonRepo;
    @Mock private CustomerOrderHoaDonChiTietRepository custHdctRepo;
    @Mock private CustomerOrderChiTietSanPhamRepository custCtspRepo;
    @Mock private CustomerOrderKhachHangRepository custKhRepo;
    @Mock private CustomerOrderPhieuGiamGiaRepository custPggRepo;
    @Mock private CustomerOrderPhieuGiamGiaCaNhanRepository custPggCnRepo;
    @Mock private CustomerSanPhamChiTietDotGiamGiaRepository custDotGiamRepo;
    @Mock private CustomerOrderLichSuTrangThaiHoaDonRepository custLichSuRepo;
    @Mock private CustomerOrderGiaoDichThanhToanRepository custGdRepo;
    @Mock private CustomerOrderPhuongThucThanhToanRepository custPtRepo;
    @Mock private PaymentService paymentService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private DiaChiRepository diaChiRepo;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private InventoryReservationService inventoryReservationService;

    @Mock private YeuCauDoiTraRepository yeuCauDoiTraRepository;
    @Mock private HoaDonRepository hoaDonRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private ChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock private InventoryLogService inventoryLogService;

    @Mock private AdminHoaDonRepository adminHoaDonRepository;
    @Mock private HoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private LichSuTrangThaiHoaDonRepository lichSuTrangThaiHoaDonRepository;
    @Mock private NhanVienRepository nhanVienRepository;
    @Mock private TemplateEngine templateEngine;
    @Mock private com.example.be.core.admin.hoadon.mapper.AdminHoaDonMapper adminHoaDonMapper;
    @Mock private EmailService emailService;
    @Mock private PhieuGiamGiaRepository phieuGiamGiaRepository;
    @Mock private PhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;
    @Mock private LoyaltyService loyaltyService;

    @Mock private EntityManager entityManager;

    private CustomerOrderServiceImpl createCustomerOrderService() {
        return new CustomerOrderServiceImpl(
                custHoaDonRepo, custHdctRepo, custCtspRepo, custKhRepo, custPggRepo,
                custPggCnRepo, custDotGiamRepo, custLichSuRepo, custGdRepo, custPtRepo,
                paymentService, eventPublisher, diaChiRepo, passwordEncoder, inventoryReservationService
        );
    }

    @Test
    void customerCheckout_enforcesPersonalVoucherOwnership_andAutoConfirmsZeroVndVnpay() {
        CustomerOrderServiceImpl service = createCustomerOrderService();

        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("cust1");
        kh.setTen("Customer One");

        SanPham sp = new SanPham();
        sp.setTen("Aero Pro");
        sp.setTrangThai(TrangThai.DANG_HOAT_DONG);
        ChiTietSanPham ctsp = ChiTietSanPham.builder()
                .sanPham(sp)
                .giaBan(new BigDecimal("600000"))
                .soLuong(10)
                .xoaMem(false)
                .build();
        ctsp.setId("ctsp-1");
        ctsp.setTrangThai(TrangThai.DANG_HOAT_DONG);

        PhieuGiamGia voucher = new PhieuGiamGia();
        voucher.setId("pgg-1");
        voucher.setMa("FREE600K");
        voucher.setTen("Free Voucher");
        voucher.setHinhThuc(HinhThucPhieuGiamGia.CA_NHAN.name());
        voucher.setLoaiPhieu("TIEN_MAT");
        voucher.setSoTienGiam(new BigDecimal("600000"));
        voucher.setTrangThai(TrangThai.DANG_HOAT_DONG);
        voucher.setSoLuong(1);

        when(custKhRepo.findByTenTaiKhoan("cust1")).thenReturn(Optional.of(kh));
        when(custCtspRepo.findById("ctsp-1")).thenReturn(Optional.of(ctsp));
        when(custDotGiamRepo.findAllByChiTietSanPhamIdIn(anyList())).thenReturn(List.of());
        when(custPggRepo.findById("pgg-1")).thenReturn(Optional.of(voucher));
        when(custPggCnRepo.findByKhachHangId("kh-1")).thenReturn(List.of());

        CustomerOrderCheckoutRequest req = new CustomerOrderCheckoutRequest();
        CustomerOrderCheckoutRequest.CartItem item = new CustomerOrderCheckoutRequest.CartItem();
        item.setIdChiTietSanPham("ctsp-1");
        item.setSoLuong(1);
        item.setGiaDuKien(new BigDecimal("600000"));
        req.setItems(List.of(item));
        req.setTenNguoiNhan("Customer One");
        req.setSoDienThoai("0901234567");
        req.setEmail("cust1@aerostride.me");
        req.setDiaChi("123 Le Loi");
        req.setTinhThanh("Ha Noi");
        req.setQuanHuyen("Nam Tu Liem");
        req.setPhuongXa("My Dinh 2");
        req.setIdPhieuGiamGia("pgg-1");
        req.setPhuongThucThanhToan("VNPAY");

        assertThrows(BusinessException.class, () -> service.checkout(req, "cust1"));

        PhieuGiamGiaCaNhan ownPersonal = new PhieuGiamGiaCaNhan();
        ownPersonal.setId("pggcn-own");
        ownPersonal.setKhachHang(kh);
        ownPersonal.setPhieuGiamGia(voucher);
        ownPersonal.setDaSuDung(false);
        ownPersonal.setXoaMem(false);

        when(custPggCnRepo.findByKhachHangId("kh-1")).thenReturn(List.of(ownPersonal));
        when(custPggCnRepo.markUsedIfUnused(eq("pggcn-own"), anyLong())).thenReturn(1);
        when(custPggRepo.decrementQuantityIfAvailable("pgg-1")).thenReturn(1);
        when(custHoaDonRepo.save(any(HoaDon.class))).thenAnswer(inv -> {
            HoaDon h = inv.getArgument(0);
            if (h.getId() == null) h.setId("hd-0vnd");
            return h;
        });

        CustomerOrderResponse zeroOrder = service.checkout(req, "cust1");
        assertEquals(OrderStatus.XAC_NHAN.name(), zeroOrder.getTrangThai());
        verify(inventoryReservationService).reserveForOrder(eq("hd-0vnd"), anyMap(), anyLong());
        verify(inventoryReservationService).commitForOrder("hd-0vnd");
        verify(eventPublisher).publishEvent(any(OrderPlacedEvent.class));
        verify(paymentService, never()).createPaymentUrl(any());
    }

    @Test
    void customerAndAdminCancelOrder_restoresPersonalVoucher() {
        CustomerOrderServiceImpl custService = createCustomerOrderService();
        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("cust1");
        PhieuGiamGiaCaNhan pggCn = new PhieuGiamGiaCaNhan();
        pggCn.setId("pggcn-1");
        pggCn.setDaSuDung(true);
        HoaDon hd = HoaDon.builder()
                .maHoaDon("HD-CANCEL")
                .khachHang(kh)
                .trangThai(OrderStatus.CHO_XAC_NHAN)
                .phieuGiamGiaCaNhan(pggCn)
                .listsHoaDonChiTiet(new HashSet<>())
                .build();
        hd.setId("hd-cancel");

        when(custKhRepo.findByTenTaiKhoan("cust1")).thenReturn(Optional.of(kh));
        when(custHoaDonRepo.findById("hd-cancel")).thenReturn(Optional.of(hd));

        custService.cancelOrder("hd-cancel", "cust1");
        assertFalse(pggCn.getDaSuDung());
        verify(custPggCnRepo).save(pggCn);

        pggCn.setDaSuDung(true);
        AdminHoaDonServiceImpl adminService = new AdminHoaDonServiceImpl(
                adminHoaDonRepository, hoaDonChiTietRepository, lichSuTrangThaiHoaDonRepository,
                nhanVienRepository, chiTietSanPhamRepository, khachHangRepository, templateEngine,
                adminHoaDonMapper, emailService, paymentService, phieuGiamGiaRepository,
                phieuGiamGiaCaNhanRepository, loyaltyService, inventoryReservationService
        );
        ReflectionTestUtils.setField(adminService, "frontendUrl", "https://aerostride.me");
        when(adminHoaDonRepository.findDetailById("hd-cancel")).thenReturn(Optional.of(hd));
        when(adminHoaDonRepository.save(any(HoaDon.class))).thenAnswer(inv -> inv.getArgument(0));
        when(adminHoaDonMapper.toDetailResponse(any())).thenReturn(com.example.be.core.admin.hoadon.model.response.AdminHoaDonDetailResponse.builder().build());
        hd.setTrangThai(OrderStatus.CHO_XAC_NHAN);

        adminService.updateStatus("hd-cancel", OrderStatus.DA_HUY.ordinal(), "Admin cancel");
        assertFalse(pggCn.getDaSuDung());
        verify(phieuGiamGiaCaNhanRepository).save(pggCn);
    }

    @Test
    void customerAndAdminDoiTra_enforcesValidationDeductsSizeStockAndRevokesLoyalty() {
        CustomerDoiTraServiceImpl custDoiTra = new CustomerDoiTraServiceImpl(
                yeuCauDoiTraRepository, hoaDonRepository, khachHangRepository, chiTietSanPhamRepository);

        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("cust1");
        kh.setDiemTichLuy(500);
        kh.setHangThanhVien("BAC");

        SanPham sp = new SanPham();
        sp.setId("sp-1");
        sp.setTen("Aero Run");
        MauSac ms = new MauSac();
        ms.setId("ms-1");
        KichThuoc kt41 = new KichThuoc();
        kt41.setId("kt-41");
        kt41.setTen("41");
        KichThuoc kt42 = new KichThuoc();
        kt42.setId("kt-42");
        kt42.setTen("42");

        ChiTietSanPham oldVariant = ChiTietSanPham.builder().sanPham(sp).mauSac(ms).kichThuoc(kt41).soLuong(5).build();
        oldVariant.setId("ctsp-41");
        ChiTietSanPham newVariant = ChiTietSanPham.builder().sanPham(sp).mauSac(ms).kichThuoc(kt42).soLuong(3).build();
        newVariant.setId("ctsp-42");

        HoaDonChiTiet hdct = HoaDonChiTiet.builder().chiTietSanPham(oldVariant).soLuong(1).donGia(new BigDecimal("1000000")).build();
        HoaDon hd = HoaDon.builder()
                .maHoaDon("HD-DT")
                .khachHang(kh)
                .trangThai(OrderStatus.HOAN_THANH)
                .tongTienSauGiam(new BigDecimal("1000000"))
                .listsHoaDonChiTiet(Set.of(hdct))
                .build();
        hd.setId("hd-dt");

        when(khachHangRepository.findByTenTaiKhoan("cust1")).thenReturn(Optional.of(kh));
        when(hoaDonRepository.findById("hd-dt")).thenReturn(Optional.of(hd));

        CustomerDoiTraRequest badVariant = CustomerDoiTraRequest.builder()
                .idHoaDon("hd-dt").idChiTietSanPham("other-var").loaiYeuCau("DOI_SIZE").soLuong(1).sizeMongMuon("42").lyDo("Chật chân").build();
        assertThrows(BusinessException.class, () -> custDoiTra.createRequest(badVariant, "cust1"));

        CustomerDoiTraRequest overQty = CustomerDoiTraRequest.builder()
                .idHoaDon("hd-dt").idChiTietSanPham("ctsp-41").loaiYeuCau("DOI_SIZE").soLuong(2).sizeMongMuon("42").lyDo("Chật chân").build();
        assertThrows(BusinessException.class, () -> custDoiTra.createRequest(overQty, "cust1"));

        when(yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc("hd-dt")).thenReturn(List.of());
        when(yeuCauDoiTraRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CustomerDoiTraRequest validReq = CustomerDoiTraRequest.builder()
                .idHoaDon("hd-dt").idChiTietSanPham("ctsp-41").loaiYeuCau("DOI_SIZE").soLuong(1).sizeMongMuon("42").lyDo("Chật chân quá").build();
        assertNotNull(custDoiTra.createRequest(validReq, "cust1"));

        AdminDoiTraServiceImpl adminDoiTra = new AdminDoiTraServiceImpl(
                yeuCauDoiTraRepository, chiTietSanPhamRepository, inventoryLogService, hoaDonRepository, khachHangRepository);

        YeuCauDoiTra exchange = YeuCauDoiTra.builder()
                .hoaDon(hd).khachHang(kh).chiTietSanPham(oldVariant).loaiYeuCau("DOI_SIZE").soLuong(1).sizeMongMuon("42").trangThaiXuLy("CHO_DUYET").build();
        exchange.setId("dt-1");
        when(yeuCauDoiTraRepository.findById("dt-1")).thenReturn(Optional.of(exchange));
        when(chiTietSanPhamRepository.findAllBySanPhamId("sp-1")).thenReturn(List.of(oldVariant, newVariant));
        when(yeuCauDoiTraRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        adminDoiTra.approve("dt-1", new AdminDoiTraActionRequest("OK"), "admin1");
        assertEquals(6, oldVariant.getSoLuong());
        assertEquals(2, newVariant.getSoLuong());
        verify(inventoryLogService).recordChange(eq(oldVariant), eq("DOI_TRA"), eq(1), eq(5), eq(6), eq("HD-DT"), anyString(), eq("admin1"));
        verify(inventoryLogService).recordChange(eq(newVariant), eq("DOI_SIZE_OUT"), eq(-1), eq(3), eq(2), eq("HD-DT"), anyString(), eq("admin1"));

        YeuCauDoiTra refund = YeuCauDoiTra.builder()
                .hoaDon(hd).khachHang(kh).chiTietSanPham(oldVariant).loaiYeuCau("TRA_HANG").soLuong(1).trangThaiXuLy("CHO_DUYET").build();
        refund.setId("dt-2");
        when(yeuCauDoiTraRepository.findById("dt-2")).thenReturn(Optional.of(refund));

        adminDoiTra.approve("dt-2", new AdminDoiTraActionRequest("Refund approved"), "admin1");
        assertEquals(400, kh.getDiemTichLuy());
        assertEquals(new BigDecimal("1000000"), hd.getPhiHoanHang());
        assertEquals(Boolean.FALSE, hd.getDaHoanPhi());
        verify(hoaDonRepository).save(hd);
        verify(khachHangRepository).save(kh);
    }

    @Test
    @SuppressWarnings("unchecked")
    void orderCleanupJob_restoresStockAndCleansChildrenBeforeDeletingHoaDon() {
        OrderCleanupJob job = new OrderCleanupJob(entityManager);
        ReflectionTestUtils.setField(job, "thresholdMs", 3_600_000L);

        ChiTietSanPham ctsp = new ChiTietSanPham();
        ctsp.setId("ctsp-1");
        HoaDonChiTiet item = HoaDonChiTiet.builder().chiTietSanPham(ctsp).soLuong(2).build();

        TypedQuery<String> idQuery = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("SELECT hd.id FROM HoaDon"), eq(String.class))).thenReturn(idQuery);
        when(idQuery.setParameter(anyString(), any())).thenReturn(idQuery);
        when(idQuery.getResultList()).thenReturn(List.of("hd-zombie"));

        TypedQuery<HoaDonChiTiet> itemQuery = mock(TypedQuery.class);
        when(entityManager.createQuery(contains("SELECT hdct FROM HoaDonChiTiet"), eq(HoaDonChiTiet.class))).thenReturn(itemQuery);
        when(itemQuery.setParameter(anyString(), any())).thenReturn(itemQuery);
        when(itemQuery.getResultList()).thenReturn(List.of(item));

        Query updateOrDeleteQuery = mock(Query.class);
        when(entityManager.createQuery(argThat((String s) -> s != null && (s.startsWith("UPDATE") || s.startsWith("DELETE")))))
                .thenReturn(updateOrDeleteQuery);
        when(updateOrDeleteQuery.setParameter(anyString(), any())).thenReturn(updateOrDeleteQuery);
        when(updateOrDeleteQuery.executeUpdate()).thenReturn(1);

        job.execute();

        verify(entityManager).createQuery(contains("UPDATE ChiTietSanPham"));
        verify(entityManager).createQuery(contains("DELETE FROM InventoryReservation"));
        verify(entityManager).createQuery(contains("DELETE FROM LichSuTrangThaiHoaDon"));
        verify(entityManager).createQuery(contains("DELETE FROM GiaoDichThanhToan"));
        verify(entityManager).createQuery(contains("DELETE FROM HoaDonChiTiet"));
        verify(entityManager).createQuery(contains("DELETE FROM HoaDon hd"));
    }
}
