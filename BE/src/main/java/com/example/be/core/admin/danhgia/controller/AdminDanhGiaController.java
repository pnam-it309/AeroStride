package com.example.be.core.admin.danhgia.controller;

import com.example.be.core.admin.danhgia.model.request.AdminDanhGiaFilterRequest;
import com.example.be.core.admin.danhgia.model.response.AdminDanhGiaConfigResponse;
import com.example.be.core.admin.danhgia.model.response.AdminDanhGiaResponse;
import com.example.be.core.admin.danhgia.service.AdminDanhGiaService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.DanhGiaSanPham;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.utils.SearchUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN_DANH_GIA)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminDanhGiaController {

    private final AdminDanhGiaService service;

    private static final java.util.Set<String> ALLOWED_SORT_FIELDS = java.util.Set.of("ngayTao", "diemDanhGia", "trangThai", "id");

    @GetMapping
    public ResponseEntity<ApiResponse> getDanhGiaList(
            @ModelAttribute AdminDanhGiaFilterRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "ngayTao") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = SearchUtils.clampPageSize(size);
        String safeSortBy = SearchUtils.sanitizeSortField(sortBy, ALLOWED_SORT_FIELDS, "ngayTao");
        Sort.Direction direction = sortDir.equalsIgnoreCase("ASC") ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
        Page<AdminDanhGiaResponse> responsePage = service.getPageDanhGia(request, pageable);
        return ResponseEntity.ok(ApiResponse.success(responsePage));
    }

    @GetMapping("/config")
    public ResponseEntity<ApiResponse<AdminDanhGiaConfigResponse>> getConfigAndStats() {
        return ResponseEntity.ok(ApiResponse.success(service.getConfigAndStats()));
    }

    @PutMapping("/config")
    @PreAuthorize(VaiTro.PRE_AUTH_ADMIN_ONLY)
    public ResponseEntity<ApiResponse<AdminDanhGiaConfigResponse>> updateConfig(@RequestBody Map<String, Boolean> payload) {
        boolean autoApprove = payload != null && Boolean.TRUE.equals(payload.get("autoApprove"));
        AdminDanhGiaConfigResponse config = service.setAutoApprove(autoApprove);
        String message = autoApprove ? "Đã bật chế độ tự động phê duyệt đánh giá" : "Đã tắt chế độ tự động phê duyệt đánh giá";
        return ResponseEntity.ok(ApiResponse.success(config, message));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateStatus(
            @PathVariable String id,
            @RequestParam DanhGiaSanPham.TrangThaiDanhGia trangThai) {
        return ResponseEntity.ok(ApiResponse.success(service.updateStatus(id, trangThai)));
    }

    @PutMapping("/{id}/reply")
    public ResponseEntity<ApiResponse<AdminDanhGiaResponse>> replyToReview(
            @PathVariable String id,
            @RequestBody Map<String, String> payload,
            org.springframework.security.core.Authentication authentication) {
        String replyText = payload != null ? payload.getOrDefault("phanHoiShop", "") : "";
        String actor = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(ApiResponse.success(
                service.replyToReview(id, replyText, actor),
                "Đã gửi phản hồi đánh giá thành công."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteDanhGia(@PathVariable String id) {
        service.deleteDanhGia(id);
        return ResponseEntity.ok(ApiResponse.success("Xóa thành công"));
    }
}
