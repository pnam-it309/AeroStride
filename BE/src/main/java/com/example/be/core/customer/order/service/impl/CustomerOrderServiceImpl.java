package com.example.be.core.customer.order.service.impl;

import com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest;
import com.example.be.core.customer.order.model.request.CustomerUpdateItemsRequest;
import com.example.be.core.customer.order.model.request.CustomerUpdateShippingRequest;
import com.example.be.core.customer.order.model.response.CustomerOrderResponse;
import com.example.be.core.customer.order.service.CustomerOrderService;
import com.example.be.core.customer.order.repository.*;
import com.example.be.entity.*;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.constants.DeliveryMethod;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.HinhThucPhieuGiamGia;
import com.example.be.infrastructure.constants.PaymentConstants;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.utils.CodeUtils;
import com.example.be.utils.DiscountPriceUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerOrderHoaDonRepository hoaDonRepository;
    private final CustomerOrderHoaDonChiTietRepository hoaDonChiTietRepository;
    private final CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;
    private final CustomerOrderKhachHangRepository khachHangRepository;
    private final CustomerOrderPhieuGiamGiaRepository phieuGiamGiaRepository;
    private final CustomerOrderPhieuGiamGiaCaNhanRepository phieuGiamGiaCaNhanRepository;
    private final com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietDotGiamGiaRepository chiTietDotGiamGiaRepository;
    private final CustomerOrderLichSuTrangThaiHoaDonRepository lichSuRepository;
    private final CustomerOrderGiaoDichThanhToanRepository giaoDichRepository;
    private final CustomerOrderPhuongThucThanhToanRepository phuongThucRepository;
    private final com.example.be.core.payment.PaymentService paymentService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final com.example.be.repository.DiaChiRepository diaChiRepository;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;
    private final com.example.be.core.customer.order.service.InventoryReservationService inventoryReservationService;

    private static final BigDecimal PHI_VAN_CHUYEN = new BigDecimal("30000");
    private static final BigDecimal FREE_SHIP_THRESHOLD = new BigDecimal("500000");
    private static final long COD_RESERVATION_TTL_MS = 365L * 24L * 60L * 60L * 1000L;

    // Xử lý logic đặt hàng trực tuyến (checkout), tính toán tổng tiền, áp dụng voucher, tạo hóa đơn và cập nhật tồn kho
    @Override
    @Transactional
    public CustomerOrderResponse checkout(CustomerOrderCheckoutRequest request, String username) {
        // 1. Tìm hoặc Tự động tạo/lưu Khách Hàng dựa trên thông tin giao hàng (Tránh để "Khách vãng lai")
        KhachHang khachHang = null;
        boolean isAuthenticatedCustomer = false;
        if (username != null && !username.isBlank() && !"anonymousUser".equalsIgnoreCase(username)) {
            khachHang = khachHangRepository.findByTenTaiKhoan(username)
                    .orElse(null);
            isAuthenticatedCustomer = khachHang != null;
        }

        String sdtInput = request.getSoDienThoai() != null ? request.getSoDienThoai().trim() : null;
        String emailInput = request.getEmail() != null ? request.getEmail().trim() : null;
        String tenInput = request.getTenNguoiNhan() != null ? request.getTenNguoiNhan().trim() : null;

        if (khachHang == null) {
            // Tra cứu xem thông tin SĐT hoặc Email này đã tồn tại trong DB chưa
            if (sdtInput != null && !sdtInput.isEmpty()) {
                khachHang = khachHangRepository.findFirstBySdt(sdtInput).orElse(null);
            }
            if (khachHang == null && emailInput != null && !emailInput.isEmpty()) {
                khachHang = khachHangRepository.findFirstByEmail(emailInput).orElse(null);
            }

            // Nếu là khách hàng mới -> Tự động tạo bản ghi KhachHang trong DB
            if (khachHang == null && tenInput != null && !tenInput.isEmpty()) {
                String maKH = CodeUtils.generateRandom(KhachHang.class);
                String defaultAccount = (sdtInput != null && !sdtInput.isEmpty()) ? sdtInput : (emailInput != null && !emailInput.isEmpty() ? emailInput : maKH);

                khachHang = new KhachHang();
                khachHang.setMa(maKH);
                khachHang.setTen(tenInput);
                khachHang.setSdt(sdtInput);
                khachHang.setEmail(emailInput);
                khachHang.setTenTaiKhoan(defaultAccount);
                String randomSecret = generateSecureGuestPassword();
                khachHang.setMatKhau(passwordEncoder != null ? passwordEncoder.encode(randomSecret) : randomSecret);
                khachHang.setXoaMem(false);
                khachHang = khachHangRepository.save(khachHang);

                // Tạo địa chỉ mặc định cho Khách Hàng mới
                DiaChi diaChi = DiaChi.builder()
                        .maDiaChi(CodeUtils.generateRandom(DiaChi.class))
                        .khachHang(khachHang)
                        .tenNguoiNhan(tenInput)
                        .sdtNguoiNhan(sdtInput)
                        .tinh(request.getTinhThanh())
                        .thanhPho(request.getQuanHuyen())
                        .phuongXa(request.getPhuongXa())
                        .diaChiChiTiet(request.getDiaChi())
                        .laMacDinh(true)
                        .build();
                diaChiRepository.save(diaChi);

                khachHang.setDiaChi(diaChi);
                khachHang = khachHangRepository.save(khachHang);
            }
        }

        // 2. Validate và lấy chi tiết sản phẩm
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Giỏ hàng chưa có sản phẩm để đặt hàng.");
        }

        List<ChiTietSanPham> variants = new ArrayList<>();
        Map<String, Integer> quantityMap = new HashMap<>();

        // Lấy đợt giảm giá đang áp dụng cho các biến thể để tính giá thực tế (đồng bộ trang sản phẩm/giỏ hàng)
        List<String> variantIds = request.getItems().stream()
                .map(CustomerOrderCheckoutRequest.CartItem::getIdChiTietSanPham)
                .toList();
        Map<String, List<ChiTietDotGiamGia>> relationMap = chiTietDotGiamGiaRepository
                .findAllByChiTietSanPhamIdIn(variantIds).stream()
                .filter(rel -> rel.getChiTietSanPham() != null)
                .collect(Collectors.groupingBy(rel -> rel.getChiTietSanPham().getId()));
        Map<String, BigDecimal> giaMap = new HashMap<>();

        for (CustomerOrderCheckoutRequest.CartItem item : request.getItems()) {
            if (item.getSoLuong() == null || item.getSoLuong() <= 0) {
                throw new BusinessException("Số lượng sản phẩm trong giỏ hàng không hợp lệ (phải lớn hơn 0).");
            }

            ChiTietSanPham ctsp = chiTietSanPhamRepository.findById(item.getIdChiTietSanPham())
                    .orElseThrow(() -> new BusinessException("Sản phẩm không tồn tại: " + item.getIdChiTietSanPham()));

            if (Boolean.TRUE.equals(ctsp.getXoaMem()) || (ctsp.getTrangThai() != null && ctsp.getTrangThai() != TrangThai.DANG_HOAT_DONG)) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                throw new BusinessException("Không thể đặt hàng vì sản phẩm '" + tenSP + "' đã ngừng hoạt động.");
            }
            if (ctsp.getSanPham() != null && (Boolean.TRUE.equals(ctsp.getSanPham().getXoaMem()) || (ctsp.getSanPham().getTrangThai() != null && ctsp.getSanPham().getTrangThai() != TrangThai.DANG_HOAT_DONG))) {
                throw new BusinessException("Không thể đặt hàng vì sản phẩm '" + ctsp.getSanPham().getTen() + "' đã ngừng hoạt động.");
            }

            // Giá thực tế sau đợt giảm giá của biến thể
            BigDecimal giaHienThoi = DiscountPriceUtils.calculateDiscountedPrice(
                    ctsp.getGiaBan(), relationMap.get(ctsp.getId()));
            giaMap.put(ctsp.getId(), giaHienThoi);

            if (item.getGiaDuKien() != null && giaHienThoi.compareTo(item.getGiaDuKien()) != 0) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                throw new BusinessException("Giá của sản phẩm '" + tenSP + "' đã thay đổi từ đợt giảm giá. Vui lòng tải lại giỏ hàng để cập nhật giá mới nhất.");
            }

            if (ctsp.getSoLuong() < item.getSoLuong()) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                throw new BusinessException("Sản phẩm '" + tenSP + "' chỉ còn " + ctsp.getSoLuong() + " sản phẩm");
            }

            variants.add(ctsp);
            quantityMap.put(item.getIdChiTietSanPham(), item.getSoLuong());
        }

        // 3. Tính tổng tiền (theo giá đã áp đợt giảm giá)
        BigDecimal tongTien = BigDecimal.ZERO;
        for (ChiTietSanPham ctsp : variants) {
            int soLuong = quantityMap.get(ctsp.getId());
            tongTien = tongTien.add(giaMap.get(ctsp.getId()).multiply(BigDecimal.valueOf(soLuong)));
        }

        // 4. Tính phí vận chuyển phía server (không tin giá trị 0 từ client cho đơn dưới ngưỡng miễn phí)
        BigDecimal phiVanChuyen = calculateServerShippingFee(tongTien, request.getPhiVanChuyen());

        // 5. Áp dụng voucher (nếu có)
        BigDecimal tienGiam = BigDecimal.ZERO;
        PhieuGiamGia voucher = null;
        PhieuGiamGiaCaNhan personalVoucher = null;
        if (request.getIdPhieuGiamGia() != null && !request.getIdPhieuGiamGia().isBlank()) {
            voucher = phieuGiamGiaRepository.findById(request.getIdPhieuGiamGia())
                    .orElseThrow(() -> new BusinessException("Voucher không tồn tại"));

            // Validate voucher
            if (voucher.getTrangThai() != com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG) {
                throw new BusinessException("Voucher đã bị ngừng hoạt động");
            }

            long now = System.currentTimeMillis();
            if (voucher.getNgayBatDau() != null && now < voucher.getNgayBatDau()) {
                throw new BusinessException("Voucher chưa đến thời gian sử dụng");
            }
            if (voucher.getNgayKetThuc() != null && now > voucher.getNgayKetThuc()) {
                throw new BusinessException("Voucher đã hết hạn");
            }
            // Quy ước dữ liệu: -1 là phiếu vô hạn, 0 mới là đã hết lượt.
            if (voucher.getSoLuong() != null && voucher.getSoLuong() == 0) {
                throw new BusinessException("Voucher đã hết lượt sử dụng");
            }
            if (voucher.getDonHangToiThieu() != null && tongTien.compareTo(voucher.getDonHangToiThieu()) < 0) {
                throw new BusinessException("Đơn hàng chưa đạt giá trị tối thiểu để áp dụng voucher");
            }

            // Kiểm tra quyền sở hữu và đánh dấu đã dùng nếu là phiếu cá nhân (chặn guest checkout dùng SĐT/email người khác)
            if (HinhThucPhieuGiamGia.isCaNhan(voucher.getHinhThuc())) {
                if (!isAuthenticatedCustomer || khachHang == null) {
                    throw new BusinessException("Vui lòng đăng nhập để sử dụng phiếu giảm giá cá nhân");
                }
                final String voucherId = voucher.getId();
                personalVoucher = phieuGiamGiaCaNhanRepository.findByKhachHangId(khachHang.getId()).stream()
                        .filter(pgn -> pgn.getPhieuGiamGia() != null && voucherId.equals(pgn.getPhieuGiamGia().getId()))
                        .filter(pgn -> !Boolean.TRUE.equals(pgn.getXoaMem()))
                        .filter(pgn -> !Boolean.TRUE.equals(pgn.getDaSuDung()))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException("Bạn không sở hữu phiếu giảm giá cá nhân này hoặc phiếu đã được sử dụng"));

                int marked = phieuGiamGiaCaNhanRepository.markUsedIfUnused(personalVoucher.getId(), now);
                if (marked == 0) {
                    throw new BusinessException("Phiếu giảm giá cá nhân này đã được sử dụng");
                }
                personalVoucher.setDaSuDung(true);
                personalVoucher.setNgaySuDung(now);
            }

            // Tính tiền giảm
            if ("PHAN_TRAM".equals(voucher.getLoaiPhieu()) && voucher.getPhanTramGiamGia() != null) {
                tienGiam = tongTien.multiply(BigDecimal.valueOf(voucher.getPhanTramGiamGia()))
                        .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
                if (voucher.getGiamToiDa() != null && tienGiam.compareTo(voucher.getGiamToiDa()) > 0) {
                    tienGiam = voucher.getGiamToiDa();
                }
            } else if (voucher.getSoTienGiam() != null) {
                tienGiam = voucher.getSoTienGiam();
            }

            // Trừ số lượng voucher atomic để chống overspend khi checkout đồng thời
            if (voucher.getSoLuong() != null && voucher.getSoLuong() > 0) {
                int updated = phieuGiamGiaRepository.decrementQuantityIfAvailable(voucher.getId());
                if (updated == 0) {
                    throw new BusinessException("Voucher đã hết lượt sử dụng");
                }
                voucher.setSoLuong(voucher.getSoLuong() - 1);
            }
        }

        BigDecimal tongTienSauGiam = tongTien.add(phiVanChuyen).subtract(tienGiam);
        if (tongTienSauGiam.compareTo(BigDecimal.ZERO) < 0) {
            tongTienSauGiam = BigDecimal.ZERO;
        }

        // 6. Tạo hóa đơn
        String diaChiFull = java.util.stream.Stream.of(
                        request.getDiaChi(),
                        request.getPhuongXa(),
                        request.getQuanHuyen(),
                        request.getTinhThanh())
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .collect(Collectors.joining(", "));

        String recipientEmail = (request.getEmail() != null && !request.getEmail().isBlank())
                ? request.getEmail().trim()
                : (khachHang != null && khachHang.getEmail() != null ? khachHang.getEmail().trim() : null);

        boolean isVnPay = PaymentConstants.METHOD_VNPAY.equalsIgnoreCase(request.getPhuongThucThanhToan());
        boolean isZeroAmountVnPay = isVnPay && tongTienSauGiam.compareTo(BigDecimal.ZERO) == 0;
        OrderStatus initialStatus = isZeroAmountVnPay ? OrderStatus.XAC_NHAN : OrderStatus.CHO_XAC_NHAN;

        HoaDon hoaDon = HoaDon.builder()
                .maHoaDon(CodeUtils.generateRandom(HoaDon.class))
                .trangThai(initialStatus)
                .khachHang(khachHang)
                .loaiDon(OrderType.ONLINE.name())
                .orderType(OrderType.ONLINE)
                .deliveryMethod(DeliveryMethod.SHIPPING)
                .tongTien(tongTien)
                .phiVanChuyen(phiVanChuyen)
                .tongTienSauGiam(tongTienSauGiam)
                .tenNguoiNhan(request.getTenNguoiNhan())
                .diaChiNguoiNhan(diaChiFull)
                .soDienThoaiNguoiNhan(request.getSoDienThoai())
                .emailNguoiNhan(recipientEmail)
                .ghiChu(request.getGhiChu())
                .phieuGiamGia(voucher)
                .phieuGiamGiaCaNhan(personalVoucher)
                .ngayDuKienNhan(System.currentTimeMillis() + 3L * 24 * 60 * 60 * 1000) // +3 ngày
                .build();

        hoaDon = hoaDonRepository.save(hoaDon);

        // 7. Tạo chi tiết hóa đơn & giữ chỗ tồn kho atomic (cho cả VNPay và COD để chống overselling)
        for (ChiTietSanPham ctsp : variants) {
            int soLuong = quantityMap.get(ctsp.getId());
            if (ctsp.getSoLuong() == null || ctsp.getSoLuong() < soLuong) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                throw new BusinessException("Sản phẩm '" + tenSP + "' không đủ số lượng trong kho. Vui lòng tải lại giỏ hàng.");
            }

            HoaDonChiTiet hdct = HoaDonChiTiet.builder()
                    .hoaDon(hoaDon)
                    .chiTietSanPham(ctsp)
                    .soLuong(soLuong)
                    .donGia(giaMap.get(ctsp.getId()))
                    .build();
            hoaDonChiTietRepository.save(hdct);
        }

        if (inventoryReservationService != null) {
            long reservationTtl = isVnPay
                    ? com.example.be.core.customer.order.service.InventoryReservationService.DEFAULT_RESERVATION_TTL_MS
                    : COD_RESERVATION_TTL_MS;
            inventoryReservationService.reserveForOrder(hoaDon.getId(), quantityMap, reservationTtl);
            if (isZeroAmountVnPay) {
                inventoryReservationService.commitForOrder(hoaDon.getId());
            }
        }

        // 8. Tạo lịch sử trạng thái
        String historyNote = isZeroAmountVnPay
                ? "Khách hàng đặt hàng trực tuyến (0đ) - Tự động xác nhận miễn phí"
                : "Khách hàng đặt hàng trực tuyến" + (isVnPay ? " - Chờ thanh toán VNPay" : "");
        LichSuTrangThaiHoaDon lichSu = LichSuTrangThaiHoaDon.builder()
                .hoaDon(hoaDon)
                .trangThaiCu(null)
                .trangThaiMoi(initialStatus.ordinal())
                .ghiChu(historyNote)
                .nguoiThucHien(username)
                .build();
        lichSuRepository.save(lichSu);

        // 9. Tạo giao dịch thanh toán
        PhuongThucThanhToan pttt = null;
        List<PhuongThucThanhToan> allPttt = phuongThucRepository.findAll();
        String payMethod = request.getPhuongThucThanhToan();
        boolean isCashMethod = PaymentConstants.isCashOrCod(payMethod);
        for (PhuongThucThanhToan pt : allPttt) {
            if (pt.getTen() != null && (pt.getTen().toUpperCase().contains(payMethod.toUpperCase())
                    || (isCashMethod && PaymentConstants.isCashOrCod(pt.getTen())))) {
                pttt = pt;
                break;
            }
        }

        GiaoDichThanhToan giaoDich = GiaoDichThanhToan.builder()
                .hoaDon(hoaDon)
                .phuongThucThanhToan(pttt)
                .soTien(tongTienSauGiam)
                .loaiGiaoDich(isCashMethod ? PaymentConstants.METHOD_COD : PaymentConstants.METHOD_ONLINE)
                .maGiaoDichNgoai(isZeroAmountVnPay ? "FREE_0_VND" : null)
                .ghiChu(isZeroAmountVnPay
                        ? "Đơn hàng 0đ được tự động xác nhận (không qua cổng VNPay)"
                        : "Thanh toán đơn hàng trực tuyến - " + payMethod)
                .build();
        if (isZeroAmountVnPay) {
            giaoDich.setTrangThai(TrangThai.NGUNG_HOAT_DONG);
        }
        giaoDichRepository.save(giaoDich);

        // Đơn COD hoặc đơn 0đ: Gửi email xác nhận đặt hàng ngay. Đơn VNPay > 0đ: Sẽ gửi sau khi thanh toán thành công qua PaymentOrderFinalizer.
        if ((!isVnPay || isZeroAmountVnPay) && recipientEmail != null && !recipientEmail.isBlank()) {
            eventPublisher.publishEvent(new com.example.be.core.common.events.OrderPlacedEvent(
                    this, hoaDon.getId(), recipientEmail, tongTienSauGiam));
            log.info("Published OrderPlacedEvent for order {} to email {}", hoaDon.getId(), recipientEmail);
        }

        log.info("Checkout thành công: hoaDon={}, khachHang={}, tongTien={}, trangThai={}", hoaDon.getId(), username, tongTienSauGiam, initialStatus);

        return mapToResponse(hoaDon, payMethod);
    }

    // Lấy danh sách các đơn hàng (hóa đơn online) của khách hàng, có thể lọc theo trạng thái
    @Override
    @Transactional(readOnly = true)
    public List<CustomerOrderResponse> getMyOrders(String username, String trangThai, String keyword) {
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng"));

        List<HoaDon> hoaDons = hoaDonRepository.findByKhachHangIdOrderByNgayTaoDesc(khachHang.getId()).stream()
                .filter(hd -> hd.getOrderType() == OrderType.ONLINE
                        || (hd.getOrderType() == null && hd.getNhanVien() == null
                                && OrderType.ONLINE.name().equalsIgnoreCase(hd.getLoaiDon())))
                .filter(hd -> {
                    if (trangThai == null || trangThai.isBlank()) return true;
                    return hd.getTrangThai() != null && hd.getTrangThai().name().equals(trangThai);
                })
                .filter(hd -> {
                    if (keyword == null || keyword.isBlank()) return true;
                    String kw = keyword.trim().toLowerCase();
                    if (hd.getMaHoaDon() != null && hd.getMaHoaDon().toLowerCase().contains(kw)) return true;
                    if (hd.getListsHoaDonChiTiet() != null) {
                        return hd.getListsHoaDonChiTiet().stream().anyMatch(hdct -> {
                            if (hdct.getChiTietSanPham() != null && hdct.getChiTietSanPham().getSanPham() != null) {
                                String maSP = hdct.getChiTietSanPham().getSanPham().getMa();
                                String tenSP = hdct.getChiTietSanPham().getSanPham().getTen();
                                if (maSP != null && maSP.toLowerCase().contains(kw)) return true;
                                return tenSP != null && tenSP.toLowerCase().contains(kw);
                            }
                            return false;
                        });
                    }
                    return false;
                })
                .toList();

        return hoaDons.stream().map(hd -> mapToResponse(hd, null)).toList();
    }

    // Lấy thông tin chi tiết của một đơn hàng cụ thể thuộc về khách hàng
    @Override
    @Transactional(readOnly = true)
    public CustomerOrderResponse getOrderDetail(String id, String username) {
        HoaDon hoaDon = findOwnedOrder(id, username);
        return mapToResponse(hoaDon, null);
    }

    // Tra cứu đơn hàng công khai yêu cầu đồng thời Mã đơn hàng VÀ Số điện thoại nhận hàng để chống IDOR
    @Override
    @Transactional(readOnly = true)
    public CustomerOrderResponse trackOrder(String maHoaDon, String soDienThoai) {
        boolean hasCode = maHoaDon != null && !maHoaDon.isBlank();
        boolean hasPhone = soDienThoai != null && !soDienThoai.isBlank();

        if (!hasCode || !hasPhone) {
            throw new BusinessException("Vui lòng nhập đầy đủ Mã đơn hàng và Số điện thoại để tra cứu.");
        }

        HoaDon hoaDon = hoaDonRepository.findByMaHoaDon(maHoaDon.trim())
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng với mã: " + maHoaDon, HttpStatus.NOT_FOUND));
        if (hoaDon.getSoDienThoaiNguoiNhan() == null
                || !hoaDon.getSoDienThoaiNguoiNhan().trim().equals(soDienThoai.trim())) {
            throw new BusinessException("Số điện thoại không khớp với thông tin đơn hàng này.", HttpStatus.FORBIDDEN);
        }

        return mapToResponse(hoaDon, null);
    }

    // Hủy đơn hàng đang chờ xác nhận, hoàn lại số lượng tồn kho và lượt sử dụng voucher
    @Override
    @Transactional
    public void cancelOrder(String id, String username) {
        HoaDon hoaDon = hoaDonRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng"));

        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng"));

        if (hoaDon.getKhachHang() == null || !hoaDon.getKhachHang().getId().equals(khachHang.getId())) {
            throw new BusinessException("Bạn không có quyền hủy đơn hàng này");
        }

        if (hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            throw new BusinessException("Chỉ có thể hủy đơn hàng ở trạng thái 'Chờ xác nhận'");
        }

        // Giải phóng giữ chỗ tồn kho (nếu đơn online đã đặt giữ chỗ lúc checkout VNPay)
        if (inventoryReservationService != null) {
            inventoryReservationService.releaseForOrder(hoaDon.getId(), "Khách hàng hủy đơn hàng");
        }

        // Hoàn voucher (cả chung và cá nhân)
        if (hoaDon.getPhieuGiamGia() != null) {
            PhieuGiamGia voucher = hoaDon.getPhieuGiamGia();
            if (voucher.getSoLuong() != null && voucher.getSoLuong() >= 0) {
                voucher.setSoLuong(voucher.getSoLuong() + 1);
                phieuGiamGiaRepository.save(voucher);
            }
        }
        if (hoaDon.getPhieuGiamGiaCaNhan() != null) {
            PhieuGiamGiaCaNhan personalVoucher = hoaDon.getPhieuGiamGiaCaNhan();
            personalVoucher.setDaSuDung(false);
            personalVoucher.setNgaySuDung(null);
            phieuGiamGiaCaNhanRepository.save(personalVoucher);
        }

        // Cập nhật trạng thái
        int oldStatus = hoaDon.getTrangThai().ordinal();
        hoaDon.setTrangThai(OrderStatus.DA_HUY);
        hoaDonRepository.save(hoaDon);

        // Lưu lịch sử
        LichSuTrangThaiHoaDon lichSu = LichSuTrangThaiHoaDon.builder()
                .hoaDon(hoaDon)
                .trangThaiCu(oldStatus)
                .trangThaiMoi(OrderStatus.DA_HUY.ordinal())
                .ghiChu("Khách hàng hủy đơn hàng")
                .nguoiThucHien(username)
                .build();
        lichSuRepository.save(lichSu);

        log.info("Hủy đơn hàng thành công: hoaDon={}, khachHang={}", id, username);
    }

    private boolean hasUpdatedShippingInfo(HoaDon hoaDon) {
        if (hoaDon.getListsLichSuHoaDon() == null || hoaDon.getListsLichSuHoaDon().isEmpty()) {
            return false;
        }
        return hoaDon.getListsLichSuHoaDon().stream().anyMatch(ls -> {
            String note = ls.getGhiChu();
            if (note == null) return false;
            String lower = note.toLowerCase();
            return lower.contains("cập nhật thông tin nhận hàng")
                    || lower.contains("cập nhật thông tin giao hàng")
                    || lower.contains("cập nhật thông tin giao nhận")
                    || lower.contains("thông tin người nhận")
                    || lower.contains("thay đổi địa chỉ")
                    || lower.contains("thay đổi người nhận");
        });
    }

    private String formatTien(BigDecimal value) {
        if (value == null) return "0";
        return String.format("%,d", value.longValue()).replace(',', '.');
    }

    // Khách cập nhật thông tin nhận hàng (sđt, địa chỉ, ghi chú) khi đơn đang chờ xác nhận (tối đa 1 lần duy nhất).
    @Override
    @Transactional
    public CustomerOrderResponse updateShippingInfo(String id, CustomerUpdateShippingRequest request, String username) {
        HoaDon hoaDon = findOwnedOrder(id, username);

        if (hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            throw new BusinessException("Chỉ có thể sửa thông tin khi đơn hàng đang ở trạng thái 'Chờ xác nhận'");
        }

        if (hasUpdatedShippingInfo(hoaDon)) {
            throw new BusinessException("Thông tin nhận hàng của đơn hàng chỉ được phép thay đổi 1 lần duy nhất.");
        }

        String oldTen = hoaDon.getTenNguoiNhan();
        String oldSdt = hoaDon.getSoDienThoaiNguoiNhan();
        String oldDiaChi = hoaDon.getDiaChiNguoiNhan();

        hoaDon.setTenNguoiNhan(request.getTenNguoiNhan());
        hoaDon.setSoDienThoaiNguoiNhan(request.getSoDienThoaiNguoiNhan());
        hoaDon.setDiaChiNguoiNhan(request.getDiaChiNguoiNhan());
        hoaDon.setGhiChu(request.getGhiChu());
        hoaDon.setNgayCapNhat(System.currentTimeMillis());
        hoaDonRepository.save(hoaDon);

        // Ghi lịch sử chi tiết thay đổi
        StringBuilder changes = new StringBuilder("Khách hàng cập nhật thông tin nhận hàng: ");
        boolean hasChange = false;
        if (request.getTenNguoiNhan() != null && !request.getTenNguoiNhan().equals(oldTen)) {
            changes.append(String.format("Tên: '%s' -> '%s'; ", oldTen, request.getTenNguoiNhan()));
            hasChange = true;
        }
        if (request.getSoDienThoaiNguoiNhan() != null && !request.getSoDienThoaiNguoiNhan().equals(oldSdt)) {
            changes.append(String.format("SĐT: '%s' -> '%s'; ", oldSdt, request.getSoDienThoaiNguoiNhan()));
            hasChange = true;
        }
        if (request.getDiaChiNguoiNhan() != null && !request.getDiaChiNguoiNhan().equals(oldDiaChi)) {
            changes.append(String.format("Địa chỉ: '%s' -> '%s'; ", oldDiaChi, request.getDiaChiNguoiNhan()));
            hasChange = true;
        }
        if (!hasChange) {
            changes.append("Lưu thông tin giao nhận");
        }

        LichSuTrangThaiHoaDon lichSu = LichSuTrangThaiHoaDon.builder()
                .hoaDon(hoaDon)
                .trangThaiCu(hoaDon.getTrangThai().ordinal())
                .trangThaiMoi(hoaDon.getTrangThai().ordinal())
                .ghiChu(changes.toString().trim())
                .nguoiThucHien(username)
                .build();
        lichSuRepository.save(lichSu);

        log.info("Khách cập nhật thông tin nhận hàng: hoaDon={}, khachHang={}", id, username);
        return mapToResponse(hoaDon, null);
    }

    // Khách cập nhật số lượng sản phẩm trong đơn khi đang chờ xác nhận (cả tiền mặt & trả trước).
    @Override
    @Transactional
    public CustomerOrderResponse updateItems(String id, CustomerUpdateItemsRequest request, String username) {
        HoaDon hoaDon = findOwnedOrder(id, username);

        if (hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            throw new BusinessException("Chỉ có thể sửa sản phẩm khi đơn hàng đang ở trạng thái 'Chờ xác nhận'");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Đơn hàng phải còn ít nhất 1 sản phẩm");
        }

        BigDecimal tongTienCu = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : BigDecimal.ZERO;
        boolean daThanhToan = hoaDon.getListsGiaoDichThanhToan() != null && hoaDon.getListsGiaoDichThanhToan().stream()
                .anyMatch(gd -> gd.getTrangThai() == TrangThai.NGUNG_HOAT_DONG
                        && gd.getMaGiaoDichNgoai() != null && !gd.getMaGiaoDichNgoai().isBlank());

        List<HoaDonChiTiet> currentItems = hoaDonChiTietRepository.findAllByHoaDon(hoaDon);
        Map<String, HoaDonChiTiet> hdctByVariant = new HashMap<>();
        for (HoaDonChiTiet hdct : currentItems) {
            if (hdct.getChiTietSanPham() != null) {
                hdctByVariant.put(hdct.getChiTietSanPham().getId(), hdct);
            }
        }

        Map<String, Integer> activeReservedByVariant = inventoryReservationService != null
                ? inventoryReservationService.getActiveQuantitiesByVariant(hoaDon.getId())
                : Map.of();
        Map<String, Integer> updatedQuantities = new HashMap<>();

        List<String> variantIds = request.getItems().stream()
                .map(CustomerUpdateItemsRequest.Item::getIdChiTietSanPham)
                .filter(Objects::nonNull)
                .toList();
        Map<String, List<ChiTietDotGiamGia>> discountRelationMap = (chiTietDotGiamGiaRepository != null && !variantIds.isEmpty())
                ? chiTietDotGiamGiaRepository.findAllByChiTietSanPhamIdIn(variantIds).stream()
                        .filter(rel -> rel.getChiTietSanPham() != null)
                        .collect(Collectors.groupingBy(rel -> rel.getChiTietSanPham().getId()))
                : Map.of();

        StringBuilder doiGiaNote = new StringBuilder();
        for (CustomerUpdateItemsRequest.Item item : request.getItems()) {
            HoaDonChiTiet hdct = hdctByVariant.get(item.getIdChiTietSanPham());
            if (hdct == null) {
                throw new BusinessException("Sản phẩm không thuộc đơn hàng này");
            }
            if (item.getSoLuong() == null || item.getSoLuong() < 1) {
                throw new BusinessException("Số lượng mỗi sản phẩm phải tối thiểu là 1");
            }

            ChiTietSanPham ctsp = hdct.getChiTietSanPham();
            int reservedForOrder = activeReservedByVariant.getOrDefault(ctsp.getId(), 0);
            int availableStock = (ctsp.getSoLuong() != null ? ctsp.getSoLuong() : 0) + reservedForOrder;
            if (availableStock < item.getSoLuong()) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                throw new BusinessException("Sản phẩm '" + tenSP + "' chỉ còn " + availableStock + " sản phẩm");
            }

            // Phát hiện & áp dụng đổi giá (giữ đúng giá đợt giảm giá đang hiệu lực)
            BigDecimal giaCu = hdct.getDonGia();
            BigDecimal giaMoi = (chiTietDotGiamGiaRepository != null)
                    ? DiscountPriceUtils.calculateDiscountedPrice(ctsp.getGiaBan(), discountRelationMap.get(ctsp.getId()))
                    : ctsp.getGiaBan();
            if (giaCu != null && giaMoi != null && giaCu.compareTo(giaMoi) != 0) {
                String tenSP = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : ctsp.getMaChiTietSanPham();
                doiGiaNote.append(String.format("Giá '%s' đổi từ %sđ thành %sđ. ",
                        tenSP, giaCu.toBigInteger(), giaMoi.toBigInteger()));
                hdct.setDonGia(giaMoi);
            }

            hdct.setSoLuong(item.getSoLuong());
            hoaDonChiTietRepository.save(hdct);
            updatedQuantities.put(ctsp.getId(), item.getSoLuong());
        }

        if (!activeReservedByVariant.isEmpty() && inventoryReservationService != null) {
            inventoryReservationService.adjustForOrder(hoaDon.getId(), updatedQuantities);
        }

        recalculateTotals(hoaDon);
        BigDecimal tongTienMoi = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : BigDecimal.ZERO;

        // Xử lý Phụ phí / Hoàn phí nếu đơn đã thanh toán trước (hoặc trả trước)
        StringBuilder noteBuilder = new StringBuilder("Khách hàng cập nhật số lượng sản phẩm");
        if (!doiGiaNote.isEmpty()) {
            noteBuilder.append(". ").append(doiGiaNote.toString().trim());
        }

        if (daThanhToan) {
            if (tongTienMoi.compareTo(tongTienCu) > 0) {
                BigDecimal phuPhi = tongTienMoi.subtract(tongTienCu);
                noteBuilder.append(String.format(". Tổng tiền tăng từ %sđ lên %sđ. Phát sinh phụ phí cần thu thêm: %sđ",
                        formatTien(tongTienCu), formatTien(tongTienMoi), formatTien(phuPhi)));
                hoaDon.setDaHoanPhi(null);
            } else if (tongTienMoi.compareTo(tongTienCu) < 0) {
                BigDecimal tienHoan = tongTienCu.subtract(tongTienMoi);
                noteBuilder.append(String.format(". Tổng tiền giảm từ %sđ xuống %sđ. Phát sinh tiền hoàn trả lại khách: %sđ",
                        formatTien(tongTienCu), formatTien(tongTienMoi), formatTien(tienHoan)));
                hoaDon.setDaHoanPhi(false);
                hoaDon.setPhiHoanHang(tienHoan);
            }
        } else {
            noteBuilder.append(String.format(". Tổng tiền đơn hàng: %sđ", formatTien(tongTienMoi)));
        }

        hoaDonRepository.save(hoaDon);

        LichSuTrangThaiHoaDon lichSu = LichSuTrangThaiHoaDon.builder()
                .hoaDon(hoaDon)
                .trangThaiCu(hoaDon.getTrangThai().ordinal())
                .trangThaiMoi(hoaDon.getTrangThai().ordinal())
                .ghiChu(noteBuilder.toString().trim())
                .nguoiThucHien(username)
                .build();
        lichSuRepository.save(lichSu);

        log.info("Khách cập nhật sản phẩm: hoaDon={}, khachHang={}", id, username);
        return mapToResponse(hoaDon, null);
    }

    // Tạo lại URL thanh toán VNPay cho đơn chưa thanh toán (cho phép thanh toán lại khi đã tắt/hủy cổng hoặc thanh toán thất bại)
    @Override
    @Transactional(readOnly = true)
    public String createVnPayUrl(String id, String returnUrl, String username) {
        HoaDon hoaDon = findOwnedOrder(id, username);

        if (isCashOrder(hoaDon)) {
            throw new BusinessException("Đơn hàng thanh toán khi nhận hàng (COD) không hỗ trợ thanh toán qua VNPay");
        }

        boolean daThanhToan = hoaDon.getListsGiaoDichThanhToan() != null && hoaDon.getListsGiaoDichThanhToan().stream()
                .anyMatch(gd -> gd.getTrangThai() == TrangThai.NGUNG_HOAT_DONG
                        && gd.getMaGiaoDichNgoai() != null && !gd.getMaGiaoDichNgoai().isBlank());
        if (daThanhToan) {
            throw new BusinessException("Đơn hàng này đã được thanh toán thành công");
        }
        if (hoaDon.getTrangThai() != OrderStatus.CHO_XAC_NHAN) {
            throw new BusinessException("Chỉ có thể thanh toán lại khi đơn đang ở trạng thái 'Chờ xác nhận'");
        }

        BigDecimal amount = hoaDon.getTongTienSauGiam() != null ? hoaDon.getTongTienSauGiam() : hoaDon.getTongTien();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Đơn hàng 0đ không cần thanh toán qua cổng VNPay");
        }
        com.example.be.core.payment.dto.PaymentRequest payReq = com.example.be.core.payment.dto.PaymentRequest.builder()
                .amount(amount)
                .orderId(hoaDon.getId())
                .orderInfo("Thanh toan don hang " + hoaDon.getMaHoaDon())
                .returnUrl(returnUrl)
                .build();

        String url = paymentService.createPaymentUrl(payReq);
        log.info("Tạo lại URL VNPay: hoaDon={}, khachHang={}", id, username);
        return url;
    }

    // Lấy danh sách phiếu giảm giá hợp lệ theo tổng tiền giỏ hàng: gồm phiếu CÔNG KHAI và
    // phiếu CÁ NHÂN đã phát riêng cho khách hàng đang đăng nhập (username có thể null nếu là khách vãng lai).
    @Override
    @Transactional(readOnly = true)
    public List<PhieuGiamGia> getAvailableVouchers(BigDecimal tongTien, String username) {
        long now = System.currentTimeMillis();

        java.util.function.Predicate<PhieuGiamGia> hopLeCaNhan = v ->
                (v.getNgayBatDau() == null || now >= v.getNgayBatDau())
                && (v.getNgayKetThuc() == null || now <= v.getNgayKetThuc())
                && v.getTrangThai() == com.example.be.infrastructure.constants.TrangThai.DANG_HOAT_DONG;

        java.util.function.Predicate<PhieuGiamGia> hopLeCongKhai = v ->
                (v.getSoLuong() == null || v.getSoLuong() != 0)
                && hopLeCaNhan.test(v);

        // LinkedHashMap: loại trùng theo id, giữ thứ tự (công khai trước, cá nhân sau)
        Map<String, PhieuGiamGia> result = new LinkedHashMap<>();

        // 1. Phiếu công khai
        phieuGiamGiaRepository.findAllByTrangThai(TrangThai.DANG_HOAT_DONG).stream()
                .filter(v -> HinhThucPhieuGiamGia.isCongKhai(v.getHinhThuc()))
                .filter(hopLeCongKhai)
                .forEach(v -> result.put(v.getId(), v));

        // 2. Phiếu cá nhân đã phát cho khách hàng đang đăng nhập (chưa dùng, chưa xóa mềm)
        if (username != null && !username.isBlank() && !"anonymousUser".equalsIgnoreCase(username)) {
            khachHangRepository.findByTenTaiKhoan(username).ifPresent(kh ->
                    phieuGiamGiaCaNhanRepository.findByKhachHangId(kh.getId()).stream()
                            .filter(pgn -> !Boolean.TRUE.equals(pgn.getXoaMem()))
                            .filter(pgn -> !Boolean.TRUE.equals(pgn.getDaSuDung()))
                            .map(PhieuGiamGiaCaNhan::getPhieuGiamGia)
                            .filter(Objects::nonNull)
                            .filter(hopLeCaNhan)
                            .forEach(v -> result.put(v.getId(), v))
            );
        }

        return new ArrayList<>(result.values());
    }

    // ===== PRIVATE HELPERS =====

    // Tìm đơn hàng và xác thực quyền sở hữu của khách hàng đang đăng nhập
    private HoaDon findOwnedOrder(String id, String username) {
        if (username == null || username.isBlank() || "anonymousUser".equalsIgnoreCase(username)) {
            throw new BusinessException("Vui lòng đăng nhập để thao tác đơn hàng này", HttpStatus.UNAUTHORIZED);
        }
        HoaDon hoaDon = hoaDonRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng", HttpStatus.NOT_FOUND));

        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng", HttpStatus.NOT_FOUND));

        if (hoaDon.getKhachHang() == null || !hoaDon.getKhachHang().getId().equals(khachHang.getId())) {
            throw new BusinessException("Bạn không có quyền thao tác đơn hàng này", HttpStatus.FORBIDDEN);
        }
        return hoaDon;
    }

    // Xác định đơn có phải thanh toán tiền mặt (COD) hay không.
    private boolean isCashOrder(HoaDon hoaDon) {
        return PaymentConstants.isCashOrder(hoaDon);
    }

    // Tính lại tổng tiền của đơn dựa trên các dòng sản phẩm hiện tại.
    // Giữ nguyên phí vận chuyển; áp dụng lại voucher nếu vẫn còn đủ điều kiện tối thiểu.
    private void recalculateTotals(HoaDon hoaDon) {
        List<HoaDonChiTiet> items = hoaDonChiTietRepository.findAllByHoaDon(hoaDon);
        BigDecimal tongTien = items.stream()
                .map(d -> d.getDonGia().multiply(BigDecimal.valueOf(d.getSoLuong())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal phiVanChuyen = calculateServerShippingFee(tongTien, hoaDon.getPhiVanChuyen());
        hoaDon.setPhiVanChuyen(phiVanChuyen);

        // Tính lại tiền giảm từ voucher đang gắn (nếu còn đủ điều kiện)
        BigDecimal tienGiam = BigDecimal.ZERO;
        PhieuGiamGia voucher = hoaDon.getPhieuGiamGia();
        if (voucher != null) {
            boolean duDieuKien = voucher.getDonHangToiThieu() == null
                    || tongTien.compareTo(voucher.getDonHangToiThieu()) >= 0;
            if (duDieuKien) {
                if ("PHAN_TRAM".equals(voucher.getLoaiPhieu()) && voucher.getPhanTramGiamGia() != null) {
                    tienGiam = tongTien.multiply(BigDecimal.valueOf(voucher.getPhanTramGiamGia()))
                            .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
                    if (voucher.getGiamToiDa() != null && tienGiam.compareTo(voucher.getGiamToiDa()) > 0) {
                        tienGiam = voucher.getGiamToiDa();
                    }
                } else if (voucher.getSoTienGiam() != null) {
                    tienGiam = voucher.getSoTienGiam();
                }
            }
        }

        BigDecimal tongTienSauGiam = tongTien.add(phiVanChuyen).subtract(tienGiam);
        if (tongTienSauGiam.compareTo(BigDecimal.ZERO) < 0) {
            tongTienSauGiam = BigDecimal.ZERO;
        }

        hoaDon.setTongTien(tongTien);
        hoaDon.setTongTienSauGiam(tongTienSauGiam);
        hoaDon.setNgayCapNhat(System.currentTimeMillis());
        hoaDonRepository.save(hoaDon);
    }

    // Mapper chuyển đổi từ entity HoaDon sang DTO CustomerOrderResponse để trả về frontend
    private CustomerOrderResponse mapToResponse(HoaDon hoaDon, String payMethod) {
        List<HoaDonChiTiet> items = hoaDonChiTietRepository.findAllByHoaDon(hoaDon);

        List<CustomerOrderResponse.OrderItemResponse> itemResponses = items.stream().map(hdct -> {
            ChiTietSanPham ctsp = hdct.getChiTietSanPham();
            String tenSanPham = "";
            String hinhAnh = "";
            String tenMauSac = "";
            String tenKichThuoc = "";

            if (ctsp != null) {
                tenSanPham = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : "";
                if (ctsp.getAnhChiTietSanPhams() != null && !ctsp.getAnhChiTietSanPhams().isEmpty()) {
                    for (AnhChiTietSanPham img : ctsp.getAnhChiTietSanPhams()) {
                        if (Boolean.TRUE.equals(img.getHinhAnhDaiDien()) && !Boolean.TRUE.equals(img.getXoaMem()) && img.getDuongDanAnh() != null && !img.getDuongDanAnh().trim().isEmpty()) {
                            hinhAnh = img.getDuongDanAnh();
                            break;
                        }
                    }
                    if (hinhAnh.isEmpty()) {
                        for (AnhChiTietSanPham img : ctsp.getAnhChiTietSanPhams()) {
                            if (!Boolean.TRUE.equals(img.getXoaMem()) && img.getDuongDanAnh() != null && !img.getDuongDanAnh().trim().isEmpty()) {
                                hinhAnh = img.getDuongDanAnh();
                                break;
                            }
                        }
                    }
                }
                if (hinhAnh.isEmpty() && ctsp.getSanPham() != null && ctsp.getSanPham().getHinhAnh() != null && !ctsp.getSanPham().getHinhAnh().trim().isEmpty()) {
                    hinhAnh = ctsp.getSanPham().getHinhAnh();
                }
                tenMauSac = ctsp.getMauSac() != null ? ctsp.getMauSac().getTen() : "";
                tenKichThuoc = ctsp.getKichThuoc() != null ? ctsp.getKichThuoc().getTen() : "";
            }

            Integer phanTramGiam = null;
            if (ctsp != null && ctsp.getGiaBan() != null && hdct.getDonGia() != null && ctsp.getGiaBan().compareTo(hdct.getDonGia()) > 0) {
                BigDecimal giaGoc = ctsp.getGiaBan();
                BigDecimal giaBan = hdct.getDonGia();
                BigDecimal discount = giaGoc.subtract(giaBan);
                phanTramGiam = discount.multiply(BigDecimal.valueOf(100))
                        .divide(giaGoc, java.math.RoundingMode.HALF_UP).intValue();
            }

            return CustomerOrderResponse.OrderItemResponse.builder()
                    .id(hdct.getId())
                    .idChiTietSanPham(ctsp != null ? ctsp.getId() : null)
                    .idSanPham(ctsp != null && ctsp.getSanPham() != null ? ctsp.getSanPham().getId() : null)
                    .giaHienTai(ctsp != null ? ctsp.getGiaBan() : null)
                    .tenSanPham(tenSanPham)
                    .hinhAnh(hinhAnh)
                    .tenMauSac(tenMauSac)
                    .tenKichThuoc(tenKichThuoc)
                    .donGia(hdct.getDonGia())
                    .phanTramGiam(phanTramGiam)
                    .soLuong(hdct.getSoLuong())
                    .thanhTien(hdct.getDonGia().multiply(BigDecimal.valueOf(hdct.getSoLuong())))
                    .build();
        }).toList();

        // Lịch sử trạng thái (Truy vấn trực tiếp từ repository và khử trùng lặp)
        List<CustomerOrderResponse.OrderStatusHistory> lichSuList = new ArrayList<>();
        List<LichSuTrangThaiHoaDon> dbHistories = lichSuRepository.findAllByHoaDonOrderByNgayTaoDesc(hoaDon);
        if (dbHistories != null && !dbHistories.isEmpty()) {
            java.util.Set<String> seenKeys = new java.util.HashSet<>();
            lichSuList = dbHistories.stream()
                    .filter(ls -> ls.getTrangThaiMoi() != null && ls.getTrangThaiMoi() >= 0 && ls.getTrangThaiMoi() < OrderStatus.values().length)
                    .filter(ls -> {
                        String key = ls.getTrangThaiMoi() + "_" + (ls.getNgayTao() != null ? ls.getNgayTao() : "") + "_" + (ls.getGhiChu() != null ? ls.getGhiChu().trim() : "");
                        return seenKeys.add(key);
                    })
                    .map(ls -> CustomerOrderResponse.OrderStatusHistory.builder()
                            .trangThai(OrderStatus.values()[ls.getTrangThaiMoi()].name())
                            .trangThaiDisplay(CustomerOrderResponse.mapTrangThaiDisplay(OrderStatus.values()[ls.getTrangThaiMoi()].name()))
                            .thoiGian(ls.getNgayTao())
                            .ghiChu(ls.getGhiChu())
                            .build())
                    .toList();
        }

        // Tính tiền giảm
        BigDecimal tienGiam = BigDecimal.ZERO;
        if (hoaDon.getTongTien() != null && hoaDon.getTongTienSauGiam() != null && hoaDon.getPhiVanChuyen() != null) {
            tienGiam = hoaDon.getTongTien().add(hoaDon.getPhiVanChuyen()).subtract(hoaDon.getTongTienSauGiam());
            if (tienGiam.compareTo(BigDecimal.ZERO) < 0) tienGiam = BigDecimal.ZERO;
        }

        // Tên người nhận: ưu tiên giá trị đã lưu trên đơn, nếu trống thì lấy từ khách hàng
        String tenNguoiNhan = hoaDon.getTenNguoiNhan();
        if ((tenNguoiNhan == null || tenNguoiNhan.isBlank()) && hoaDon.getKhachHang() != null) {
            tenNguoiNhan = hoaDon.getKhachHang().getTen();
        }

        // Payment method
        String phuongThuc = payMethod;
        if (phuongThuc == null && hoaDon.getListsGiaoDichThanhToan() != null && !hoaDon.getListsGiaoDichThanhToan().isEmpty()) {
            GiaoDichThanhToan gd = hoaDon.getListsGiaoDichThanhToan().iterator().next();
            if (gd.getPhuongThucThanhToan() != null) {
                phuongThuc = gd.getPhuongThucThanhToan().getTen();
            } else {
                phuongThuc = gd.getLoaiGiaoDich();
            }
        }

        // Phân quyền thao tác theo trạng thái + phương thức thanh toán
        boolean choXacNhan = hoaDon.getTrangThai() == OrderStatus.CHO_XAC_NHAN;
        boolean laTienMat = isCashOrder(hoaDon) || PaymentConstants.isCashOrCod(payMethod);
        boolean daThanhToan = hoaDon.getListsGiaoDichThanhToan() != null && hoaDon.getListsGiaoDichThanhToan().stream()
                .anyMatch(gd -> gd.getTrangThai() == TrangThai.NGUNG_HOAT_DONG
                        && gd.getMaGiaoDichNgoai() != null && !gd.getMaGiaoDichNgoai().isBlank());
        // Sửa thông tin nhận hàng: chỉ được sửa 1 lần duy nhất khi đang chờ xác nhận
        boolean daSuaThongTin = hasUpdatedShippingInfo(hoaDon);
        boolean choPhepSuaThongTin = choXacNhan && !daSuaThongTin;
        boolean choPhepHuy = choXacNhan && !daThanhToan;
        // Đơn còn chờ xác nhận, CHƯA thanh toán thành công và KHÔNG phải COD -> cho thanh toán lại
        boolean choPhepThanhToanLai = choXacNhan && !daThanhToan && !laTienMat;

        BigDecimal tienHoanTraTruoc = Boolean.FALSE.equals(hoaDon.getDaHoanPhi()) && hoaDon.getPhiHoanHang() != null && hoaDon.getPhiHoanHang().compareTo(BigDecimal.ZERO) > 0
                ? hoaDon.getPhiHoanHang()
                : null;

        return CustomerOrderResponse.builder()
                .id(hoaDon.getId())
                .maHoaDon(hoaDon.getMaHoaDon())
                .laTienMat(laTienMat)
                .daThanhToan(daThanhToan)
                .daSuaThongTin(daSuaThongTin)
                .choPhepSuaThongTin(choPhepSuaThongTin)
                .choPhepSuaSanPham(choXacNhan)
                .choPhepHuy(choPhepHuy)
                .choPhepThanhToanLai(choPhepThanhToanLai)
                .tienHoanTraTruoc(tienHoanTraTruoc)
                .trangThai(hoaDon.getTrangThai() != null ? hoaDon.getTrangThai().name() : "")
                .trangThaiDisplay(hoaDon.getTrangThai() != null ? CustomerOrderResponse.mapTrangThaiDisplay(hoaDon.getTrangThai().name()) : "")
                .tongTien(hoaDon.getTongTien())
                .phiVanChuyen(hoaDon.getPhiVanChuyen())
                .tongTienSauGiam(hoaDon.getTongTienSauGiam())
                .tienGiam(tienGiam)
                .diaChiNguoiNhan(hoaDon.getDiaChiNguoiNhan())
                .soDienThoaiNguoiNhan(hoaDon.getSoDienThoaiNguoiNhan())
                .tenNguoiNhan(tenNguoiNhan)
                .ghiChu(hoaDon.getGhiChu())
                .loaiDon(hoaDon.getLoaiDon())
                .orderType(hoaDon.getOrderType() != null ? hoaDon.getOrderType() : OrderType.ONLINE)
                .deliveryMethod(hoaDon.getDeliveryMethod() != null
                        ? hoaDon.getDeliveryMethod()
                        : DeliveryMethod.SHIPPING)
                .phuongThucThanhToan(phuongThuc)
                .ngayTao(hoaDon.getNgayTao())
                .ngayCapNhat(hoaDon.getNgayCapNhat())
                .ngayDuKienNhan(hoaDon.getNgayDuKienNhan())
                .tenVoucher(hoaDon.getPhieuGiamGia() != null ? hoaDon.getPhieuGiamGia().getTen() : null)
                .maVoucher(hoaDon.getPhieuGiamGia() != null ? hoaDon.getPhieuGiamGia().getMa() : null)
                .items(itemResponses)
                .lichSuTrangThai(lichSuList)
                .build();
    }

    @Override
    public com.example.be.core.customer.order.model.response.CustomerOrderStatsResponse getMyOrderStats(String username) {
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy khách hàng"));

        List<HoaDon> allOrders = hoaDonRepository.findByKhachHangId(khachHang.getId());

        // Chỉ đếm đơn hàng ONLINE (giống logic filter trong getMyOrders)
        List<HoaDon> onlineOrders = allOrders.stream()
                .filter(hd -> hd.getOrderType() == OrderType.ONLINE
                        || (hd.getOrderType() == null && hd.getNhanVien() == null
                                && OrderType.ONLINE.name().equalsIgnoreCase(hd.getLoaiDon())))
                .toList();

        long total = onlineOrders.size();
        long completed = onlineOrders.stream().filter(o -> o.getTrangThai() != null && o.getTrangThai() == OrderStatus.HOAN_THANH).count();
        long cancelled = onlineOrders.stream().filter(o -> o.getTrangThai() != null && o.getTrangThai() == OrderStatus.DA_HUY).count();
        long delivering = onlineOrders.stream().filter(o -> o.getTrangThai() != null && o.getTrangThai() == OrderStatus.DANG_GIAO).count();

        return com.example.be.core.customer.order.model.response.CustomerOrderStatsResponse.builder()
                .total(total)
                .completed(completed)
                .cancelled(cancelled)
                .delivering(delivering)
                .build();
    }

    private String generateSecureGuestPassword() {
        byte[] randomBytes = new byte[32];
        new java.security.SecureRandom().nextBytes(randomBytes);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }

    private static final BigDecimal MAX_SHIPPING_FEE = BigDecimal.valueOf(200_000);

    /**
     * Server-side shipping fee calculation:
     * - Orders >= FREE_SHIP_THRESHOLD (500,000 VND) are free-ship (0 VND).
     * - Orders below threshold stay bounded in [PHI_VAN_CHUYEN (30,000), MAX_SHIPPING_FEE (200,000)].
     */
    private BigDecimal calculateServerShippingFee(BigDecimal orderSubtotal, BigDecimal clientShippingFee) {
        if (orderSubtotal != null && orderSubtotal.compareTo(FREE_SHIP_THRESHOLD) >= 0) {
            return BigDecimal.ZERO;
        }
        if (clientShippingFee != null && clientShippingFee.compareTo(PHI_VAN_CHUYEN) > 0) {
            return clientShippingFee.min(MAX_SHIPPING_FEE);
        }
        return PHI_VAN_CHUYEN;
    }
}
