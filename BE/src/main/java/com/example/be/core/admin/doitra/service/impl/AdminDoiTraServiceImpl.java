package com.example.be.core.admin.doitra.service.impl;

import com.example.be.core.admin.doitra.service.AdminDoiTraService;
import com.example.be.core.admin.kho.service.InventoryLogService;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.HoaDonChiTiet;
import com.example.be.entity.KhachHang;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AdminDoiTraServiceImpl implements AdminDoiTraService {

    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final InventoryLogService inventoryLogService;
    private final HoaDonRepository hoaDonRepository;
    private final KhachHangRepository khachHangRepository;

    @Autowired
    public AdminDoiTraServiceImpl(
            YeuCauDoiTraRepository yeuCauDoiTraRepository,
            ChiTietSanPhamRepository chiTietSanPhamRepository,
            InventoryLogService inventoryLogService,
            @Autowired(required = false) HoaDonRepository hoaDonRepository,
            @Autowired(required = false) KhachHangRepository khachHangRepository
    ) {
        this.yeuCauDoiTraRepository = yeuCauDoiTraRepository;
        this.chiTietSanPhamRepository = chiTietSanPhamRepository;
        this.inventoryLogService = inventoryLogService;
        this.hoaDonRepository = hoaDonRepository;
        this.khachHangRepository = khachHangRepository;
    }

    public AdminDoiTraServiceImpl(
            YeuCauDoiTraRepository yeuCauDoiTraRepository,
            ChiTietSanPhamRepository chiTietSanPhamRepository,
            InventoryLogService inventoryLogService
    ) {
        this(yeuCauDoiTraRepository, chiTietSanPhamRepository, inventoryLogService, null, null);
    }

    @Override
    public List<Map<String, Object>> list(String trangThai) {
        List<YeuCauDoiTra> items = (trangThai != null && !trangThai.isBlank())
                ? yeuCauDoiTraRepository.findByTrangThaiXuLyOrderByNgayTaoDesc(trangThai)
                : yeuCauDoiTraRepository.findAllByOrderByNgayTaoDesc();

        return items.stream().map(r -> {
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
    }

    @Override
    @Transactional
    public void approve(String id, Map<String, String> body, String actor) {
        YeuCauDoiTra req = yeuCauDoiTraRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu đổi/trả.", HttpStatus.NOT_FOUND));
        if (!"CHO_DUYET".equals(req.getTrangThaiXuLy())) {
            throw new BusinessException("Yêu cầu này đã được xử lý trước đó.");
        }

        String effectiveActor = (actor != null && !actor.isBlank()) ? actor : VaiTro.ADMIN;
        String maHoaDon = req.getHoaDon() != null ? req.getHoaDon().getMaHoaDon() : req.getId();
        int qty = req.getSoLuong() != null && req.getSoLuong() > 0 ? req.getSoLuong() : 1;

        if ("DOI_SIZE".equals(req.getLoaiYeuCau())) {
            deductReplacementSizeStockIfApplicable(req, qty, maHoaDon, effectiveActor);
        }

        if (req.getChiTietSanPham() != null) {
            ChiTietSanPham ctsp = req.getChiTietSanPham();
            int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
            int after = before + qty;
            ctsp.setSoLuong(after);
            chiTietSanPhamRepository.save(ctsp);
            inventoryLogService.recordChange(ctsp, "DOI_TRA", qty, before, after, maHoaDon,
                    "Duyệt yêu cầu " + req.getLoaiYeuCau() + " - " + req.getLyDo(), effectiveActor);
        } else if (req.getHoaDon() != null && req.getHoaDon().getListsHoaDonChiTiet() != null) {
            for (HoaDonChiTiet hdct : req.getHoaDon().getListsHoaDonChiTiet()) {
                ChiTietSanPham ctsp = hdct.getChiTietSanPham();
                if (ctsp != null && hdct.getSoLuong() != null && hdct.getSoLuong() > 0) {
                    int before = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
                    int after = before + hdct.getSoLuong();
                    ctsp.setSoLuong(after);
                    chiTietSanPhamRepository.save(ctsp);
                    inventoryLogService.recordChange(ctsp, "DOI_TRA", hdct.getSoLuong(), before, after, maHoaDon,
                            "Duyệt hoàn trả toàn bộ đơn " + maHoaDon, effectiveActor);
                }
            }
        }

        if ("TRA_HANG".equals(req.getLoaiYeuCau())) {
            handleReturnRefundAndLoyaltyRevocation(req, qty);
        }

        req.setTrangThaiXuLy("DA_DUYET");
        req.setNguoiDuyet(effectiveActor);
        if (body != null && body.containsKey("ghiChuAdmin")) {
            req.setGhiChuAdmin(body.get("ghiChuAdmin"));
        }
        yeuCauDoiTraRepository.save(req);
    }

    private void deductReplacementSizeStockIfApplicable(
            YeuCauDoiTra req,
            int qty,
            String maHoaDon,
            String effectiveActor
    ) {
        ChiTietSanPham original = req.getChiTietSanPham();
        String desiredSize = req.getSizeMongMuon() != null ? req.getSizeMongMuon().trim() : null;
        if (original == null) {
            throw new BusinessException("Yêu cầu đổi size bắt buộc phải gắn với biến thể sản phẩm cụ thể.");
        }
        if (desiredSize == null || desiredSize.isEmpty()) {
            throw new BusinessException("Yêu cầu đổi size thiếu kích thước mong muốn.");
        }
        if (original.getSanPham() == null || original.getSanPham().getId() == null) {
            throw new BusinessException("Không xác định được sản phẩm gốc để đổi size.");
        }
        String productId = original.getSanPham().getId();
        List<ChiTietSanPham> variants = chiTietSanPhamRepository.findAllBySanPhamId(productId);
        if (variants == null || variants.isEmpty()) {
            throw new BusinessException("Không tìm thấy biến thể cùng màu với size mong muốn (" + desiredSize + ") để đổi.");
        }

        String originalColorId = original.getMauSac() != null ? original.getMauSac().getId() : null;
        ChiTietSanPham replacement = variants.stream()
                .filter(v -> !Boolean.TRUE.equals(v.getXoaMem()))
                .filter(v -> v.getTrangThai() == null || v.getTrangThai() == TrangThai.DANG_HOAT_DONG)
                .filter(v -> v.getKichThuoc() != null && desiredSize.equalsIgnoreCase(
                        v.getKichThuoc().getTen() != null ? v.getKichThuoc().getTen().trim() : ""))
                .filter(v -> originalColorId == null || (v.getMauSac() != null && originalColorId.equals(v.getMauSac().getId())))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "Không tìm thấy biến thể cùng màu với size mong muốn (" + desiredSize + ") để đổi."));

        int available = replacement.getSoLuong() != null ? replacement.getSoLuong() : 0;
        if (available < qty) {
            throw new BusinessException("Size " + desiredSize + " hiện chỉ còn " + available + " sản phẩm, không đủ để đổi " + qty + ".");
        }
        int after = available - qty;
        replacement.setSoLuong(after);
        chiTietSanPhamRepository.save(replacement);
        inventoryLogService.recordChange(replacement, "DOI_SIZE_OUT", -qty, available, after, maHoaDon,
                "Xuất kho đổi sang size " + desiredSize, effectiveActor);
    }

    private void handleReturnRefundAndLoyaltyRevocation(YeuCauDoiTra req, int qty) {
        HoaDon hd = req.getHoaDon();
        if (hd == null) {
            return;
        }
        BigDecimal refundAmount = calculateReturnRefundAmount(hd, req.getChiTietSanPham(), qty);

        if (refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal existingRefund = hd.getPhiHoanHang() != null ? hd.getPhiHoanHang() : BigDecimal.ZERO;
            BigDecimal orderPaid = hd.getTongTienSauGiam() != null ? hd.getTongTienSauGiam() : hd.getTongTien();
            BigDecimal newRefund = existingRefund.add(refundAmount);
            if (orderPaid != null && newRefund.compareTo(orderPaid) > 0) {
                newRefund = orderPaid;
            }
            hd.setPhiHoanHang(newRefund);
            hd.setDaHoanPhi(false);
        }

        boolean isWholeOrderReturn = req.getChiTietSanPham() == null;
        if (isWholeOrderReturn && hd.getTrangThai() == OrderStatus.HOAN_THANH) {
            hd.setTrangThai(OrderStatus.HOAN_DON);
        }
        hd.setNgayCapNhat(System.currentTimeMillis());
        if (hoaDonRepository != null) {
            hoaDonRepository.save(hd);
        }

        // Thu hồi điểm Loyalty tương ứng phần tiền hoàn trả
        KhachHang kh = req.getKhachHang() != null ? req.getKhachHang() : hd.getKhachHang();
        if (kh != null && khachHangRepository != null && refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            int pointsToRevoke = refundAmount.divideToIntegralValue(BigDecimal.valueOf(10_000L)).intValue();
            if (pointsToRevoke > 0) {
                int current = kh.getDiemTichLuy() != null ? kh.getDiemTichLuy() : 0;
                int updated = Math.max(0, current - pointsToRevoke);
                kh.setDiemTichLuy(updated);
                kh.setHangThanhVien(LoyaltyService.calculateTier(updated));
                khachHangRepository.save(kh);
            }
        }
    }

    private BigDecimal calculateReturnRefundAmount(HoaDon hd, ChiTietSanPham ctsp, int qty) {
        if (ctsp != null && hd.getListsHoaDonChiTiet() != null) {
            for (HoaDonChiTiet detail : hd.getListsHoaDonChiTiet()) {
                if (detail.getChiTietSanPham() != null && ctsp.getId().equals(detail.getChiTietSanPham().getId())) {
                    BigDecimal unitPrice = detail.getDonGia() != null ? detail.getDonGia() : BigDecimal.ZERO;
                    BigDecimal itemRefund = unitPrice.multiply(BigDecimal.valueOf(qty));
                    BigDecimal maxPayable = hd.getTongTienSauGiam() != null ? hd.getTongTienSauGiam() : itemRefund;
                    return itemRefund.min(maxPayable);
                }
            }
        }
        return hd.getTongTienSauGiam() != null
                ? hd.getTongTienSauGiam()
                : (hd.getTongTien() != null ? hd.getTongTien() : BigDecimal.ZERO);
    }

    @Override
    @Transactional
    public void reject(String id, Map<String, String> body, String actor) {
        YeuCauDoiTra req = yeuCauDoiTraRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy yêu cầu đổi/trả.", HttpStatus.NOT_FOUND));
        if (!"CHO_DUYET".equals(req.getTrangThaiXuLy())) {
            throw new BusinessException("Yêu cầu này đã được xử lý trước đó.");
        }
        String effectiveActor = (actor != null && !actor.isBlank()) ? actor : VaiTro.ADMIN;
        req.setTrangThaiXuLy("TU_CHOI");
        req.setNguoiDuyet(effectiveActor);
        if (body != null && body.containsKey("ghiChuAdmin")) {
            req.setGhiChuAdmin(body.get("ghiChuAdmin"));
        }
        yeuCauDoiTraRepository.save(req);
    }
}
