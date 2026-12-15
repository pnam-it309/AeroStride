package com.example.be.unit.service;

import com.example.be.core.admin.cms.service.impl.AdminCmsServiceImpl;
import com.example.be.core.admin.lienhe.service.impl.AdminLienHeServiceImpl;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.entity.*;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminCmsLienHeAndLoyaltyServiceTest {

    @Mock private BaiVietTinTucRepository tinTucRepository;
    @Mock private BannerTrangChuRepository bannerRepository;
    @Mock private LienHeRepository lienHeRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private PhieuGiamGiaRepository phieuGiamGiaRepository;
    @Mock private PhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;

    @Test
    void adminCms_validatesAndSavesNewsAndBanners() {
        AdminCmsServiceImpl cmsService = new AdminCmsServiceImpl(tinTucRepository, bannerRepository);

        assertThrows(BusinessException.class, () -> cmsService.createNews(new BaiVietTinTuc()));
        when(tinTucRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        BaiVietTinTuc news = cmsService.createNews(BaiVietTinTuc.builder().tieuDe("Tin moi").danhMuc("Su kien").build());
        assertTrue(news.getHienThi());
        assertNotNull(news.getNgayDang());

        assertThrows(BusinessException.class, () -> cmsService.createBanner(new BannerTrangChu()));
        when(bannerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        BannerTrangChu banner = cmsService.createBanner(BannerTrangChu.builder().tieuDe("Sale 50%").build());
        assertEquals(1, banner.getThuTu());
    }

    @Test
    void adminLienHe_filtersAndValidatesStatus() {
        AdminLienHeServiceImpl lienHeService = new AdminLienHeServiceImpl(lienHeRepository);

        LienHe lh = LienHe.builder().ten("Minh").email("minh@test.com").trangThaiXuLy("MOI").build();
        lh.setId("lh-1");
        when(lienHeRepository.findAllByOrderByNgayTaoDesc()).thenReturn(List.of(lh));
        assertEquals(1, lienHeService.list(null, "minh").size());

        when(lienHeRepository.findById("lh-1")).thenReturn(Optional.of(lh));
        assertThrows(BusinessException.class,
                () -> lienHeService.updateStatus("lh-1", Map.of("trangThai", "INVALID")));

        when(lienHeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        LienHe updated = lienHeService.updateStatus("lh-1", Map.of("trangThai", "DA_PHAN_HOI"));
        assertEquals("DA_PHAN_HOI", updated.getTrangThaiXuLy());
    }

    @Test
    void loyaltyService_awardsPointsAndRedeemsVoucher() {
        LoyaltyService loyaltyService = new LoyaltyService(khachHangRepository, phieuGiamGiaRepository, phieuGiamGiaCaNhanRepository);

        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("vip1");
        kh.setDiemTichLuy(450);

        HoaDon hd = HoaDon.builder().khachHang(kh).tongTienSauGiam(new BigDecimal("600000")).build();
        int earned = loyaltyService.awardPointsForCompletedOrder(hd);
        assertEquals(60, earned);
        assertEquals(510, kh.getDiemTichLuy());
        assertEquals("BAC", kh.getHangThanhVien());

        when(khachHangRepository.findByTenTaiKhoan("vip1")).thenReturn(Optional.of(kh));
        when(khachHangRepository.deductLoyaltyPointsIfEnough("kh-1", 100)).thenReturn(1);
        when(phieuGiamGiaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(phieuGiamGiaCaNhanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<String, Object> redeemed = loyaltyService.redeemVoucherByUsername("vip1", "VOUCHER_50K");
        assertEquals(410, redeemed.get("remainingPoints"));
        assertTrue(String.valueOf(redeemed.get("voucherCode")).startsWith("LOYALTY-"));
        assertEquals("BAC", kh.getHangThanhVien(), "Redeeming points must not downgrade loyalty tier");
    }
}
