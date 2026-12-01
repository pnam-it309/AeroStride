package com.example.be.core.admin.doitra.controller;

import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDonChiTiet;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.ADMIN + "/doi-tra")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_ADMIN_STAFF)
public class AdminDoiTraController {

    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final InventoryLogService inventoryLogService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> list(@RequestParam(required = false) String trangThai) {
        List<YeuCauDoiTra> items = (trangThai != null && !trangThai.isBlank())
                ? yeuCauDoiTraRepository.findByTrangThaiXuLyOrderByNgayTaoDesc(trangThai)
                : yeuCauDoiTraRepository.findAllByOrderByNgayTaoDesc();

        List<Map<String, Object>> result = items.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("idHoaDon", r.getHoaDon() != null ? r.getHoaDon().getId() : null);
            m.put("maHoaDon", r.getHoaDon() != null ? r.getHoaDon().getMaHoaDon() : "—");
            m.put("tenKhachHang", r.getKhachHang() != null ? r.getKhachHang().getTen() : "—");
            m.put("sdtKhachHang", r.getKhachHang() != null ? r.getKhachHang().getSdt() : "—");
            m.put("tenSanPham", r.getChiTietSanPham() != null && r.getChiTietSanPham().getSanPham() != null
                    ? r.getChiTietSanPham().getSanPham().getTen() : "Toàn bộ đơn hàng");
            m.put("kichThuocCu", r.getChiTietSanPham() != null && r.getChiTietSanPham().getKichThuoc() != null
                    ? r.getChiTietSanPham().getKichThuoc().getTen() : null);
            m.put("loaiYeuCau", r.getLoaiYeuCau());
            m.put("soLuong", r.getSoLuong());
            m.put("sizeMongMuon", r.getSizeMongMuon());
            m.put("lyDo", r.getLyDo());
            m.put("trangThaiXuLy", r.getTrangThaiXuLy());
            m.put("ghiChuAdmin", r.getGhiChuAdmin());
            m.put("nguoiDuyet", r.getNguoiDuyet());
            m.put("ngayTao", r.getNgayTao());
            return m;
        }).toList();

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PatchMapping("/{id}/approve")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> approve(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication) {
        YeuCauDoiTra req = yeuCauDoiTraRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu đổi/trả."));
        if (!"CHO_DUYET".equals(req.getTrangThaiXuLy())) {
            throw new BusinessException("Yêu cầu này đã được xử lý trước đó.");
        }

        String actor = authentication != null ? authentication.getName() : "ADMIN";
        String maHoaDon = req.getHoaDon() != null ? req.getHoaDon().getMaHoaDon() : req.getId();

        // Tự động cộng lại tồn kho cho biến thể cụ thể hoặc toàn bộ biến thể trong hóa đơn
        if (req.getChiTietSanPham() != null) {
            ChiTietSanPham ctsp = req.getChiTietSanPham();
            int qty = req.getSoLuong() != null && req.getSoLuong() > 0 ? req.getSoLuong() : 1;
            int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
            int after = before + qty;
            ctsp.setSoLuong(after);
            chiTietSanPhamRepository.save(ctsp);
            inventoryLogService.recordChange(ctsp, "DOI_TRA", qty, before, after, maHoaDon,
                    "Duyệt yêu cầu " + req.getLoaiYeuCau() + " - " + req.getLyDo(), actor);
        } else if (req.getHoaDon() != null && req.getHoaDon().getListsHoaDonChiTiet() != null) {
            for (HoaDonChiTiet hdct : req.getHoaDon().getListsHoaDonChiTiet()) {
                ChiTietSanPham ctsp = hdct.getChiTietSanPham();
                if (ctsp != null && hdct.getSoLuong() != null && hdct.getSoLuong() > 0) {
                    int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
                    int after = before + hdct.getSoLuong();
                    ctsp.setSoLuong(after);
                    chiTietSanPhamRepository.save(ctsp);
                    inventoryLogService.recordChange(ctsp, "DOI_TRA", hdct.getSoLuong(), before, after, maHoaDon,
                            "Duyệt hoàn trả toàn bộ đơn " + maHoaDon, actor);
                }
            }
        }

        req.setTrangThaiXuLy("DA_DUYET");
        req.setNguoiDuyet(actor);
        if (body != null && body.containsKey("ghiChuAdmin")) {
            req.setGhiChuAdmin(body.get("ghiChuAdmin"));
        }
        yeuCauDoiTraRepository.save(req);

        return ResponseEntity.ok(ApiResponse.success(null, "Đã duyệt yêu cầu đổi/trả và tự động cộng lại tồn kho."));
    }

    @PatchMapping("/{id}/reject")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> reject(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication) {
        YeuCauDoiTra req = yeuCauDoiTraRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu đổi/trả."));
        if (!"CHO_DUYET".equals(req.getTrangThaiXuLy())) {
            throw new BusinessException("Yêu cầu này đã được xử lý trước đó.");
        }
        req.setTrangThaiXuLy("TU_CHOI");
        req.setNguoiDuyet(authentication != null ? authentication.getName() : "ADMIN");
        if (body != null && body.containsKey("ghiChuAdmin")) {
            req.setGhiChuAdmin(body.get("ghiChuAdmin"));
        }
        yeuCauDoiTraRepository.save(req);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã từ chối yêu cầu đổi/trả."));
    }
}
