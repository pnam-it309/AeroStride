package com.example.be.core.payment;

import com.example.be.core.customer.order.repository.CustomerOrderChiTietSanPhamRepository;
import com.example.be.core.customer.order.repository.CustomerOrderGiaoDichThanhToanRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonChiTietRepository;
import com.example.be.core.customer.order.repository.CustomerOrderHoaDonRepository;
import com.example.be.core.customer.order.repository.CustomerOrderLichSuTrangThaiHoaDonRepository;
import com.example.be.core.customer.order.service.InventoryReservationService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.GiaoDichThanhToan;
import com.example.be.entity.HoaDon;
import com.example.be.entity.HoaDonChiTiet;
import com.example.be.entity.LichSuTrangThaiHoaDon;
import com.example.be.infrastructure.constants.DeliveryMethod;
import com.example.be.infrastructure.constants.OrderConstants;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.constants.PaymentConstants;
import com.example.be.infrastructure.constants.TrangThai;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Ghi nhận kết quả thanh toán thành công từ cổng (VNPay) vào DB:
 * Cập nhật trạng thái giao dịch thanh toán, ghi nhận lịch sử đơn hàng.
 * Đơn hàng trực tuyến thanh toán VNPay thành công được chuyển sang trạng thái XAC_NHAN (Đã xác nhận) và chốt giữ chỗ tồn kho.
 */
@Slf4j
@Service
public class PaymentOrderFinalizer {

    public enum IpnOrderCheckStatus {
        READY,
        CONFIRMED,
        ORDER_NOT_FOUND,
        INVALID_AMOUNT,
        ALREADY_CONFIRMED
    }

    private final CustomerOrderHoaDonRepository hoaDonRepository;
    private final CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    private final CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    private final CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    private final CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final InventoryReservationService inventoryReservationService;

