package com.example.be.unit.service;

import com.example.be.core.customer.doitra.service.impl.CustomerDoiTraServiceImpl;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerDoiTraServiceImplTest {

    @Mock private YeuCauDoiTraRepository yeuCauDoiTraRepository;
    @Mock private HoaDonRepository hoaDonRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private ChiTietSanPhamRepository chiTietSanPhamRepository;

    @InjectMocks
    private CustomerDoiTraServiceImpl service;

    private KhachHang kh1;
    private KhachHang kh2;
    private HoaDon orderOfKh1;

    @BeforeEach
    void setUp() {
        kh1 = new KhachHang();
        kh1.setId("kh-1");
        kh1.setTenTaiKhoan("kh1");

        kh2 = new KhachHang();
        kh2.setId("kh-2");
        kh2.setTenTaiKhoan("kh2");

        orderOfKh1 = new HoaDon();
        orderOfKh1.setId("hd-1");
        orderOfKh1.setKhachHang(kh1);
        orderOfKh1.setTrangThai(OrderStatus.HOAN_THANH);
    }

    @Test
    void getByOrder_blocksUnauthorizedCustomer() {
        when(khachHangRepository.findByTenTaiKhoan("kh2")).thenReturn(Optional.of(kh2));
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(orderOfKh1));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getByOrder("hd-1", "kh2"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        verify(yeuCauDoiTraRepository, never()).findByHoaDonIdOrderByNgayTaoDesc(any());
    }

    @Test
    void getByOrder_returnsRequestsForOwner() {
        when(khachHangRepository.findByTenTaiKhoan("kh1")).thenReturn(Optional.of(kh1));
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(orderOfKh1));

        YeuCauDoiTra req = YeuCauDoiTra.builder()
                .hoaDon(orderOfKh1)
                .khachHang(kh1)
                .loaiYeuCau("DOI_SIZE")
                .soLuong(1)
                .lyDo("Chật mũi giày")
                .trangThaiXuLy("CHO_DUYET")
                .build();
        req.setId("dt-1");
        when(yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc("hd-1")).thenReturn(List.of(req));

        List<Map<String, Object>> result = service.getByOrder("hd-1", "kh1");
        assertEquals(1, result.size());
        assertEquals("DOI_SIZE", result.get(0).get("loaiYeuCau"));
    }

    @Test
    void createRequest_validatesCompletedOrderAndSaves() {
        com.example.be.entity.KichThuoc kt41 = new com.example.be.entity.KichThuoc();
        kt41.setId("kt-41");
        kt41.setTen("41");
        com.example.be.entity.ChiTietSanPham ctsp = com.example.be.entity.ChiTietSanPham.builder()
                .kichThuoc(kt41)
                .soLuong(5)
                .build();
        ctsp.setId("ctsp-1");
        com.example.be.entity.HoaDonChiTiet hdct = com.example.be.entity.HoaDonChiTiet.builder()
                .chiTietSanPham(ctsp)
                .soLuong(1)
                .build();
        orderOfKh1.setListsHoaDonChiTiet(java.util.Set.of(hdct));

        when(khachHangRepository.findByTenTaiKhoan("kh1")).thenReturn(Optional.of(kh1));
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(orderOfKh1));
        when(yeuCauDoiTraRepository.save(any(YeuCauDoiTra.class))).thenAnswer(inv -> {
            YeuCauDoiTra saved = inv.getArgument(0);
            saved.setId("dt-new");
            return saved;
        });

        Map<String, Object> res = service.createRequest(Map.of(
                "idHoaDon", "hd-1",
                "idChiTietSanPham", "ctsp-1",
                "loaiYeuCau", "DOI_SIZE",
                "sizeMongMuon", "42",
                "lyDo", "Cần đổi sang size 42"
        ), "kh1");
        assertEquals("dt-new", res.get("id"));
        assertEquals("CHO_DUYET", res.get("trangThaiXuLy"));
    }

    @Test
    void createRequest_doiSizeRequiresVariantAndDesiredSize() {
        when(khachHangRepository.findByTenTaiKhoan("kh1")).thenReturn(Optional.of(kh1));
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(orderOfKh1));

        BusinessException missingVariant = assertThrows(BusinessException.class, () -> service.createRequest(Map.of(
                "idHoaDon", "hd-1",
                "loaiYeuCau", "DOI_SIZE",
                "sizeMongMuon", "42",
                "lyDo", "Cần đổi sang size 42"
        ), "kh1"));
        assertTrue(missingVariant.getMessage().contains("sản phẩm"));

        BusinessException missingSize = assertThrows(BusinessException.class, () -> service.createRequest(Map.of(
                "idHoaDon", "hd-1",
                "idChiTietSanPham", "ctsp-1",
                "loaiYeuCau", "DOI_SIZE",
                "lyDo", "Cần đổi sang size 42"
        ), "kh1"));
        assertTrue(missingSize.getMessage().contains("kích thước"));
    }

    @Test
    void createRequest_traHangAllowsWholeOrderWithoutVariant() {
        when(khachHangRepository.findByTenTaiKhoan("kh1")).thenReturn(Optional.of(kh1));
        when(hoaDonRepository.findById("hd-1")).thenReturn(Optional.of(orderOfKh1));
        when(yeuCauDoiTraRepository.save(any(YeuCauDoiTra.class))).thenAnswer(inv -> {
            YeuCauDoiTra saved = inv.getArgument(0);
            saved.setId("dt-return");
            return saved;
        });

        Map<String, Object> res = service.createRequest(Map.of(
                "idHoaDon", "hd-1",
                "loaiYeuCau", "TRA_HANG",
                "lyDo", "Không vừa chân muốn hoàn trả"
        ), "kh1");
        assertEquals("dt-return", res.get("id"));
    }
}
