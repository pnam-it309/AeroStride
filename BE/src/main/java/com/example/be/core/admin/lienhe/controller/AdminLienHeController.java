package com.example.be.core.admin.lienhe.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.LienHe;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.LienHeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping(RoutesConstant.ADMIN + "/lien-he")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminLienHeController {

    private static final Set<String> VALID_STATUSES = Set.of("MOI", "DANG_XU_LY", "DA_PHAN_HOI");

    private final LienHeRepository lienHeRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<LienHe>>> list(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String keyword) {
        List<LienHe> list = (trangThai != null && !trangThai.isBlank() && VALID_STATUSES.contains(trangThai))
                ? lienHeRepository.findByTrangThaiXuLyOrderByNgayTaoDesc(trangThai)
                : lienHeRepository.findAllByOrderByNgayTaoDesc();

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            list = list.stream()
                    .filter(item -> (item.getTen() != null && item.getTen().toLowerCase().contains(kw))
                            || (item.getEmail() != null && item.getEmail().toLowerCase().contains(kw))
                            || (item.getSdt() != null && item.getSdt().toLowerCase().contains(kw))
                            || (item.getChuDe() != null && item.getChuDe().toLowerCase().contains(kw))
                            || (item.getNoiDung() != null && item.getNoiDung().toLowerCase().contains(kw)))
                    .toList();
        }
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<LienHe>> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        LienHe entity = lienHeRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu liên hệ."));
        String newStatus = body.get("trangThai");
        if (newStatus != null && !newStatus.isBlank()) {
            if (!VALID_STATUSES.contains(newStatus)) {
                throw new BusinessException("Trạng thái không hợp lệ.");
            }
            entity.setTrangThaiXuLy(newStatus);
        }
        if (body.containsKey("ghiChuAdmin")) {
            entity.setGhiChuAdmin(body.get("ghiChuAdmin"));
        }
        return ResponseEntity.ok(ApiResponse.success(lienHeRepository.save(entity), "Cập nhật trạng thái liên hệ thành công."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id) {
        if (!lienHeRepository.existsById(id)) {
            throw new BusinessException("Không tìm thấy yêu cầu liên hệ.");
        }
        lienHeRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã xóa yêu cầu liên hệ."));
    }
}