    @Autowired
    public PaymentOrderFinalizer(
            CustomerOrderHoaDonRepository hoaDonRepository,
            CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository,
            CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository,
            CustomerOrderGiaoDichThanhToanRepository giaoDichRepository,
            CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository,
            org.springframework.context.ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) InventoryReservationService inventoryReservationService
    ) {
        this.hoaDonRepository = hoaDonRepository;
        this.hoaDonChiTietRepository = hoaDonChiTietRepository;
        this.chiTietSanPhamRepository = chiTietSanPhamRepository;
        this.giaoDichRepository = giaoDichRepository;
        this.lichSuRepository = lichSuRepository;
        this.eventPublisher = eventPublisher;
        this.inventoryReservationService = inventoryReservationService;
    }

    public PaymentOrderFinalizer(
            CustomerOrderHoaDonRepository hoaDonRepository,
            CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository,
            CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository,
            CustomerOrderGiaoDichThanhToanRepository giaoDichRepository,
            CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository,
            org.springframework.context.ApplicationEventPublisher eventPublisher
    ) {
        this(hoaDonRepository, hoaDonChiTietRepository, chiTietSanPhamRepository,
                giaoDichRepository, lichSuRepository, eventPublisher, null);
    }

    @Transactional(readOnly = true)
    public IpnOrderCheckStatus checkOrderForIpn(String txnRef, BigDecimal paidVnd) {
        if (txnRef == null || txnRef.isBlank() || paidVnd == null) {
            return IpnOrderCheckStatus.ORDER_NOT_FOUND;
        }
        HoaDon hoaDon = hoaDonRepository.findById(txnRef).orElse(null);
        if (hoaDon == null) {
            return IpnOrderCheckStatus.ORDER_NOT_FOUND;
        }
        BigDecimal expected = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : hoaDon.getTongTien();
        if (expected == null) {
            return IpnOrderCheckStatus.INVALID_AMOUNT;
        }
        BigDecimal expectedRounded = expected.setScale(0, RoundingMode.HALF_UP);
        BigDecimal paidRounded = paidVnd.setScale(0, RoundingMode.HALF_UP);
        if (expectedRounded.compareTo(paidRounded) != 0) {
            return IpnOrderCheckStatus.INVALID_AMOUNT;
        }
        if (hoaDon.getTrangThai() != null && hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            return IpnOrderCheckStatus.ALREADY_CONFIRMED;
        }
        return IpnOrderCheckStatus.READY;
    }

    public void verifyCallbackAmount(String txnRef, BigDecimal paidVnd) {
        if (txnRef == null || txnRef.isBlank() || paidVnd == null) {
            throw new IllegalArgumentException("Thiếu thông tin mã đơn hàng hoặc số tiền thanh toán");
        }
        if (verifyAmountAgainstExistingOrder(txnRef, paidVnd)) {
            return;
        }
        throw new IllegalArgumentException("Không tìm thấy đơn hàng tương ứng với mã giao dịch: " + txnRef);
    }

    public void verifyOrderAmountIfPresent(String txnRef, BigDecimal amountVnd) {
        if (txnRef == null || txnRef.isBlank() || amountVnd == null) {
            return;
        }
        verifyAmountAgainstExistingOrder(txnRef, amountVnd);
    }

    private boolean verifyAmountAgainstExistingOrder(String txnRef, BigDecimal paidVnd) {
        HoaDon hoaDon = hoaDonRepository.findById(txnRef).orElse(null);
        if (hoaDon != null) {
            BigDecimal expected = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : hoaDon.getTongTien();
            if (expected == null) {
                throw new IllegalArgumentException("Đơn hàng chưa có tổng tiền hợp lệ");
            }
            BigDecimal expectedRounded = expected.setScale(0, RoundingMode.HALF_UP);
            BigDecimal paidRounded = paidVnd.setScale(0, RoundingMode.HALF_UP);
            if (expectedRounded.compareTo(paidRounded) != 0) {
                throw new IllegalArgumentException(
                        "Số tiền thanh toán (" + paidRounded + ") không khớp với tổng tiền đơn hàng (" + expectedRounded + ")");
            }
            return true;
        }
        if (txnRef.contains("_")) {
            String maHoaDon = txnRef.substring(0, txnRef.indexOf('_'));
            HoaDon posOrder = hoaDonRepository.findByMaHoaDon(maHoaDon).orElse(null);
            if (posOrder != null) {
                BigDecimal expected = posOrder.getTongTienSauGiam() != null ? posOrder.getTongTienSauGiam() : posOrder.getTongTien();
                if (expected != null && paidVnd.compareTo(expected) > 0) {
                    throw new IllegalArgumentException("Số tiền thanh toán vượt quá tổng tiền hóa đơn POS");
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Atomically validates and finalizes a VNPay IPN request under a single PESSIMISTIC_WRITE row lock
     * on HoaDon, eliminating TOCTOU races between concurrent VNPay IPN and browser callback requests.
     */
    @Transactional
    public IpnOrderCheckStatus processIpn(String txnRef, BigDecimal paidVnd, boolean paid, Map<String, String> params) {
        if (txnRef == null || txnRef.isBlank() || paidVnd == null) {
            return IpnOrderCheckStatus.ORDER_NOT_FOUND;
        }
        HoaDon hoaDon = hoaDonRepository.findByIdWithLock(txnRef)
                .orElseGet(() -> hoaDonRepository.findById(txnRef).orElse(null));
        if (hoaDon == null) {
            return IpnOrderCheckStatus.ORDER_NOT_FOUND;
        }
        BigDecimal expected = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : hoaDon.getTongTien();
        if (expected == null) {
            return IpnOrderCheckStatus.INVALID_AMOUNT;
        }
        BigDecimal expectedRounded = expected.setScale(0, RoundingMode.HALF_UP);
        BigDecimal paidRounded = paidVnd.setScale(0, RoundingMode.HALF_UP);
        if (expectedRounded.compareTo(paidRounded) != 0) {
            return IpnOrderCheckStatus.INVALID_AMOUNT;
        }
        if (hoaDon.getTrangThai() != null && hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            return IpnOrderCheckStatus.ALREADY_CONFIRMED;
        }
        if (paid) {
            applyMarkPaid(hoaDon, txnRef, params);
        }
        return IpnOrderCheckStatus.CONFIRMED;
    }

    @Transactional
    public void markPaid(String orderId, Map<String, String> params) {
        if (orderId == null || orderId.isBlank()) return;

        // Acquire PESSIMISTIC_WRITE row lock on HoaDon to serialize concurrent VNPay callback + IPN
        HoaDon hoaDon = hoaDonRepository.findByIdWithLock(orderId)
                .orElseGet(() -> hoaDonRepository.findById(orderId).orElse(null));
        if (hoaDon == null) {
            log.warn("VNPay callback: không tìm thấy hóa đơn id={}", orderId);
            return;
        }

        // Idempotency: chỉ xử lý khi đơn đang ở CHO_XAC_NHAN (chặn replay khi đã XAC_NHAN/DANG_GIAO/HOAN_THANH/DA_HUY)
        if (hoaDon.getTrangThai() != null && hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            log.info("VNPay callback: hóa đơn {} đã ở trạng thái {}, bỏ qua replay.", orderId, hoaDon.getTrangThai());
            return;
        }

        applyMarkPaid(hoaDon, orderId, params);
    }

    private void applyMarkPaid(HoaDon hoaDon, String orderId, Map<String, String> params) {

        String vnpTxnNo = params != null ? params.get("vnp_TransactionNo") : null;
        String vnpTxnRef = params != null ? params.get("vnp_TxnRef") : null;

        // Cập nhật các giao dịch thanh toán của đơn -> đã thanh toán thành công
        java.util.List<GiaoDichThanhToan> gdList = giaoDichRepository.findAllByHoaDon(hoaDon);
        if (gdList != null && !gdList.isEmpty()) {
            for (GiaoDichThanhToan gd : gdList) {
                gd.setTrangThai(TrangThai.NGUNG_HOAT_DONG); // quy ước: đã hoàn tất/đã thanh toán
                gd.setMaGiaoDichNgoai(vnpTxnNo);
                gd.setMaThamChieu(vnpTxnRef);
                gd.setGhiChu("Đã thanh toán qua " + PaymentConstants.METHOD_VNPAY + (vnpTxnNo != null ? " - GD: " + vnpTxnNo : ""));
                gd.setNgayCapNhat(System.currentTimeMillis());
                giaoDichRepository.save(gd);
            }
        } else {
            GiaoDichThanhToan newGd = GiaoDichThanhToan.builder()
                    .hoaDon(hoaDon)
                    .soTien(hoaDon.getTongTienSauGiam())
                    .loaiGiaoDich(PaymentConstants.METHOD_ONLINE)
                    .maGiaoDichNgoai(vnpTxnNo)
                    .maThamChieu(vnpTxnRef)
                    .ghiChu("Đã thanh toán qua " + PaymentConstants.METHOD_VNPAY + (vnpTxnNo != null ? " - GD: " + vnpTxnNo : ""))
                    .build();
            newGd.setTrangThai(TrangThai.NGUNG_HOAT_DONG);
            giaoDichRepository.save(newGd);
        }

        OrderStatus oldStatus = hoaDon.getTrangThai();
        boolean isFromChoXacNhan = (oldStatus == OrderStatus.CHO_XAC_NHAN || oldStatus == null);

        // Với đơn giao hàng (cả Online lẫn Bán hàng tại quầy giao hàng) thanh toán VNPay thành công: Chuyển trạng thái sang ĐÃ XÁC NHẬN
        if (isFromChoXacNhan) {
            boolean isShipping = isOnlineOrder(hoaDon)
                    || hoaDon.getDeliveryMethod() == DeliveryMethod.SHIPPING
                    || DeliveryMethod.SHIPPING.name().equalsIgnoreCase(hoaDon.getLoaiDon())
                    || OrderConstants.LOAI_DON_GIAO_HANG.equalsIgnoreCase(hoaDon.getLoaiDon());

            OrderStatus targetStatus = isShipping ? OrderStatus.XAC_NHAN : OrderStatus.HOAN_THANH;
            hoaDon.setTrangThai(targetStatus);

            // Đơn online: chốt giữ chỗ tồn kho đã trừ lúc checkout (hoặc trừ kho atomic nếu là đơn cũ chưa có reservation)
            if (isOnlineOrder(hoaDon)) {
                boolean committedReservation = inventoryReservationService != null
                        && inventoryReservationService.commitForOrder(hoaDon.getId());
                if (!committedReservation) {
                    java.util.List<HoaDonChiTiet> details = hoaDonChiTietRepository.findAllByHoaDon(hoaDon);
                    if (details != null) {
                        for (HoaDonChiTiet detail : details) {
                            ChiTietSanPham ct = detail.getChiTietSanPham();
                            if (ct != null && detail.getSoLuong() != null && detail.getSoLuong() > 0) {
                                int deducted = chiTietSanPhamRepository.deductStock(ct.getId(), detail.getSoLuong());
                                if (deducted == 0) {
                                    log.warn("VNPay callback: tồn kho không đủ cho ctsp={} khi chốt đơn={}, cần xử lý thủ công",
                                            ct.getId(), orderId);
                                }
                            }
                        }
                    }
                }
            }
        }

        hoaDon.setNgayCapNhat(System.currentTimeMillis());
        hoaDonRepository.save(hoaDon);

        String txnIdentifier = vnpTxnNo != null ? vnpTxnNo : (vnpTxnRef != null ? vnpTxnRef : "Thành công");
        String ghiChuLichSu = isOnlineOrder(hoaDon)
                ? "Khách hàng đã thanh toán thành công qua VNPay (Mã GD: " + txnIdentifier + "). Đơn hàng đã tự động chuyển sang Đã xác nhận."
                : (hoaDon.getTrangThai() == OrderStatus.XAC_NHAN
                        ? "Thanh toán VNPay thành công tại quầy (Mã GD: " + txnIdentifier + "). Đơn giao hàng đã chuyển sang Đã xác nhận."
                        : "Thanh toán thành công qua VNPay (Mã GD: " + txnIdentifier + ").");

        LichSuTrangThaiHoaDon lichSu = LichSuTrangThaiHoaDon.builder()
                .hoaDon(hoaDon)
                .trangThaiCu(oldStatus != null ? oldStatus.ordinal() : OrderStatus.CHO_XAC_NHAN.ordinal())
                .trangThaiMoi(hoaDon.getTrangThai() != null ? hoaDon.getTrangThai().ordinal() : OrderStatus.XAC_NHAN.ordinal())
                .ghiChu(ghiChuLichSu)
                .nguoiThucHien("Khách hàng (VNPay)")
                .build();
        lichSuRepository.save(lichSu);

        log.info("VNPay callback: đã ghi nhận thanh toán cho hóa đơn id={}, vnpTxnNo={}, trangThai={}", orderId, vnpTxnNo, hoaDon.getTrangThai());

        String email = hoaDon.getEmailNguoiNhan() != null && !hoaDon.getEmailNguoiNhan().isBlank()
                ? hoaDon.getEmailNguoiNhan().trim()
                : (hoaDon.getKhachHang() != null && hoaDon.getKhachHang().getEmail() != null ? hoaDon.getKhachHang().getEmail().trim() : null);
        if (isOnlineOrder(hoaDon) && email != null && !email.isBlank()) {
            eventPublisher.publishEvent(new com.example.be.core.common.events.OrderPlacedEvent(
                    this, hoaDon.getId(), email, hoaDon.getTongTienSauGiam()));
            log.info("Published OrderPlacedEvent after VNPay payment for order {} to email {}", hoaDon.getId(), email);
        }
    }

    private boolean isOnlineOrder(HoaDon hoaDon) {
        if (hoaDon.getOrderType() != null) {
            return hoaDon.getOrderType() == OrderType.ONLINE;
        }
        return hoaDon.getNhanVien() == null && OrderType.ONLINE.name().equalsIgnoreCase(hoaDon.getLoaiDon());
    }
}
