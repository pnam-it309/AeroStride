package com.example.be.core.admin.cms.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.BannerTrangChu;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.BaiVietTinTucRepository;
import com.example.be.repository.BannerTrangChuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping(RoutesConstant.ADMIN + "/cms")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminCmsController {

    private final BaiVietTinTucRepository tinTucRepository;
    private final BannerTrangChuRepository bannerRepository;

    // ─── Tin tức / Blog CRUD ─────────────────────────────────────────
    @GetMapping("/news")
    public ResponseEntity<ApiResponse<List<BaiVietTinTuc>>> listNews() {
        return ResponseEntity.ok(ApiResponse.success(tinTucRepository.findAllByOrderByNgayTaoDesc()));
    }

    @PostMapping("/news")
    public ResponseEntity<ApiResponse<BaiVietTinTuc>> createNews(@RequestBody BaiVietTinTuc req) {
        if (req.getTieuDe() == null || req.getTieuDe().isBlank()) {
            throw new BusinessException("Vui lòng nhập tiêu đề bài viết.");
        }
        if (req.getNgayDang() == null || req.getNgayDang().isBlank()) {
            req.setNgayDang(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        }
        if (req.getLuotThich() == null) req.setLuotThich(0);
        if (req.getHienThi() == null) req.setHienThi(true);
        return ResponseEntity.ok(ApiResponse.success(tinTucRepository.save(req), "Tạo bài viết mới thành công."));
    }

    @PutMapping("/news/{id}")
    public ResponseEntity<ApiResponse<BaiVietTinTuc>> updateNews(@PathVariable String id, @RequestBody BaiVietTinTuc req) {
        BaiVietTinTuc entity = tinTucRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy bài viết."));
        if (req.getTieuDe() != null) entity.setTieuDe(req.getTieuDe());
        if (req.getDanhMuc() != null) entity.setDanhMuc(req.getDanhMuc());
        if (req.getHinhAnh() != null) entity.setHinhAnh(req.getHinhAnh());
        if (req.getNgayDang() != null) entity.setNgayDang(req.getNgayDang());
        if (req.getTacGia() != null) entity.setTacGia(req.getTacGia());
        if (req.getTomTat() != null) entity.setTomTat(req.getTomTat());
        if (req.getNoiDung() != null) entity.setNoiDung(req.getNoiDung());
        if (req.getHienThi() != null) entity.setHienThi(req.getHienThi());
        return ResponseEntity.ok(ApiResponse.success(tinTucRepository.save(entity), "Cập nhật bài viết thành công."));
    }

    @DeleteMapping("/news/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNews(@PathVariable String id) {
        tinTucRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa bài viết."));
    }

    // ─── Banner Trang Chủ CRUD ───────────────────────────────────────
    @GetMapping("/banners")
    public ResponseEntity<ApiResponse<List<BannerTrangChu>>> listBanners() {
        return ResponseEntity.ok(ApiResponse.success(bannerRepository.findAllByOrderByThuTuAscNgayTaoDesc()));
    }

    @PostMapping("/banners")
    public ResponseEntity<ApiResponse<BannerTrangChu>> createBanner(@RequestBody BannerTrangChu req) {
        if (req.getTieuDe() == null || req.getTieuDe().isBlank()) {
            throw new BusinessException("Vui lòng nhập tiêu đề banner.");
        }
        if (req.getThuTu() == null) req.setThuTu(1);
        if (req.getHienThi() == null) req.setHienThi(true);
        return ResponseEntity.ok(ApiResponse.success(bannerRepository.save(req), "Tạo banner thành công."));
    }

    @PutMapping("/banners/{id}")
    public ResponseEntity<ApiResponse<BannerTrangChu>> updateBanner(@PathVariable String id, @RequestBody BannerTrangChu req) {
        BannerTrangChu entity = bannerRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy banner."));
        if (req.getTieuDe() != null) entity.setTieuDe(req.getTieuDe());
        if (req.getMoTaNgan() != null) entity.setMoTaNgan(req.getMoTaNgan());
        if (req.getNhanTag() != null) entity.setNhanTag(req.getNhanTag());
        if (req.getHinhAnh() != null) entity.setHinhAnh(req.getHinhAnh());
        if (req.getDuongDanDich() != null) entity.setDuongDanDich(req.getDuongDanDich());
        if (req.getThuTu() != null) entity.setThuTu(req.getThuTu());
        if (req.getHienThi() != null) entity.setHienThi(req.getHienThi());
        return ResponseEntity.ok(ApiResponse.success(bannerRepository.save(entity), "Cập nhật banner thành công."));
    }

    @DeleteMapping("/banners/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBanner(@PathVariable String id) {
        bannerRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa banner."));
    }
}
