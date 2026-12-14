package com.example.be.core.customer.doitra.service.impl;

import com.example.be.core.customer.doitra.service.CustomerDoiTraService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerDoiTraServiceImpl implements CustomerDoiTraService {

    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final HoaDonRepository hoaDonRepository;
    private final KhachHangRepository khachHangRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;

    @Override
    @Transactional
    public Map<String, Object> createRequest(Map<String, Object> body, String username) {
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));

        String idHoaDon = body != null && body.get("idHoaDon") != null ? String.valueOf(body.get("idHoaDon")) : null;
        if (idHoaDon == null || idHoaDon.isBlank()) {
            throw new BusinessException("Thiếu mã hóa đơn.");
        }
        HoaDon hd = hoaDonRepository.findById(idHoaDon)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng.", HttpStatus.NOT_FOUND));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(kh.getId())) {
            throw new BusinessException("Bạn không có quyền gửi yêu cầu cho đơn hàng này.", HttpStatus.FORBIDDEN);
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
        return res;
    }

    @Override
    public List<Map<String, Object>> getByOrder(String orderId, String username) {
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng.", HttpStatus.NOT_FOUND));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(kh.getId())) {
            throw new BusinessException("Bạn không có quyền xem yêu cầu đổi/trả của đơn hàng này.", HttpStatus.FORBIDDEN);
        }

        List<YeuCauDoiTra> list = yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc(orderId);
        return list.stream().map(r -> {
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
    }
}
