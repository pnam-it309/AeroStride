package com.example.be.core.admin.kho.controller;

import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN + "/kho")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminKhoController {

    private final InventoryLogService inventoryLogService;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final com.example.be.core.customer.backinstock.service.BackInStockService backInStockService;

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
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> adjustStock(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        String idChiTietSanPham = body.get("idChiTietSanPham") != null ? String.valueOf(body.get("idChiTietSanPham")) : null;
        if (idChiTietSanPham == null || idChiTietSanPham.isBlank()) {
            throw new BusinessException("Thiếu mã biến thể sản phẩm.");
        }
        int delta = body.get("soLuongThayDoi") != null ? Integer.parseInt(String.valueOf(body.get("soLuongThayDoi"))) : 0;
        if (delta == 0) {
            throw new BusinessException("Số lượng thay đổi phải khác 0.");
        }
        String loai = body.get("loaiBienDong") != null ? String.valueOf(body.get("loaiBienDong")) : (delta > 0 ? "NHAP_KHO" : "DIEU_CHINH");
        String ghiChu = body.get("ghiChu") != null ? String.valueOf(body.get("ghiChu")) : "Điều chỉnh tồn kho thủ công";

        ChiTietSanPham ctsp = chiTietSanPhamRepository.findById(idChiTietSanPham)
                .orElseThrow(() -> new BusinessException("Không tìm thấy biến thể sản phẩm."));
        int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
        int after = Math.max(0, before + delta);
        ctsp.setSoLuong(after);
        chiTietSanPhamRepository.save(ctsp);

        String actor = authentication != null ? authentication.getName() : "ADMIN";
        inventoryLogService.recordChange(ctsp, loai, delta, before, after, ctsp.getMaChiTietSanPham(), ghiChu, actor);
        int notified = after > 0 ? backInStockService.notifySubscribersIfBackInStock(ctsp) : 0;

        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "id", ctsp.getId(),
                "tonTruoc", before,
                "tonSau", after,
                "notifiedSubscribers", notified
        ), "Đã cập nhật tồn kho và ghi nhận lịch sử nhập/xuất."));
    }
}
