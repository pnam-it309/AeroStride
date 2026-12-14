package com.example.be.core.admin.kho.controller;

import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN_KHO)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminKhoController {

    private final InventoryLogService inventoryLogService;

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getLowStock(
            @RequestParam(defaultValue = "5") int threshold) {
        return ResponseEntity.ok(ApiResponse.success(inventoryLogService.getLowStockVariants(threshold)));
    }

    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getLogs(
            @RequestParam(required = false) String loaiBienDong) {
        return ResponseEntity.ok(ApiResponse.success(inventoryLogService.getRecentLogs(loaiBienDong)));
    }

    @PostMapping("/adjust")
    public ResponseEntity<ApiResponse<Map<String, Object>>> adjustStock(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        String actor = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(ApiResponse.success(
                inventoryLogService.adjustStock(body, actor),
                "Đã cập nhật tồn kho và ghi nhận lịch sử nhập/xuất."));
    }
}
