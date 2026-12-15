package com.example.be.unit.service;

import com.example.be.core.customer.cart.model.request.CustomerCartSyncItemRequest;
import com.example.be.core.customer.cart.model.request.CustomerCartSyncRequest;
import com.example.be.core.customer.cart.model.response.CustomerCartSyncResponse;
import com.example.be.core.customer.cart.repository.CustomerCartChiTietSanPhamRepository;
import com.example.be.core.customer.cart.service.impl.CustomerCartServiceImpl;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietDotGiamGiaRepository;
import com.example.be.entity.*;
import com.example.be.infrastructure.constants.TrangThai;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerCartServiceImplTest {

    @Mock
    private CustomerCartChiTietSanPhamRepository chiTietSanPhamRepository;
    @Mock
    private CustomerSanPhamChiTietDotGiamGiaRepository chiTietDotGiamGiaRepository;

    @InjectMocks
    private CustomerCartServiceImpl service;

    @Test
    void syncCart_returnsEmptyWhenRequestHasNoItems() {
        CustomerCartSyncRequest req = new CustomerCartSyncRequest();
        req.setItems(List.of());

        CustomerCartSyncResponse res = service.syncCart(req);
        assertTrue(res.getItems().isEmpty());
        assertEquals(BigDecimal.ZERO, res.getTongTien());
        verifyNoInteractions(chiTietSanPhamRepository);
    }

    @Test
    void syncCart_handlesMissingOutOfStockCappedQtyAndActiveDiscount() {
        SanPham sp = new SanPham();
        sp.setTen("Aero Zoom");
        sp.setHinhAnh("zoom.jpg");
        MauSac ms = new MauSac();
        ms.setTen("Đen");
        KichThuoc kt = new KichThuoc();
        kt.setTen("42");

        ChiTietSanPham valid = ChiTietSanPham.builder()
                .sanPham(sp)
                .mauSac(ms)
                .kichThuoc(kt)
                .maChiTietSanPham("SKU-1")
                .giaBan(new BigDecimal("1000000"))
                .soLuong(2)
                .build();
        valid.setId("ctsp-1");

        ChiTietSanPham zeroStock = ChiTietSanPham.builder()
                .sanPham(sp)
                .maChiTietSanPham("SKU-2")
                .giaBan(new BigDecimal("500000"))
                .soLuong(0)
                .build();
        zeroStock.setId("ctsp-2");

        DotGiamGia dot = new DotGiamGia();
        dot.setTen("Flash 20%");
        dot.setLoaiGiamGia("PHAN_TRAM");
        dot.setSoTienGiam(new BigDecimal("20"));
        dot.setTrangThai(TrangThai.DANG_HOAT_DONG);
        long now = System.currentTimeMillis();
        dot.setNgayBatDau(now - 60_000);
        dot.setNgayKetThuc(now + 60_000);
        ChiTietDotGiamGia rel = ChiTietDotGiamGia.builder()
                .chiTietSanPham(valid)
                .dotGiamGia(dot)
                .build();

        when(chiTietSanPhamRepository.findAllById(anyList())).thenReturn(List.of(valid, zeroStock));
        when(chiTietDotGiamGiaRepository.findAllByChiTietSanPhamIdIn(anyList())).thenReturn(List.of(rel));

        CustomerCartSyncItemRequest i1 = new CustomerCartSyncItemRequest();
        i1.setIdChiTietSanPham("ctsp-1");
        i1.setSoLuong(5); // exceeds stock=2 -> capped to 2
        CustomerCartSyncItemRequest i2 = new CustomerCartSyncItemRequest();
        i2.setIdChiTietSanPham("ctsp-2");
        i2.setSoLuong(1); // out of stock -> qty=0
        CustomerCartSyncItemRequest i3 = new CustomerCartSyncItemRequest();
        i3.setIdChiTietSanPham("missing");
        i3.setSoLuong(1);

        CustomerCartSyncRequest req = new CustomerCartSyncRequest();
        req.setItems(List.of(i1, i2, i3));

        CustomerCartSyncResponse res = service.syncCart(req);
        assertEquals(3, res.getItems().size());

        assertTrue(res.getItems().get(0).getIsAvailable());
        assertEquals(2, res.getItems().get(0).getSoLuong());
        assertEquals(new BigDecimal("800000"), res.getItems().get(0).getGiaBan());
        assertEquals(new BigDecimal("1000000"), res.getItems().get(0).getGiaGoc());
        assertEquals(20, res.getItems().get(0).getPhanTramGiam());
        assertEquals("Chỉ còn 2 sản phẩm", res.getItems().get(0).getMessage());

        assertFalse(res.getItems().get(1).getIsAvailable());
        assertEquals(0, res.getItems().get(1).getSoLuong());

        assertFalse(res.getItems().get(2).getIsAvailable());
        assertEquals("Sản phẩm không tồn tại", res.getItems().get(2).getMessage());

        // Total = 800,000 * 2 = 1,600,000
        assertEquals(0, new BigDecimal("1600000").compareTo(res.getTongTien()));
    }
}
