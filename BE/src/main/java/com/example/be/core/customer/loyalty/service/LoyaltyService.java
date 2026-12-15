package com.example.be.core.customer.loyalty.service;

import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.PhieuGiamGia;
import com.example.be.entity.PhieuGiamGiaCaNhan;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.PhieuGiamGiaCaNhanRepository;
import com.example.be.repository.PhieuGiamGiaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoyaltyService {

    private final KhachHangRepository khachHangRepository;
    private final PhieuGiamGiaRepository phieuGiamGiaRepository;
    private final PhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;

    public static String calculateTier(int points) {
        if (points >= 2000) return "VANG";
        if (points >= 500) return "BAC";
        return "DONG";
    }

    public static String tierLabel(String tier) {
        return switch (tier) {
            case "VANG" -> "Thành viên Vàng";
            case "BAC" -> "Thành viên Bạc";
            default -> "Thành viên Đồng";
        };
    }

    @Transactional
    public int awardPointsForCompletedOrder(HoaDon order) {
        if (order == null || order.getKhachHang() == null) return 0;
        BigDecimal paid = order.getTongTienSauGiam() != null ? order.getTongTienSauGiam() : order.getTongTien();
        if (paid == null || paid.compareTo(BigDecimal.ZERO) <= 0) return 0;

        int earned = paid.divideToIntegralValue(BigDecimal.valueOf(10_000L)).intValue();
        if (earned <= 0) return 0;

        KhachHang kh = order.getKhachHang();
        int current = kh.getDiemTichLuy() != null ? kh.getDiemTichLuy() : 0;
        int updated = current + earned;
        kh.setDiemTichLuy(updated);
        kh.setHangThanhVien(calculateTier(updated));
        khachHangRepository.save(kh);
        return earned;
    }

    public Map<String, Object> getLoyaltySummaryByUsername(String username) {
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng."));
        return getLoyaltySummary(kh);
    }

    @Transactional
    public Map<String, Object> redeemVoucherByUsername(String username, String packageCode) {
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng."));
        return redeemVoucher(kh, packageCode);
    }

    public Map<String, Object> getLoyaltySummary(KhachHang kh) {
        int points = kh.getDiemTichLuy() != null ? kh.getDiemTichLuy() : 0;
        String tier = kh.getHangThanhVien() != null ? kh.getHangThanhVien() : calculateTier(points);
        int nextTarget = "DONG".equals(tier) ? 500 : ("BAC".equals(tier) ? 2000 : 2000);
        String nextTier = "DONG".equals(tier) ? "Thành viên Bạc" : ("BAC".equals(tier) ? "Thành viên Vàng" : "Hạng cao nhất");

        List<Map<String, Object>> packages = List.of(
                Map.of("code", "VOUCHER_50K", "name", "Voucher giảm 50.000đ", "pointsCost", 100, "discountValue", 50000, "minOrder", 300000),
                Map.of("code", "VOUCHER_120K", "name", "Voucher giảm 120.000đ", "pointsCost", 200, "discountValue", 120000, "minOrder", 700000),
                Map.of("code", "VOUCHER_350K", "name", "Voucher giảm 350.000đ", "pointsCost", 500, "discountValue", 350000, "minOrder", 1500000)
        );

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("diemTichLuy", points);
        res.put("hangThanhVien", tier);
        res.put("tenHang", tierLabel(tier));
        res.put("nextTier", nextTier);
        res.put("nextTargetPoints", nextTarget);
        res.put("pointsToNextTier", Math.max(0, nextTarget - points));
        res.put("packages", packages);
        return res;
    }

    @Transactional
    public Map<String, Object> redeemVoucher(KhachHang kh, String packageCode) {
        int cost;
        BigDecimal discount;
        BigDecimal minOrder;
        String label;

        switch (packageCode != null ? packageCode.toUpperCase() : "") {
            case "VOUCHER_50K" -> {
                cost = 100;
                discount = BigDecimal.valueOf(50000);
                minOrder = BigDecimal.valueOf(300000);
                label = "Voucher Đổi Điểm 50K";
            }
            case "VOUCHER_120K" -> {
                cost = 200;
                discount = BigDecimal.valueOf(120000);
                minOrder = BigDecimal.valueOf(700000);
                label = "Voucher Đổi Điểm 120K";
            }
            case "VOUCHER_350K" -> {
                cost = 500;
                discount = BigDecimal.valueOf(350000);
                minOrder = BigDecimal.valueOf(1500000);
                label = "Voucher Đổi Điểm 350K";
            }
            default -> throw new BusinessException("Gói đổi điểm không hợp lệ.");
        }

        int currentPoints = kh.getDiemTichLuy() != null ? kh.getDiemTichLuy() : 0;
        if (currentPoints < cost) {
            throw new BusinessException("Bạn cần tối thiểu " + cost + " điểm để đổi gói này (hiện có " + currentPoints + " điểm).");
        }

        int updatedRows = khachHangRepository.deductLoyaltyPointsIfEnough(kh.getId(), cost);
        if (updatedRows == 0) {
            throw new BusinessException("Số dư điểm tích lũy không đủ để đổi gói này.");
        }

        int remainingPoints = currentPoints - cost;
        kh.setDiemTichLuy(remainingPoints);
        // Giữ nguyên hạng thành viên hiện tại khi đổi điểm (không tụt hạng khi dùng điểm đổi voucher)
        if (kh.getHangThanhVien() == null || kh.getHangThanhVien().isBlank()) {
            kh.setHangThanhVien(calculateTier(currentPoints));
            khachHangRepository.save(kh);
        }

        long now = System.currentTimeMillis();
        long expires = now + 30L * 24 * 60 * 60 * 1000L;
        String code = "LOYALTY-" + java.util.UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 10)
                .toUpperCase(java.util.Locale.ROOT);

        PhieuGiamGia pgg = PhieuGiamGia.builder()
                .loaiPhieu("TIEN_MAT")
                .hinhThuc("CA_NHAN")
                .soTienGiam(discount)
                .giamToiDa(discount)
                .donHangToiThieu(minOrder)
                .soLuong(1)
                .ngayBatDau(now)
                .ngayKetThuc(expires)
                .ghiChu("Voucher đổi từ " + cost + " điểm tích lũy AeroStride")
                .build();
        pgg.setMa(code);
        pgg.setTen(label);
        pgg.setTrangThai(com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG);
        PhieuGiamGia savedPgg = phieuGiamGiaRepository.save(pgg);

        PhieuGiamGiaCaNhan personal = PhieuGiamGiaCaNhan.builder()
                .khachHang(kh)
                .phieuGiamGia(savedPgg)
                .maPhieuGiamGiaCaNhan(code)
                .ngayNhan(now)
                .daSuDung(false)
                .xoaMem(false)
                .build();
        phieuGiamGiaCaNhanRepository.save(personal);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("voucherCode", code);
        out.put("voucherName", label);
        out.put("remainingPoints", kh.getDiemTichLuy());
        out.put("hangThanhVien", kh.getHangThanhVien());
        return out;
    }
}
