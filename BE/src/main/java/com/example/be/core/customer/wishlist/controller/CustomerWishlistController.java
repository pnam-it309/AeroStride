package com.example.be.core.customer.wishlist.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.DanhSachYeuThich;
import com.example.be.entity.KhachHang;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.DanhSachYeuThichRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER + "/wishlist")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
public class CustomerWishlistController {

    private final DanhSachYeuThichRepository wishlistRepository;
    private final KhachHangRepository khachHangRepository;
    private final SanPhamRepository sanPhamRepository;

    private KhachHang requireCustomer(Authentication authentication) {
        return khachHangRepository.findByTenTaiKhoan(authentication.getName())
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng."));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getWishlist(Authentication authentication) {
        KhachHang kh = requireCustomer(authentication);
        List<DanhSachYeuThich> items = wishlistRepository.findByKhachHangIdOrderByNgayTaoDesc(kh.getId());
        List<Map<String, Object>> result = items.stream()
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
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/{sanPhamId}")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> addToWishlist(
            @PathVariable String sanPhamId,
            Authentication authentication) {
        KhachHang kh = requireCustomer(authentication);
        if (!wishlistRepository.existsByKhachHangIdAndSanPhamId(kh.getId(), sanPhamId)) {
            SanPham sp = sanPhamRepository.findById(sanPhamId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy sản phẩm."));
            wishlistRepository.save(DanhSachYeuThich.builder().khachHang(kh).sanPham(sp).build());
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Đã thêm vào danh sách yêu thích."));
    }

    @DeleteMapping("/{sanPhamId}")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> removeFromWishlist(
            @PathVariable String sanPhamId,
            Authentication authentication) {
        KhachHang kh = requireCustomer(authentication);
        wishlistRepository.deleteByKhachHangIdAndSanPhamId(kh.getId(), sanPhamId);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã bỏ khỏi danh sách yêu thích."));
    }

    @PostMapping("/sync")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> syncWishlist(
            @RequestBody List<String> productIds,
            Authentication authentication) {
        KhachHang kh = requireCustomer(authentication);
        if (productIds != null) {
            for (String spId : productIds) {
                if (spId != null && !spId.isBlank() && !wishlistRepository.existsByKhachHangIdAndSanPhamId(kh.getId(), spId)) {
                    sanPhamRepository.findById(spId).ifPresent(sp ->
                            wishlistRepository.save(DanhSachYeuThich.builder().khachHang(kh).sanPham(sp).build())
                    );
                }
            }
        }
        return ResponseEntity.ok(ApiResponse.success(null, "Đã đồng bộ danh sách yêu thích."));
    }
}
