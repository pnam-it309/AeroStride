package com.example.be.unit.service;

import com.example.be.core.admin.giaoca.model.request.AdminChotCaRequest;
import com.example.be.core.admin.giaoca.model.request.AdminMoCaRequest;
import com.example.be.core.admin.giaoca.model.response.AdminGiaoCaResponse;
import com.example.be.core.admin.giaoca.repository.AdminGiaoCaRepository;
import com.example.be.core.admin.giaoca.service.impl.AdminGiaoCaServiceImpl;
import com.example.be.core.admin.hoadon.repository.AdminHoaDonRepository;
import com.example.be.core.admin.lichlamviec.repository.AdminLichLamViecRepository;
import com.example.be.entity.CaLam;
import com.example.be.entity.GiaoCa;
import com.example.be.entity.LichLamViec;
import com.example.be.entity.NhanVien;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.NhanVienRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminGiaoCaServiceImplTest {

    @Mock
    private AdminGiaoCaRepository giaoCaRepository;
    @Mock
    private NhanVienRepository nhanVienRepository;
    @Mock
    private AdminHoaDonRepository hoaDonRepository;
    @Mock
    private AdminLichLamViecRepository lichLamViecRepository;

    @InjectMocks
    private AdminGiaoCaServiceImpl service;

    @Test
    void moCa_rejectsWhenShiftAlreadyOpen_andCreatesWhenClear() {
        NhanVien nv = new NhanVien();
        nv.setId("nv-1");
        nv.setMa("NV001");
        nv.setTen("Nhan Vien 1");

        AdminMoCaRequest req = new AdminMoCaRequest();
        req.setNhanVienId("nv-1");
        req.setTienBanDau(new BigDecimal("500000"));

        when(nhanVienRepository.findById("nv-1")).thenReturn(Optional.of(nv));
        when(giaoCaRepository.findGiaoCaHienTai("nv-1")).thenReturn(Optional.of(new GiaoCa()));
        assertThrows(BusinessException.class, () -> service.moCa(req));

        when(giaoCaRepository.findGiaoCaHienTai("nv-1")).thenReturn(Optional.empty());
        when(giaoCaRepository.save(any(GiaoCa.class))).thenAnswer(inv -> {
            GiaoCa gc = inv.getArgument(0);
            gc.setId("gc-1");
            return gc;
        });
        LichLamViec llv = LichLamViec.builder()
                .nhanVien(nv)
                .caLam(CaLam.builder().gioBatDau(LocalTime.now().plusHours(1)).build())
                .build();
        when(lichLamViecRepository.findByNhanVienIdAndNgayLam("nv-1", LocalDate.now())).thenReturn(List.of(llv));

        AdminGiaoCaResponse res = service.moCa(req);
        assertEquals("OPEN", res.getTrangThai());
        assertEquals(new BigDecimal("500000"), res.getTienBanDau());
        verify(lichLamViecRepository).save(llv);
    }

    @Test
    void getCaHienTai_andChotCa_computeRevenueAndDiscrepancy() {
        NhanVien nv = new NhanVien();
        nv.setId("nv-1");
        nv.setTenTaiKhoan("nv1");

        GiaoCa openGc = GiaoCa.builder()
                .maGiaoCa("GC1")
                .nhanVienTrongCa(nv)
                .tienBanDau(new BigDecimal("500000"))
                .trangThai("OPEN")
                .build();
        openGc.setId("gc-1");

        when(nhanVienRepository.findCurrentProfileByIdentifier("nv1")).thenReturn(Optional.of(nv));
        when(giaoCaRepository.findGiaoCaHienTai("nv-1")).thenReturn(Optional.of(openGc));

        AdminGiaoCaResponse current = service.getCaHienTai("ADMIN:nv1");
        assertNotNull(current);
        assertEquals("gc-1", current.getId());

        when(hoaDonRepository.calculateDoanhThuByGiaoCaId("gc-1")).thenReturn(new BigDecimal("1200000"));
        when(giaoCaRepository.save(any(GiaoCa.class))).thenAnswer(inv -> inv.getArgument(0));
        when(lichLamViecRepository.findByNhanVienIdAndNgayLam("nv-1", LocalDate.now())).thenReturn(List.of());

        AdminChotCaRequest chotReq = new AdminChotCaRequest();
        chotReq.setTienThucTe(new BigDecimal("1650000"));
        chotReq.setGhiChu("Thieu 50k");

        AdminGiaoCaResponse closed = service.chotCa("nv1", chotReq);
        assertEquals("CLOSED", closed.getTrangThai());
        assertEquals(new BigDecimal("1200000"), closed.getTongDoanhThu());
        assertEquals(new BigDecimal("-50000"), closed.getTienChenhLech());
    }
}
