package com.example.be.unit.service;

import com.example.be.core.admin.lichlamviec.model.CaLamResponse;
import com.example.be.core.admin.lichlamviec.model.LichLamViecProjection;
import com.example.be.core.admin.lichlamviec.model.LichLamViecResponse;
import com.example.be.core.admin.lichlamviec.model.LichSuHoatDongResponse;
import com.example.be.core.admin.lichlamviec.model.request.AutoScheduleRequest;
import com.example.be.core.admin.lichlamviec.model.request.LichLamViecRequest;
import com.example.be.core.admin.lichlamviec.repository.AdminCaLamRepository;
import com.example.be.core.admin.lichlamviec.repository.AdminLichLamViecRepository;
import com.example.be.core.admin.lichlamviec.repository.AdminLichSuHoatDongRepository;
import com.example.be.core.admin.lichlamviec.service.impl.LichLamViecServiceImpl;
import com.example.be.entity.CaLam;
import com.example.be.entity.LichLamViec;
import com.example.be.entity.LichSuHoatDong;
import com.example.be.entity.NhanVien;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.NhanVienRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LichLamViecServiceImplTest {

    @Mock private AdminLichLamViecRepository lichLamViecRepository;
    @Mock private AdminCaLamRepository caLamRepository;
    @Mock private AdminLichSuHoatDongRepository lichSuHoatDongRepository;
    @Mock private NhanVienRepository nhanVienRepository;

    @InjectMocks
    private LichLamViecServiceImpl service;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllSchedulesAndShifts_mapsProjectionsAndEntities() {
        LichLamViecProjection proj = mock(LichLamViecProjection.class);
        when(proj.getId()).thenReturn("l-1");
        when(proj.getTenNhanVien()).thenReturn("Nguyen Van A");
        when(proj.getMaNhanVien()).thenReturn("NV01");
        when(proj.getTenCa()).thenReturn("Ca Sang");
        when(proj.getNgayLam()).thenReturn(LocalDate.of(2026, 6, 1));
        when(proj.getTrangThaiLich()).thenReturn(LichLamViec.TrangThaiLichLamViec.DUNG_GIO);

        when(lichLamViecRepository.searchScheduleProjections(null, null, null)).thenReturn(List.of(proj));

        List<LichLamViecResponse> schedules = service.getAllSchedules(null, "Tất cả", null);
        assertEquals(1, schedules.size());
        assertEquals("Nguyen Van A", schedules.get(0).getNhanVien());
        assertEquals("DUNG_GIO", schedules.get(0).getTrangThai());

        CaLam ca = CaLam.builder()
                .tenCa("Ca Sang")
                .gioBatDau(LocalTime.of(8, 0))
                .gioKetThuc(LocalTime.of(12, 0))
                .build();
        ca.setId("ca-1");
        when(caLamRepository.findByXoaMemFalse()).thenReturn(List.of(ca));

        List<CaLamResponse> shifts = service.getAllShifts();
        assertEquals(1, shifts.size());
        assertEquals("08:00", shifts.get(0).getGioBatDau());
    }

    @Test
    void addScheduleAndAutoSchedule_validatesAndSaves() {
        CaLam ca = CaLam.builder().tenCa("Ca Sang").gioBatDau(LocalTime.of(8, 0)).gioKetThuc(LocalTime.of(12, 0)).build();
        ca.setId("ca-1");

        NhanVien nv = new NhanVien();
        nv.setId("nv-1");
        nv.setMa("NV01");
        nv.setTen("Staff One");
        nv.setTenTaiKhoan("staff1");
        com.example.be.entity.PhanQuyen pq = new com.example.be.entity.PhanQuyen();
        pq.setTen(VaiTro.STAFF);
        nv.setPhanQuyen(pq);
        nv.setTrangThai(TrangThai.DANG_HOAT_DONG);
        nv.setXoaMem(false);

        when(caLamRepository.findByXoaMemFalse()).thenReturn(List.of(ca));
        when(nhanVienRepository.findAll()).thenReturn(List.of(nv));
        when(lichLamViecRepository.findByNhanVienIdAndCaLamIdAndNgayLam(eq("nv-1"), eq("ca-1"), any()))
                .thenReturn(Optional.empty());

        LichLamViecRequest req = new LichLamViecRequest();
        req.setNhanVien(List.of("NV01"));
        req.setCa(List.of("Ca Sang"));
        req.setNgay("2026-06-10");
        req.setTangCa(true);
        req.setGioBatDauTangCa("12:00");
        req.setGioKetThucTangCa("14:00");

        String msg = service.addSchedule(req);
        assertTrue(msg.contains("1 lịch làm việc"));
        verify(lichLamViecRepository).save(any(LichLamViec.class));

        // Invalid date range in autoSchedule
        AutoScheduleRequest badRange = new AutoScheduleRequest();
        badRange.setStartDate("2026-06-10");
        badRange.setEndDate("2026-06-01");
        assertThrows(BusinessException.class, () -> service.autoSchedule(badRange));

        AutoScheduleRequest validRange = new AutoScheduleRequest();
        validRange.setStartDate("2026-06-01");
        validRange.setEndDate("2026-06-02");
        when(lichLamViecRepository.findByNgayLamBetween(any(), any())).thenReturn(List.of());
        String autoMsg = service.autoSchedule(validRange);
        assertTrue(autoMsg.contains("2 ca làm việc"));
        verify(lichLamViecRepository).saveAll(anyList());
    }

    @Test
    void getActivityHistoryAndExportTemplate_workCleanly() throws IOException {
        LichSuHoatDong act = LichSuHoatDong.builder().hanhDong("Test").doiTuong("Obj").build();
        act.setId("a-1");
        act.setNgayTao(System.currentTimeMillis());
        when(lichSuHoatDongRepository.searchActivities(any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(act)));

        Page<LichSuHoatDongResponse> page = service.getActivityHistory("Test", "2026-06-01", PageRequest.of(0, 10));
        assertEquals(1, page.getTotalElements());

        byte[] xlsx = service.exportTemplate();
        assertTrue(xlsx.length > 0);

        service.deleteSchedule("l-1");
        verify(lichLamViecRepository).deleteById("l-1");
    }
}
