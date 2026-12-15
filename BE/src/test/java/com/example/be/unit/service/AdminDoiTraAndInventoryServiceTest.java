package com.example.be.unit.service;

import com.example.be.core.admin.doitra.service.impl.AdminDoiTraServiceImpl;
import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.customer.backinstock.service.BackInStockService;
import com.example.be.entity.*;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.LichSuTonKhoRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminDoiTraAndInventoryServiceTest {

    @Mock
    private YeuCauDoiTraRepository yeuCauDoiTraRepository;
    @Mock
    private ChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock
    private LichSuTonKhoRepository lichSuTonKhoRepository;
    @Mock
    private BackInStockService backInStockService;

    @InjectMocks
    private InventoryLogService inventoryLogService;

    @Test
    void adjustStock_updatesQuantityLogsHistoryAndNotifiesSubscribers() {
        SanPham sp = new SanPham();
        sp.setTen("Aero Zoom");
        ChiTietSanPham ctsp = ChiTietSanPham.builder()
                .maChiTietSanPham("SKU1")
                .sanPham(sp)
                .soLuong(0)
                .build();
        ctsp.setId("ctsp-1");

        when(chiTietSanPhamRepository.findById("ctsp-1")).thenReturn(Optional.of(ctsp));
        when(backInStockService.notifySubscribersIfBackInStock(ctsp)).thenReturn(3);

        Map<String, Object> res = inventoryLogService.adjustStock(
                Map.of("idChiTietSanPham", "ctsp-1", "soLuongThayDoi", 5, "ghiChu", "Nhap moi"),
                "admin1");

        assertEquals(0, res.get("tonTruoc"));
        assertEquals(5, res.get("tonSau"));
        assertEquals(3, res.get("notifiedSubscribers"));
        verify(chiTietSanPhamRepository).save(ctsp);
        verify(lichSuTonKhoRepository).save(any(LichSuTonKho.class));
    }

    @Test
    void adjustStock_rejectsZeroDeltaOrMissingId() {
        assertThrows(BusinessException.class, () -> inventoryLogService.adjustStock(Map.of(), "admin1"));
        assertThrows(BusinessException.class, () -> inventoryLogService.adjustStock(
                Map.of("idChiTietSanPham", "ctsp-1", "soLuongThayDoi", 0), "admin1"));
    }

    @Test
    void adminDoiTra_approveRestocksAndRejectUpdatesStatus() {
        InventoryLogService logSvc = mock(InventoryLogService.class);
        AdminDoiTraServiceImpl doiTraSvc = new AdminDoiTraServiceImpl(
                yeuCauDoiTraRepository, chiTietSanPhamRepository, logSvc);

        ChiTietSanPham ctsp = ChiTietSanPham.builder().soLuong(4).build();
        ctsp.setId("ctsp-1");
        HoaDon hd = HoaDon.builder().maHoaDon("HD01").build();
        YeuCauDoiTra req = YeuCauDoiTra.builder()
                .hoaDon(hd)
                .chiTietSanPham(ctsp)
                .loaiYeuCau("TRA_HANG")
                .soLuong(2)
                .lyDo("Rong size")
                .trangThaiXuLy("CHO_DUYET")
                .build();
        req.setId("dt-1");

        when(yeuCauDoiTraRepository.findById("dt-1")).thenReturn(Optional.of(req));

        doiTraSvc.approve("dt-1", Map.of("ghiChuAdmin", "OK"), "admin1");
        assertEquals(6, ctsp.getSoLuong());
        assertEquals("DA_DUYET", req.getTrangThaiXuLy());
        verify(logSvc).recordChange(eq(ctsp), eq("DOI_TRA"), eq(2), eq(4), eq(6), eq("HD01"), any(), eq("admin1"));

        // Already processed -> throws
        assertThrows(BusinessException.class, () -> doiTraSvc.reject("dt-1", Map.of(), "admin1"));

        // Reject pending request
        req.setTrangThaiXuLy("CHO_DUYET");
        doiTraSvc.reject("dt-1", Map.of("ghiChuAdmin", "Khong du dieu kien"), "admin1");
        assertEquals("TU_CHOI", req.getTrangThaiXuLy());
        when(yeuCauDoiTraRepository.findByTrangThaiXuLyOrderByNgayTaoDesc("TU_CHOI")).thenReturn(List.of(req));
        assertEquals(1, doiTraSvc.list("TU_CHOI").size());
    }

    @Test
    void adminDoiTra_approveDoiSizeRejectsMissingVariantOrDesiredSize() {
        InventoryLogService logSvc = mock(InventoryLogService.class);
        AdminDoiTraServiceImpl doiTraSvc = new AdminDoiTraServiceImpl(
                yeuCauDoiTraRepository, chiTietSanPhamRepository, logSvc);

        YeuCauDoiTra missingVariant = YeuCauDoiTra.builder()
                .loaiYeuCau("DOI_SIZE")
                .sizeMongMuon("42")
                .soLuong(1)
                .trangThaiXuLy("CHO_DUYET")
                .build();
        missingVariant.setId("dt-missing-var");
        when(yeuCauDoiTraRepository.findById("dt-missing-var")).thenReturn(Optional.of(missingVariant));
        assertThrows(BusinessException.class, () -> doiTraSvc.approve("dt-missing-var", Map.of(), "admin1"));

        ChiTietSanPham ctsp = ChiTietSanPham.builder().soLuong(4).build();
        ctsp.setId("ctsp-1");
        YeuCauDoiTra missingSize = YeuCauDoiTra.builder()
                .chiTietSanPham(ctsp)
                .loaiYeuCau("DOI_SIZE")
                .soLuong(1)
                .trangThaiXuLy("CHO_DUYET")
                .build();
        missingSize.setId("dt-missing-size");
        when(yeuCauDoiTraRepository.findById("dt-missing-size")).thenReturn(Optional.of(missingSize));
        assertThrows(BusinessException.class, () -> doiTraSvc.approve("dt-missing-size", Map.of(), "admin1"));
    }
}
