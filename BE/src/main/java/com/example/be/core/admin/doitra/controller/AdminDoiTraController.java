package com.example.be.core.admin.doitra.controller;

import com.example.be.core.admin.doitra.model.request.AdminDoiTraActionRequest;
import com.example.be.core.admin.doitra.service.AdminDoiTraService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN_DOI_TRA)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminDoiTraController {

    private final AdminDoiTraService adminDoiTraService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> list(@RequestParam(required = false) String trangThai) {
        return ResponseEntity.ok(ApiResponse.success(adminDoiTraService.list(trangThai)));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<Void>> approve(
            @PathVariable String id,
            @Valid @RequestBody(required = false) AdminDoiTraActionRequest request,
            Authentication authentication) {
        adminDoiTraService.approve(id, request, authentication != null ? authentication.getName() : null);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã duyệt yêu cầu đổi/trả và tự động cập nhật tồn kho."));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<Void>> reject(
            @PathVariable String id,
            @Valid @RequestBody(required = false) AdminDoiTraActionRequest request,
            Authentication authentication) {
        adminDoiTraService.reject(id, request, authentication != null ? authentication.getName() : null);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã từ chối yêu cầu đổi/trả."));
    }
}
