package com.example.be.unit.service;

import com.example.be.core.customer.wishlist.service.impl.CustomerWishlistServiceImpl;
import com.example.be.entity.DanhSachYeuThich;
import com.example.be.entity.KhachHang;
import com.example.be.entity.SanPham;
import com.example.be.repository.DanhSachYeuThichRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.SanPhamRepository;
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
class CustomerWishlistServiceImplTest {

    @Mock private DanhSachYeuThichRepository wishlistRepository;
    @Mock private KhachHangRepository khachHangRepository;
    @Mock private SanPhamRepository sanPhamRepository;

    @InjectMocks
    private CustomerWishlistServiceImpl service;

    @Test
    void wishlistCrudAndSyncWork() {
        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("user1");

        SanPham sp = new SanPham();
        sp.setId("sp-1");
        sp.setTen("Nike Pegasus");
        sp.setMa("SP01");
        sp.setXoaMem(false);

        when(khachHangRepository.findByTenTaiKhoan("user1")).thenReturn(Optional.of(kh));
        when(wishlistRepository.existsByKhachHangIdAndSanPhamId("kh-1", "sp-1")).thenReturn(false);
        when(sanPhamRepository.findById("sp-1")).thenReturn(Optional.of(sp));

        service.addToWishlist("user1", "sp-1");
        verify(wishlistRepository).save(any(DanhSachYeuThich.class));

        DanhSachYeuThich item = DanhSachYeuThich.builder().khachHang(kh).sanPham(sp).build();
        when(wishlistRepository.findByKhachHangIdOrderByNgayTaoDesc("kh-1")).thenReturn(List.of(item));
        List<Map<String, Object>> list = service.getWishlist("user1");
        assertEquals(1, list.size());
        assertEquals("Nike Pegasus", list.get(0).get("tenSanPham"));

        service.removeFromWishlist("user1", "sp-1");
        verify(wishlistRepository).deleteByKhachHangIdAndSanPhamId("kh-1", "sp-1");
    }
}
