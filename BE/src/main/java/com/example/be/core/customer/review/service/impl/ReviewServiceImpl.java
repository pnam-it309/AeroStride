package com.example.be.core.customer.review.service.impl;

import com.example.be.core.admin.danhgia.service.ReviewConfigService;
import com.example.be.core.customer.review.model.request.ReviewRequest;
import com.example.be.core.customer.review.model.response.CustomerReviewResponse;
import com.example.be.core.customer.review.service.ReviewService;
import com.example.be.entity.DanhGiaSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.KhachHang;
import com.example.be.entity.SanPham;
import com.example.be.repository.DanhGiaSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.SanPhamRepository;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.be.utils.SecurityUtils;
import java.util.Optional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.example.be.repository.ChiTietSanPhamRepository;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

    private final DanhGiaSanPhamRepository danhGiaSanPhamRepository;
    private final HoaDonRepository hoaDonRepository;
    private final SanPhamRepository sanPhamRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final KhachHangRepository khachHangRepository;
    private final ReviewConfigService reviewConfigService;

    @Override
    @Transactional
    public CustomerReviewResponse submitReview(ReviewRequest request) {
        HoaDon hoaDon = null;
        if (request.getIdHoaDon() != null && !request.getIdHoaDon().isBlank()) {
            hoaDon = hoaDonRepository.findById(request.getIdHoaDon()).orElse(null);
        }

        SanPham sanPham = null;
        if (request.getIdSanPham() != null && !request.getIdSanPham().isBlank()) {
            sanPham = sanPhamRepository.findById(request.getIdSanPham()).orElse(null);
            if (sanPham == null) {
                var ctsp = chiTietSanPhamRepository.findById(request.getIdSanPham()).orElse(null);
                if (ctsp != null) {
                    sanPham = ctsp.getSanPham();
                }
            }
        }

        // Fallback: Nếu không tìm thấy sản phẩm trực tiếp nhưng có idHoaDon, lấy sản phẩm từ chi tiết hóa đơn
        if (sanPham == null && hoaDon != null && hoaDon.getListsHoaDonChiTiet() != null && !hoaDon.getListsHoaDonChiTiet().isEmpty()) {
            com.example.be.entity.HoaDonChiTiet firstHdct = hoaDon.getListsHoaDonChiTiet().iterator().next();
            sanPham = (firstHdct != null && firstHdct.getChiTietSanPham() != null)
                    ? firstHdct.getChiTietSanPham().getSanPham()
                    : null;
        }

        if (sanPham == null) {
            throw new BusinessException("Không tìm thấy sản phẩm cần đánh giá.", HttpStatus.NOT_FOUND);
        }

        // Luôn xác định khách hàng từ Security Context để chống giả mạo idKhachHang (IDOR)
        String userIdentifier = SecurityUtils.getCurrentUserEmail()
                .orElseThrow(() -> new BusinessException("Vui lòng đăng nhập để gửi đánh giá.", HttpStatus.UNAUTHORIZED));
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa(
                userIdentifier, userIdentifier, userIdentifier, userIdentifier
        ).orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));

        if (request.getIdKhachHang() != null && !request.getIdKhachHang().isBlank()
                && !request.getIdKhachHang().equals(khachHang.getId())) {
            throw new BusinessException("Bạn không có quyền gửi đánh giá thay cho khách hàng khác.", HttpStatus.FORBIDDEN);
        }

        if (hoaDon != null && (hoaDon.getKhachHang() == null || !hoaDon.getKhachHang().getId().equals(khachHang.getId()))) {
            throw new BusinessException("Bạn không có quyền đánh giá đơn hàng này.", HttpStatus.FORBIDDEN);
        }

        // Kiểm tra tính hợp lệ của đánh giá và trạng thái tự động duyệt
        boolean isAppropriate = reviewConfigService.isReviewContentAppropriate(request.getNoiDung(), request.getDiemDanhGia());
        DanhGiaSanPham.TrangThaiDanhGia status;

        if (reviewConfigService.isAutoApproveEnabled()) {
            if (isAppropriate) {
                status = DanhGiaSanPham.TrangThaiDanhGia.APPROVED;
            } else {
                // Chứa từ ngữ nhạy cảm / spam -> Từ chối tự động
                status = DanhGiaSanPham.TrangThaiDanhGia.REJECTED;
            }
        } else {
            // Khi tắt tự động duyệt: nếu hợp lệ thì chờ duyệt (PENDING), không hợp lệ thì REJECTED
            status = isAppropriate ? DanhGiaSanPham.TrangThaiDanhGia.PENDING : DanhGiaSanPham.TrangThaiDanhGia.REJECTED;
        }

        DanhGiaSanPham review = DanhGiaSanPham.builder()
                .hoaDon(hoaDon)
                .sanPham(sanPham)
                .khachHang(khachHang)
                .diemDanhGia(request.getDiemDanhGia() != null ? request.getDiemDanhGia() : 5)
                .noiDung(request.getNoiDung())
                .hinhAnh(request.getHinhAnh())
                .video(request.getVideo())
                .trangThai(status)
                .build();
        review.setNgayTao(System.currentTimeMillis());

        DanhGiaSanPham saved = danhGiaSanPhamRepository.save(review);
        log.info("Saved review id={}, product={}, status={}", saved.getId(), sanPham.getTen(), status);
        return new CustomerReviewResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerReviewResponse> getReviewsByProduct(String idSanPham, Pageable pageable) {
        // Trả về đánh giá của sản phẩm (chỉ lấy APPROVED cho giao diện khách hàng)
        Page<DanhGiaSanPham> reviews = danhGiaSanPhamRepository.findBySanPham_IdAndTrangThai(
                idSanPham,
                DanhGiaSanPham.TrangThaiDanhGia.APPROVED,
                pageable
        );
        return reviews.map(CustomerReviewResponse::new);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean checkEligibility(String idHoaDon, String idSanPham, String idKhachHang) {
        Optional<String> currentUser = SecurityUtils.getCurrentUserEmail();
        if (currentUser.isEmpty()) {
            return false;
        }
        String userIdentifier = currentUser.get();
        KhachHang authenticatedKh = khachHangRepository.findByTenTaiKhoanOrEmailOrSdtOrMa(
                userIdentifier, userIdentifier, userIdentifier, userIdentifier
        ).orElse(null);
        if (authenticatedKh == null) {
            return false;
        }
        if (idKhachHang != null && !idKhachHang.isBlank() && !authenticatedKh.getId().equals(idKhachHang)) {
            return false;
        }
        String effectiveKhId = authenticatedKh.getId();

        if (danhGiaSanPhamRepository.existsByHoaDon_IdAndSanPham_Id(idHoaDon, idSanPham)) {
            return false;
        }

        HoaDon hoaDon = hoaDonRepository.findById(idHoaDon).orElse(null);
        if (hoaDon == null || hoaDon.getTrangThai() != OrderStatus.HOAN_THANH) {
            return false;
        }

        if (hoaDon.getKhachHang() == null || !hoaDon.getKhachHang().getId().equals(effectiveKhId)) {
            return false;
        }

        Long completionTime = hoaDon.getNgayCapNhat() != null ? hoaDon.getNgayCapNhat() : hoaDon.getNgayTao();
        if (completionTime != null) {
            long daysSinceCompletion = ChronoUnit.DAYS.between(Instant.ofEpochMilli(completionTime), Instant.now());
            return daysSinceCompletion <= 30;
        }

        return true;
    }
}
