package com.example.be.core.admin.kho.service;

import com.example.be.core.customer.backinstock.service.BackInStockService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.LichSuTonKho;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.LichSuTonKhoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InventoryLogService {

    private final LichSuTonKhoRepository lichSuTonKhoRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final BackInStockService backInStockService;

    @Transactional
    public Map<String, Object> adjustStock(Map<String, Object> body, String actor) {
        String idChiTietSanPham = body != null && body.get("idChiTietSanPham") != null
                ? String.valueOf(body.get("idChiTietSanPham")) : null;
        if (idChiTietSanPham == null || idChiTietSanPham.isBlank()) {
            throw new BusinessException("Thiếu mã biến thể sản phẩm.");
        }
        int delta = body.get("soLuongThayDoi") != null ? Integer.parseInt(String.valueOf(body.get("soLuongThayDoi"))) : 0;
        if (delta == 0) {
            throw new BusinessException("Số lượng thay đổi phải khác 0.");
        }
        String loai = body.get("loaiBienDong") != null
                ? String.valueOf(body.get("loaiBienDong"))
                : (delta > 0 ? "NHAP_KHO" : "DIEU_CHINH");
        String ghiChu = body.get("ghiChu") != null ? String.valueOf(body.get("ghiChu")) : "Điều chỉnh tồn kho thủ công";

        ChiTietSanPham ctsp = chiTietSanPhamRepository.findById(idChiTietSanPham)
                .orElseThrow(() -> new BusinessException("Không tìm thấy biến thể sản phẩm.", HttpStatus.NOT_FOUND));
        int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
        int after = Math.max(0, before + delta);
        ctsp.setSoLuong(after);
        chiTietSanPhamRepository.save(ctsp);

        String effectiveActor = (actor != null && !actor.isBlank()) ? actor : VaiTro.ADMIN;
        recordChange(ctsp, loai, delta, before, after, ctsp.getMaChiTietSanPham(), ghiChu, effectiveActor);
        int notified = after > 0 ? backInStockService.notifySubscribersIfBackInStock(ctsp) : 0;

        return Map.of(
                "id", ctsp.getId(),
                "tonTruoc", before,
                "tonSau", after,
                "notifiedSubscribers", notified
        );
    }

    @Transactional
    public LichSuTonKho recordChange(
            ChiTietSanPham ctsp,
            String loaiBienDong,
            int delta,
            int tonTruoc,
            int tonSau,
            String maThamChieu,
            String ghiChu,
            String nguoiThucHien) {
        LichSuTonKho logEntry = LichSuTonKho.builder()
                .chiTietSanPham(ctsp)
                .loaiBienDong(loaiBienDong)
                .soLuongThayDoi(delta)
                .tonTruoc(tonTruoc)
                .tonSau(tonSau)
                .maThamChieu(maThamChieu)
                .ghiChu(ghiChu)
                .nguoiThucHien(nguoiThucHien != null ? nguoiThucHien : "SYSTEM")
                .build();
        return lichSuTonKhoRepository.save(logEntry);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getLowStockVariants(int threshold) {
        return chiTietSanPhamRepository.findAll().stream()
                .filter(v -> !Boolean.TRUE.equals(v.getXoaMem()))
                .filter(v -> (v.getSoLuong() == null ? 0 : v.getSoLuong()) <= threshold)
                .sorted((a, b) -> Integer.compare(
                        a.getSoLuong() == null ? 0 : a.getSoLuong(),
                        b.getSoLuong() == null ? 0 : b.getSoLuong()))
                .map(v -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", v.getId());
                    m.put("maChiTietSanPham", v.getMaChiTietSanPham());
                    m.put("tenSanPham", v.getSanPham() != null ? v.getSanPham().getTen() : "—");
                    m.put("idSanPham", v.getSanPham() != null ? v.getSanPham().getId() : null);
                    m.put("mauSac", v.getMauSac() != null ? v.getMauSac().getTen() : "—");
                    m.put("kichThuoc", v.getKichThuoc() != null ? v.getKichThuoc().getTen() : "—");
                    m.put("soLuong", v.getSoLuong() == null ? 0 : v.getSoLuong());
                    m.put("giaBan", v.getGiaBan());
                    return m;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRecentLogs(String loaiBienDong) {
        List<LichSuTonKho> logs = (loaiBienDong != null && !loaiBienDong.isBlank())
                ? lichSuTonKhoRepository.findByLoaiBienDongOrderByNgayTaoDesc(loaiBienDong)
                : lichSuTonKhoRepository.findTop200ByOrderByNgayTaoDesc();

        return logs.stream().map(entry -> {
            Map<String, Object> m = new LinkedHashMap<>();
            ChiTietSanPham v = entry.getChiTietSanPham();
            m.put("id", entry.getId());
            m.put("loaiBienDong", entry.getLoaiBienDong());
            m.put("soLuongThayDoi", entry.getSoLuongThayDoi());
            m.put("tonTruoc", entry.getTonTruoc());
            m.put("tonSau", entry.getTonSau());
            m.put("maThamChieu", entry.getMaThamChieu());
            m.put("ghiChu", entry.getGhiChu());
            m.put("nguoiThucHien", entry.getNguoiThucHien());
            m.put("ngayTao", entry.getNgayTao());
            m.put("idChiTietSanPham", v != null ? v.getId() : null);
            m.put("maChiTietSanPham", v != null ? v.getMaChiTietSanPham() : "—");
            m.put("tenSanPham", v != null && v.getSanPham() != null ? v.getSanPham().getTen() : "—");
            m.put("mauSac", v != null && v.getMauSac() != null ? v.getMauSac().getTen() : "—");
            m.put("kichThuoc", v != null && v.getKichThuoc() != null ? v.getKichThuoc().getTen() : "—");
            return m;
        }).toList();
    }
}
