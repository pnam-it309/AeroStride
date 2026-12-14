package com.example.be.infrastructure.jobs;

import com.example.be.entity.*;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Scheduled Job tự động hủy các đơn hàng thanh toán VNPay quá hạn 30 phút chưa thanh toán,
 * đồng thời hoàn lại tồn kho sản phẩm và phiếu giảm giá (nếu có).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class VnPayExpirationJob {

    private static final long EXPIRATION_MS = 30 * 60 * 1000L; // 30 phút

    private final HoaDonRepository hoaDonRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final PhieuGiamGiaRepository phieuGiamGiaRepository;
    private final PhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;
    private final LichSuTrangThaiHoaDonRepository lichSuTrangThaiHoaDonRepository;
    private final com.example.be.core.admin.kho.service.InventoryLogService inventoryLogService;
    private final com.example.be.core.customer.order.service.InventoryReservationService inventoryReservationService;

    @Scheduled(fixedDelay = 300_000L, initialDelay = 60_000L)
    @Transactional
    public int cancelExpiredUnpaidVnPayOrders() {
        long cutoff = System.currentTimeMillis() - EXPIRATION_MS;
        List<HoaDon> pendingOrders = hoaDonRepository.findByTrangThai(OrderStatus.CHO_XAC_NHAN);
        int cancelledCount = 0;

        for (HoaDon order : pendingOrders) {
            try {
                if (order.getNgayTao() == null || order.getNgayTao() > cutoff) {
                    continue;
                }
                if (!isUnpaidVnPayOrder(order)) {
                    continue;
                }

                // 1. Giải phóng giữ chỗ tồn kho (tránh cộng kho trùng cho đơn không giữ chỗ)
                int releasedReservations = inventoryReservationService != null
                        ? inventoryReservationService.releaseForOrder(order.getId(), "Tự động hủy đơn VNPay quá hạn 30 phút")
                        : 0;
                if (releasedReservations > 0 && order.getListsHoaDonChiTiet() != null) {
                    for (HoaDonChiTiet detail : order.getListsHoaDonChiTiet()) {
                        ChiTietSanPham ctsp = detail.getChiTietSanPham();
                        if (ctsp != null && detail.getSoLuong() != null && detail.getSoLuong() > 0) {
                            // ctsp.getSoLuong() holds pre-restore stock in the JPA persistence context
                            int beforeStock = ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0;
                            int afterStock = beforeStock + detail.getSoLuong();
                            inventoryLogService.recordChange(ctsp, "HUY_DON", detail.getSoLuong(),
                                    beforeStock, afterStock,
                                    order.getMaHoaDon(), "Hoàn tồn kho giữ chỗ do tự động hủy đơn VNPay quá hạn 30 phút", "SYSTEM_JOB");
                        }
                    }
                }

                // 2. Hoàn lại phiếu giảm giá (nếu có)
                PhieuGiamGia pgg = order.getPhieuGiamGia();
                if (pgg != null && pgg.getSoLuong() != null && pgg.getSoLuong() >= 0) {
                    pgg.setSoLuong(pgg.getSoLuong() + 1);
                    phieuGiamGiaRepository.save(pgg);
                }
                PhieuGiamGiaCaNhan pggCn = order.getPhieuGiamGiaCaNhan();
                if (pggCn != null && Boolean.TRUE.equals(pggCn.getDaSuDung())) {
                    pggCn.setDaSuDung(false);
                    pggCn.setNgaySuDung(null);
                    phieuGiamGiaCaNhanRepository.save(pggCn);
                }

                // 3. Chuyển trạng thái đơn sang ĐÃ HỦY + ghi lịch sử
                int oldStatus = order.getTrangThai().ordinal();
                order.setTrangThai(OrderStatus.DA_HUY);
                hoaDonRepository.save(order);

                LichSuTrangThaiHoaDon history = LichSuTrangThaiHoaDon.builder()
                        .hoaDon(order)
                        .trangThaiCu(oldStatus)
                        .trangThaiMoi(OrderStatus.DA_HUY.ordinal())
                        .ghiChu("Hệ thống tự động hủy đơn VNPay quá hạn thanh toán 30 phút (đã hoàn tồn kho & voucher).")
                        .nguoiThucHien("SYSTEM_JOB")
                        .build();
                lichSuTrangThaiHoaDonRepository.save(history);

                cancelledCount++;
                log.info("[VnPayExpirationJob] Đã tự động hủy đơn quá hạn: {} (id={})", order.getMaHoaDon(), order.getId());
            } catch (Exception e) {
                log.error("[VnPayExpirationJob] Lỗi xử lý đơn {}: {}", order.getMaHoaDon(), e.getMessage());
            }
        }

        if (inventoryReservationService != null) {
            inventoryReservationService.releaseExpiredReservations();
        }
        if (cancelledCount > 0) {
            log.info("[VnPayExpirationJob] Hoàn tất quét: đã hủy {} đơn VNPay quá hạn 30 phút.", cancelledCount);
        }
        return cancelledCount;
    }

    private boolean isUnpaidVnPayOrder(HoaDon order) {
        // Nếu đã có tiền người mua > 0 thì xem như đã thanh toán
        if (order.getTienNguoiMua() != null && order.getTienNguoiMua().compareTo(BigDecimal.ZERO) > 0) {
            return false;
        }
        Set<GiaoDichThanhToan> transactions = order.getListsGiaoDichThanhToan();
        if (transactions == null || transactions.isEmpty()) {
            return false;
        }
        boolean hasVnPay = false;
        for (GiaoDichThanhToan tx : transactions) {
            String methodName = tx.getPhuongThucThanhToan() != null && tx.getPhuongThucThanhToan().getTen() != null
                    ? tx.getPhuongThucThanhToan().getTen().toUpperCase()
                    : "";
            String txType = tx.getLoaiGiaoDich() != null ? tx.getLoaiGiaoDich().toUpperCase() : "";
            String note = tx.getGhiChu() != null ? tx.getGhiChu().toUpperCase() : "";

            if (methodName.contains("VNPAY") || methodName.contains("CHUYEN_KHOAN") || methodName.contains("QR")
                    || txType.contains("VNPAY") || note.contains("VNPAY")) {
                hasVnPay = true;
                // Nếu giao dịch đã thành công (maGiaoDichNgoai có hoặc trangThai == 1) thì không hủy
                if (tx.getMaGiaoDichNgoai() != null && !tx.getMaGiaoDichNgoai().isBlank()) {
                    return false;
                }
                if (tx.getTrangThai() != null && tx.getTrangThai().ordinal() == 1) {
                    return false;
                }
            }
        }
        return hasVnPay;
    }
}
