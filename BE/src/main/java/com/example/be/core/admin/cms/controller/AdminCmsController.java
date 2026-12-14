package com.example.be.core.admin.cms.controller;

import com.example.be.core.admin.cms.service.AdminCmsService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.BannerTrangChu;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(RoutesConstant.ADMIN_CMS)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminCmsController {

    private final AdminCmsService adminCmsService;

    @GetMapping("/news")
    public ResponseEntity<ApiResponse<List<BaiVietTinTuc>>> listNews() {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.listNews()));
    }

    @PostMapping("/news")
    public ResponseEntity<ApiResponse<BaiVietTinTuc>> createNews(@RequestBody BaiVietTinTuc req) {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.createNews(req), "Tạo bài viết mới thành công."));
    }

    @PutMapping("/news/{id}")
    public ResponseEntity<ApiResponse<BaiVietTinTuc>> updateNews(@PathVariable String id, @RequestBody BaiVietTinTuc req) {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.updateNews(id, req), "Cập nhật bài viết thành công."));
    }

    @DeleteMapping("/news/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNews(@PathVariable String id) {
        adminCmsService.deleteNews(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa bài viết."));
    }

    @GetMapping("/banners")
    public ResponseEntity<ApiResponse<List<BannerTrangChu>>> listBanners() {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.listBanners()));
    }

    @PostMapping("/banners")
    public ResponseEntity<ApiResponse<BannerTrangChu>> createBanner(@RequestBody BannerTrangChu req) {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.createBanner(req), "Tạo banner thành công."));
    }

    @PutMapping("/banners/{id}")
    public ResponseEntity<ApiResponse<BannerTrangChu>> updateBanner(@PathVariable String id, @RequestBody BannerTrangChu req) {
        return ResponseEntity.ok(ApiResponse.success(adminCmsService.updateBanner(id, req), "Cập nhật banner thành công."));
    }

    @DeleteMapping("/banners/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBanner(@PathVariable String id) {
        adminCmsService.deleteBanner(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa banner."));
    }
}
