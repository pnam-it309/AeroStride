package com.example.be.core.admin.lienhe.controller;

import com.example.be.core.admin.lienhe.service.AdminLienHeService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.LienHe;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN_LIEN_HE)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminLienHeController {

    private final AdminLienHeService adminLienHeService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<LienHe>>> list(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(ApiResponse.success(adminLienHeService.list(trangThai, keyword)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<LienHe>> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(
                adminLienHeService.updateStatus(id, body),
                "Cập nhật trạng thái liên hệ thành công."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        adminLienHeService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa yêu cầu liên hệ."));
    }
}
