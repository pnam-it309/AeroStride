package com.example.be.unit.service;

import com.example.be.core.admin.thongke.model.response.AdminThongKeResponse;
import com.example.be.core.admin.thongke.repository.AdminThongKeRepository;
import com.example.be.core.admin.thongke.service.impl.AdminThongKeServiceImpl;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.SanPhamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminThongKeServiceImplTest {

    @Mock
    private AdminThongKeRepository thongKeRepository;
    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private SanPhamRepository sanPhamRepository;

    @InjectMocks
    private AdminThongKeServiceImpl service;

    @Test
    void getTongQuan_andExportExcel_generateStatsAndWorkbook() {
        Object[] overview = new Object[]{
                new BigDecimal("10000000"), 10L, 5L, 2L, 1L, 1L, 1L,
                new BigDecimal("2000000"), new BigDecimal("1000000"), new BigDecimal("500000")
        };
        when(thongKeRepository.getOverviewStats(any(), any())).thenReturn(Collections.singletonList(overview));
        Object[] orderType = new Object[]{new BigDecimal("4000000"), 4L, new BigDecimal("6000000"), 6L};
        when(thongKeRepository.getOrderTypeStats(any(), any())).thenReturn(Collections.singletonList(orderType));
        when(khachHangRepository.count()).thenReturn(20L);
        when(sanPhamRepository.count()).thenReturn(15L);
        when(thongKeRepository.getTopProductsData(any(), any(), any(Pageable.class)))
                .thenReturn(Collections.singletonList(new Object[]{"SP01", "Air Run", "Nike", new BigDecimal("3000000"), 3L}));
        when(thongKeRepository.getBrandRevenueData(any(), any()))
                .thenReturn(Collections.singletonList(new Object[]{"Nike", new BigDecimal("3000000")}));
        when(thongKeRepository.getCustomerPurchaseStats(any(), any()))
                .thenReturn(Collections.singletonList(new Object[]{"Nguyen A", new BigDecimal("2000000"), 2L, 2L, 0L}));
        when(thongKeRepository.getEmployeeRevenueStats(any(), any()))
                .thenReturn(Collections.singletonList(new Object[]{"NV01", "Staff A", new BigDecimal("4000000"), 4L, 4L}));
        Object[] cycle = new Object[]{
                new BigDecimal("500000"), 1L, new BigDecimal("2000000"), 3L,
                new BigDecimal("5000000"), 5L, new BigDecimal("10000000"), 10L
        };
        when(thongKeRepository.getAllRevenueCycles(any(), any(), any(), any(), any())).thenReturn(Collections.singletonList(cycle));
        when(thongKeRepository.getDoanhThuTheoNgayFast(any(), any()))
                .thenReturn(Collections.singletonList(new Object[]{"2026-01-01", new BigDecimal("1000000"), 2L}));

        AdminThongKeResponse res = service.getTongQuan(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertEquals(new BigDecimal("10000000"), res.getTongDoanhThu());
        assertEquals(new BigDecimal("2000000.00"), res.getGiaTriTrungBinh());
        assertEquals(4, res.getChuKyDoanhThu().size());
        assertEquals(1, res.getTopSanPhamBanChay().size());

        byte[] xlsx = service.exportExcelBaoCao(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));
        assertNotNull(xlsx);
        assertTrue(xlsx.length > 0);
    }

    @Test
    void getDonHangGanDay_andGetProductStatistics_mapRows() {
        when(thongKeRepository.getDonHangGanDay(any(PageRequest.class)))
                .thenReturn(Collections.singletonList(new Object[]{"hd-1", "HD001", "Khach", 1700000000L, new BigDecimal("500000"), 4, "ONLINE"}));
        var recent = service.getDonHangGanDay(5);
        assertEquals(1, recent.size());
        assertEquals("HD001", recent.get(0).getMaHoaDon());

        Object[] prodRow = new Object[]{"SP01", "SKU1", "Air", "Nike", "Black", "42", new BigDecimal("1000000"), 2L};
        when(thongKeRepository.getProductStatistics(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(Collections.singletonList(prodRow)));
        var pageRes = service.getProductStatistics(null, null, "Air", null, 0, 10, "bestSelling");
        assertEquals(1, pageRes.getContent().size());
        assertEquals("SKU1", pageRes.getContent().get(0).getMaSku());
    }
}
