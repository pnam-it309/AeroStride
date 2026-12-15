package com.example.be.unit.service;

import com.example.be.core.customer.voucher.model.response.CustomerVoucherResponse;
import com.example.be.core.customer.voucher.repository.CustomerVoucherRepository;
import com.example.be.core.customer.voucher.service.impl.CustomerVoucherServiceImpl;
import com.example.be.entity.PhieuGiamGia;
import com.example.be.infrastructure.constants.HinhThucPhieuGiamGia;
import com.example.be.infrastructure.constants.TrangThai;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerVoucherServiceImplTest {

    @Mock
    private CustomerVoucherRepository voucherRepository;

    @InjectMocks
    private CustomerVoucherServiceImpl service;

    @Test
    void getPublicVouchers_filtersPersonalExpiredAndOutOfStock() {
        long now = System.currentTimeMillis();

        PhieuGiamGia validPublic = new PhieuGiamGia();
        validPublic.setId("v1");
        validPublic.setMa("PUB10");
        validPublic.setHinhThuc(HinhThucPhieuGiamGia.CONG_KHAI.name());
        validPublic.setLoaiPhieu("PHAN_TRAM");
        validPublic.setPhanTramGiamGia(10);
        validPublic.setSoLuong(5);
        validPublic.setNgayBatDau(now - 60_000);
        validPublic.setNgayKetThuc(now + 60_000);
        validPublic.setTrangThai(TrangThai.DANG_HOAT_DONG);

        PhieuGiamGia personal = new PhieuGiamGia();
        personal.setId("v2");
        personal.setHinhThuc(HinhThucPhieuGiamGia.CA_NHAN.name());
        personal.setTrangThai(TrangThai.DANG_HOAT_DONG);

        PhieuGiamGia expired = new PhieuGiamGia();
        expired.setId("v3");
        expired.setHinhThuc(HinhThucPhieuGiamGia.CONG_KHAI.name());
        expired.setNgayKetThuc(now - 1000);
        expired.setTrangThai(TrangThai.DANG_HOAT_DONG);

        PhieuGiamGia zeroQty = new PhieuGiamGia();
        zeroQty.setId("v4");
        zeroQty.setHinhThuc(HinhThucPhieuGiamGia.CONG_KHAI.name());
        zeroQty.setSoLuong(0);
        zeroQty.setTrangThai(TrangThai.DANG_HOAT_DONG);

        when(voucherRepository.findAllByTrangThai(TrangThai.DANG_HOAT_DONG))
                .thenReturn(List.of(validPublic, personal, expired, zeroQty));

        List<CustomerVoucherResponse> result = service.getPublicVouchers();
        assertEquals(1, result.size());
        assertEquals("PUB10", result.get(0).getMa());
    }

    @Test
    void getBestVoucherSuggestion_selectsHighestDiscountAndRespectsThresholds() {
        assertNull(service.getBestVoucherSuggestion(null));
        assertNull(service.getBestVoucherSuggestion(BigDecimal.ZERO));

        long now = System.currentTimeMillis();
        PhieuGiamGia pctCapped = new PhieuGiamGia();
        pctCapped.setId("v-pct");
        pctCapped.setMa("PCT20");
        pctCapped.setHinhThuc(HinhThucPhieuGiamGia.CONG_KHAI.name());
        pctCapped.setLoaiPhieu("PHAN_TRAM");
        pctCapped.setPhanTramGiamGia(20);
        pctCapped.setGiamToiDa(new BigDecimal("150000"));
        pctCapped.setDonHangToiThieu(new BigDecimal("500000"));
        pctCapped.setNgayBatDau(now - 60_000);
        pctCapped.setNgayKetThuc(now + 60_000);
        pctCapped.setSoLuong(-1);
        pctCapped.setTrangThai(TrangThai.DANG_HOAT_DONG);

        PhieuGiamGia cash = new PhieuGiamGia();
        cash.setId("v-cash");
        cash.setMa("CASH100K");
        cash.setHinhThuc(HinhThucPhieuGiamGia.CONG_KHAI.name());
        cash.setLoaiPhieu("TIEN_MAT");
        cash.setSoTienGiam(new BigDecimal("100000"));
        cash.setDonHangToiThieu(new BigDecimal("300000"));
        cash.setNgayBatDau(now - 60_000);
        cash.setNgayKetThuc(now + 60_000);
        cash.setSoLuong(10);
        cash.setTrangThai(TrangThai.DANG_HOAT_DONG);

        when(voucherRepository.findAllByTrangThai(TrangThai.DANG_HOAT_DONG))
                .thenReturn(List.of(pctCapped, cash));

        // At 1,000,000 VND: pctCapped = min(200k, 150k) = 150k > 100k
        CustomerVoucherResponse bestHigh = service.getBestVoucherSuggestion(new BigDecimal("1000000"));
        assertNotNull(bestHigh);
        assertEquals("PCT20", bestHigh.getMa());

        // At 400,000 VND: pctCapped ineligible (<500k), cash = 100k wins
        CustomerVoucherResponse bestMid = service.getBestVoucherSuggestion(new BigDecimal("400000"));
        assertNotNull(bestMid);
        assertEquals("CASH100K", bestMid.getMa());
    }
}
