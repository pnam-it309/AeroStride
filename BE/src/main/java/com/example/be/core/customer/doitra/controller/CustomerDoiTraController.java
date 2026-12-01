package com.example.be.core.customer.doitra.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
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
@RequestMapping(RoutesConstant.CUSTOMER + "/doi-tra")
@RequiredArgsConstructor
public class CustomerDoiTraController {

    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final HoaDonRepository hoaDonRepository;
    private final KhachHangRepository khachHangRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;

    @PostMapping
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<Map<String, Object>>> createRequest(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng."));

        String idHoaDon = body.get("idHoaDon") != null ? String.valueOf(body.get("idHoaDon")) : null;
        if (idHoaDon == null || idHoaDon.isBlank()) {
            throw new BusinessException("Thiếu mã hóa đơn.");
        }
        HoaDon hd = hoaDonRepository.findById(idHoaDon)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng."));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(kh.getId())) {
            throw new BusinessException("Bạn không có quyền gửi yêu cầu cho đơn hàng này.");
        }
        if (hd.getTrangThai() != OrderStatus.HOAN_THANH) {
            throw new BusinessException("Chỉ có thể yêu cầu đổi size / trả hàng đối với đơn hàng đã HOÀN THÀNH.");
        }

        String loaiYeuCau = body.get("loaiYeuCau") != null ? String.valueOf(body.get("loaiYeuCau")) : "DOI_SIZE";
        if (!"DOI_SIZE".equals(loaiYeuCau) && !"TRA_HANG".equals(loaiYeuCau)) {
            throw new BusinessException("Loại yêu cầu không hợp lệ (DOI_SIZE hoặc TRA_HANG).");
        }
        String lyDo = body.get("lyDo") != null ? String.valueOf(body.get("lyDo")).trim() : "";
        if (lyDo.length() < 5) {
            throw new BusinessException("Vui lòng nhập lý do đổi/trả (tối thiểu 5 ký tự).");
        }

        int soLuong = 1;
        if (body.get("soLuong") != null) {
            soLuong = Math.max(1, Integer.parseInt(String.valueOf(body.get("soLuong"))));
        }

        ChiTietSanPham ctsp = null;
        if (body.get("idChiTietSanPham") != null && !String.valueOf(body.get("idChiTietSanPham")).isBlank()) {
            ctsp = chiTietSanPhamRepository.findById(String.valueOf(body.get("idChiTietSanPham"))).orElse(null);
        }

        YeuCauDoiTra saved = yeuCauDoiTraRepository.save(YeuCauDoiTra.builder()
                .hoaDon(hd)
                .khachHang(kh)
                .chiTietSanPham(ctsp)
                .loaiYeuCau(loaiYeuCau)
                .soLuong(soLuong)
                .sizeMongMuon(body.get("sizeMongMuon") != null ? String.valueOf(body.get("sizeMongMuon")) : null)
                .lyDo(lyDo)
                .trangThaiXuLy("CHO_DUYET")
                .build());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("trangThaiXuLy", saved.getTrangThaiXuLy());
        res.put("loaiYeuCau", saved.getLoaiYeuCau());
        return ResponseEntity.ok(ApiResponse.success(res, "Đã gửi yêu cầu đổi size / trả hàng thành công. AeroStride sẽ phản hồi sớm!"));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getByOrder(
            @PathVariable String orderId,
            Authentication authentication) {
        List<YeuCauDoiTra> list = yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc(orderId);
        List<Map<String, Object>> result = list.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("loaiYeuCau", r.getLoaiYeuCau());
            m.put("soLuong", r.getSoLuong());
            m.put("sizeMongMuon", r.getSizeMongMuon());
            m.put("lyDo", r.getLyDo());
            m.put("trangThaiXuLy", r.getTrangThaiXuLy());
            m.put("ghiChuAdmin", r.getGhiChuAdmin());
            m.put("ngayTao", r.getNgayTao());
            return m;
        }).toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
