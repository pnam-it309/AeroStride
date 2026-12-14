package com.example.be.core.customer.wishlist.service.impl;

import com.example.be.core.customer.wishlist.service.CustomerWishlistService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.DanhSachYeuThich;
import com.example.be.entity.KhachHang;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.DanhSachYeuThichRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerWishlistServiceImpl implements CustomerWishlistService {

    private final DanhSachYeuThichRepository wishlistRepository;
    private final KhachHangRepository khachHangRepository;
    private final SanPhamRepository sanPhamRepository;

    private KhachHang requireCustomer(String username) {
        return khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));
    }

    @Override
    public List<Map<String, Object>> getWishlist(String username) {
        KhachHang kh = requireCustomer(username);
        List<DanhSachYeuThich> items = wishlistRepository.findByKhachHangIdOrderByNgayTaoDesc(kh.getId());
        return items.stream()
                .filter(w -> w.getSanPham() != null && !Boolean.TRUE.equals(w.getSanPham().getXoaMem()))
                .map(w -> {
                    SanPham sp = w.getSanPham();
                    BigDecimal minPrice = sp.getChiTietSanPhams() != null
                            ? sp.getChiTietSanPhams().stream()
                                    .filter(v -> !Boolean.TRUE.equals(v.getXoaMem()) && v.getGiaBan() != null)
                                    .map(ChiTietSanPham::getGiaBan)
                                    .min(BigDecimal::compareTo)
                                    .orElse(BigDecimal.ZERO)
                            : BigDecimal.ZERO;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", sp.getId());
                    m.put("maSanPham", sp.getMa());
                    m.put("tenSanPham", sp.getTen());
                    m.put("tenThuongHieu", sp.getThuongHieu() != null ? sp.getThuongHieu().getTen() : "AEROSTRIDE");
                    m.put("hinhAnh", sp.getHinhAnh());
                    m.put("giaBanThapNhat", minPrice);
                    m.put("ngayThem", w.getNgayTao());
                    return m;
                })
                .toList();
    }

    @Override
    @Transactional
    public void addToWishlist(String username, String sanPhamId) {
        KhachHang kh = requireCustomer(username);
        if (!wishlistRepository.existsByKhachHangIdAndSanPhamId(kh.getId(), sanPhamId)) {
            SanPham sp = sanPhamRepository.findById(sanPhamId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sản phẩm.", HttpStatus.NOT_FOUND));
            wishlistRepository.save(DanhSachYeuThich.builder().khachHang(kh).sanPham(sp).build());
        }
    }

    @Override
    @Transactional
    public void removeFromWishlist(String username, String sanPhamId) {
        KhachHang kh = requireCustomer(username);
        wishlistRepository.deleteByKhachHangIdAndSanPhamId(kh.getId(), sanPhamId);
    }

    @Override
    @Transactional
    public void syncWishlist(String username, List<String> productIds) {
        KhachHang kh = requireCustomer(username);
        if (productIds == null) return;
        for (String spId : productIds) {
            if (spId != null && !spId.isBlank() && !wishlistRepository.existsByKhachHangIdAndSanPhamId(kh.getId(), spId)) {
                sanPhamRepository.findById(spId).ifPresent(sp ->
                        wishlistRepository.save(DanhSachYeuThich.builder().khachHang(kh).sanPham(sp).build())
                );
            }
        }
    }
}
