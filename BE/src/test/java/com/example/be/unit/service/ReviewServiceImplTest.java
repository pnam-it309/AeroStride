package com.example.be.unit.service;

import com.example.be.core.admin.danhgia.service.ReviewConfigService;
import com.example.be.core.customer.review.model.request.ReviewRequest;
import com.example.be.core.customer.review.model.response.CustomerReviewResponse;
import com.example.be.core.customer.review.service.impl.ReviewServiceImpl;
import com.example.be.entity.DanhGiaSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock private DanhGiaSanPhamRepository danhGiaSanPhamRepository;
    @Mock private HoaDonRepository hoaDonRepository;
    @Mock private SanPhamRepository sanPhamRepository;
    @Mock private ChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private ReviewConfigService reviewConfigService;

    @InjectMocks
    private ReviewServiceImpl reviewService;

    private KhachHang kh1;
    private KhachHang kh2;
    private SanPham sp;
    private HoaDon hdOfKh2;

    @BeforeEach
    void setUp() {
        kh1 = new KhachHang();
        kh1.setId("kh-1");
        kh1.setTenTaiKhoan("user1");
        kh1.setTen("User One");

        kh2 = new KhachHang();
        kh2.setId("kh-2");
        kh2.setTenTaiKhoan("user2");

        sp = new SanPham();
        sp.setId("sp-1");
        sp.setTen("Aero Runner");

        hdOfKh2 = new HoaDon();
        hdOfKh2.setId("hd-2");
        hdOfKh2.setKhachHang(kh2);
        hdOfKh2.setTrangThai(OrderStatus.HOAN_THANH);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "N/A", List.of()));
    }

    @Test
    void submitReview_blocksImpersonatingAnotherCustomerId() {
        authenticateAs("user1");
        when(sanPhamRepository.findById("sp-1")).thenReturn(Optional.of(sp));
        when(khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa("user1", "user1", "user1", "user1"))
                .thenReturn(Optional.of(kh1));

        ReviewRequest req = new ReviewRequest();
        req.setIdSanPham("sp-1");
        req.setIdKhachHang("kh-2"); // IDOR attempt

        BusinessException ex = assertThrows(BusinessException.class, () -> reviewService.submitReview(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(danhGiaSanPhamRepository, never()).save(any());
    }

    @Test
    void submitReview_blocksReviewingAnotherCustomersOrder() {
        authenticateAs("user1");
        when(hoaDonRepository.findById("hd-2")).thenReturn(Optional.of(hdOfKh2));
        when(sanPhamRepository.findById("sp-1")).thenReturn(Optional.of(sp));
        when(khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa("user1", "user1", "user1", "user1"))
                .thenReturn(Optional.of(kh1));

        ReviewRequest req = new ReviewRequest();
        req.setIdHoaDon("hd-2");
        req.setIdSanPham("sp-1");

        BusinessException ex = assertThrows(BusinessException.class, () -> reviewService.submitReview(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void submitReview_succeedsForAuthenticatedOwner() {
        authenticateAs("user1");
        HoaDon hdOfKh1 = new HoaDon();
        hdOfKh1.setId("hd-1");
        hdOfKh1.setKhachHang(kh1);
        hdOfKh1.setTrangThai(OrderStatus.HOAN_THANH);

        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(hdOfKh1));
        when(sanPhamRepository.findById("sp-1")).thenReturn(Optional.of(sp));
        when(khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa("user1", "user1", "user1", "user1"))
                .thenReturn(Optional.of(kh1));
        when(reviewConfigService.isReviewContentAppropriate("Rất êm", 5)).thenReturn(true);
        when(reviewConfigService.isAutoApproveEnabled()).thenReturn(true);
        when(danhGiaSanPhamRepository.save(any(DanhGiaSanPham.class))).thenAnswer(inv -> {
            DanhGiaSanPham d = inv.getArgument(0);
            d.setId("rev-1");
            return d;
        });

        ReviewRequest req = new ReviewRequest();
        req.setIdHoaDon("hd-1");
        req.setIdSanPham("sp-1");
        req.setDiemDanhGia(5);
        req.setNoiDung("Rất êm");

        CustomerReviewResponse res = reviewService.submitReview(req);
        assertEquals("APPROVED", res.getTrangThai());
    }

    @Test
    void checkEligibility_requiresMatchingAuthenticatedUser() {
        authenticateAs("user1");
        when(khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa("user1", "user1", "user1", "user1"))
                .thenReturn(Optional.of(kh1));

        assertFalse(reviewService.checkEligibility("hd-2", "sp-1", "kh-2"));

        HoaDon hdOfKh1 = new HoaDon();
        hdOfKh1.setId("hd-1");
        hdOfKh1.setKhachHang(kh1);
        hdOfKh1.setTrangThai(OrderStatus.HOAN_THANH);
        hdOfKh1.setNgayCapNhat(System.currentTimeMillis());

        when(danhGiaSanPhamRepository.existsByHoaDon_IdAndSanPham_Id("hd-1", "sp-1")).thenReturn(false);
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(hdOfKh1));

        assertTrue(reviewService.checkEligibility("hd-1", "sp-1", "kh-1"));
    }
}
