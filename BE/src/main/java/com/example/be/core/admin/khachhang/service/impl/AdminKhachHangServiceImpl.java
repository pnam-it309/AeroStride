package com.example.be.core.admin.khachhang.service.impl;

import com.example.be.core.admin.khachhang.model.request.AdminKhachHangRequest;
import com.example.be.core.admin.khachhang.model.response.AdminKhachHangResponse;
import com.example.be.core.admin.khachhang.repository.AdminKhachHangRepository;
import com.example.be.core.admin.khachhang.service.AdminDiaChiService;
import com.example.be.core.admin.khachhang.service.AdminKhachHangService;
import com.example.be.core.notification.EmailService;
import com.example.be.entity.DiaChi;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.MessageConstants;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.exceptions.DuplicateResourceException;
import com.example.be.infrastructure.exceptions.ResourceNotFoundException;
import com.example.be.repository.DiaChiRepository;
import com.example.be.utils.AccountUtils;
import com.example.be.utils.CodeUtils;
import com.example.be.utils.ExcelUtils;
import com.example.be.utils.SearchUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminKhachHangServiceImpl implements AdminKhachHangService {

    private final AdminKhachHangRepository adminKhachHangRepository;
    private final DiaChiRepository diaChiRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminDiaChiService adminDiaChiService;
    private final EmailService emailService;

    // ── HIỂN THỊ (không phân trang) ───────────────────────────────────────
    @Override
    public List<AdminKhachHangResponse> hienThi() {
        return adminKhachHangRepository.hienThi();
    }

    // ── TÌM KIẾM / LỌC / PHÂN TRANG — gộp 1 method ──────────────────────
    @Override
    public Page<AdminKhachHangResponse> search(AdminKhachHangRequest request) {
        return SearchUtils.execute(request, pageable ->
            adminKhachHangRepository.filterAll(
                request,
                pageable
            )
        );
    }

    // ── DETAIL ────────────────────────────────────────────────────────────
    @Override
    public AdminKhachHangResponse detail(String id) {
        AdminKhachHangResponse response = adminKhachHangRepository.detail(id);
        if (response == null) {
            throw new ResourceNotFoundException(MessageConstants.KHACH_HANG_NOT_FOUND + id);
        }
        response.setAddresses(adminDiaChiService.getByKhachHangId(id));
        return response;
    }

    // ── CREATE ────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public AdminKhachHangResponse add(AdminKhachHangRequest request) {
        if (request.getMa() != null && !request.getMa().trim().isEmpty()) {
            if (adminKhachHangRepository.existsByMa(request.getMa())) {
                throw new DuplicateResourceException(MessageConstants.KHACH_HANG_MA_EXISTS);
            }
        }
        if (request.getSdt() != null && !request.getSdt().trim().isEmpty()) {
            if (adminKhachHangRepository.existsBySdt(request.getSdt().trim())) {
                throw new DuplicateResourceException("Số điện thoại đã tồn tại trên hệ thống");
            }
        }
        String inputEmail = request.getEmail() != null ? request.getEmail().trim() : "";
        if (!inputEmail.isEmpty() && !inputEmail.endsWith("@aerostride.me") && !inputEmail.endsWith("@aerostride.vn")) {
            if (adminKhachHangRepository.existsByEmail(inputEmail)) {
                throw new DuplicateResourceException(MessageConstants.KHACH_HANG_EMAIL_EXISTS);
            }
        } else {
            String phoneClean = request.getSdt() != null ? request.getSdt().replaceAll("\\D", "") : "";
            if (phoneClean.isEmpty()) {
                phoneClean = java.util.UUID.randomUUID().toString().substring(0, 8);
            }
            String baseEmail = "khach_" + phoneClean;
            String generatedEmail = baseEmail + "@aerostride.me";
            int count = 1;
            while (adminKhachHangRepository.existsByEmail(generatedEmail)) {
                generatedEmail = baseEmail + "_" + count++ + "@aerostride.me";
            }
            request.setEmail(generatedEmail);
        }

        // Validate độ tuổi (nếu có ngày sinh)
        if (request.getNgaySinh() != null) {
            LocalDate today = LocalDate.now();
            if (request.getNgaySinh().isAfter(today)) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Ngày sinh không thể là ngày trong tương lai.");
            }
            if (request.getNgaySinh().isAfter(today.minusYears(16))) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Khách hàng phải từ 16 tuổi trở lên.");
            }
            if (request.getNgaySinh().isBefore(today.minusYears(100))) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Ngày sinh không hợp lệ (không quá 100 tuổi).");
            }
        }

        if (request.getGioiTinh() == null) {
            request.setGioiTinh(true);
        }

        KhachHang kh = toEntity(request);

        if (kh.getMa() == null || kh.getMa().trim().isEmpty()) {
            List<String> existingMas = adminKhachHangRepository.findAllProjectedBy().stream()
                    .map(AdminKhachHangRepository.MaOnly::getMa)
                    .toList();
            kh.setMa(CodeUtils.generateSequential("KH", existingMas));
        }

        // Luôn tự sinh tenTaiKhoan và matKhau tạm
        String tenTaiKhoan;
        do {
            tenTaiKhoan = AccountUtils.taoTenTaiKhoanUuid();
        } while (adminKhachHangRepository.existsByTenTaiKhoan(tenTaiKhoan));

        String matKhauTam = AccountUtils.taoMatKhauNgauNhien(10);

        kh.setTenTaiKhoan(tenTaiKhoan);
        kh.setMatKhau(passwordEncoder.encode(matKhauTam));
        kh.setTrangThai(TrangThai.DANG_HOAT_DONG);

        adminKhachHangRepository.save(kh);

        // Xử lý địa chỉ
        DiaChi dc = resolveAddress(request, kh);
        if (dc != null) {
            kh.setDiaChi(dc);
            adminKhachHangRepository.save(kh);
        }

        if (request.getEmail() != null && request.getEmail().contains("@")
                && !request.getEmail().endsWith("@aerostride.me")
                && !request.getEmail().endsWith("@aerostride.vn")) {
            try {
                emailService.guiEmailTaiKhoanKhachHang(
                        request.getEmail(), request.getTen(), tenTaiKhoan, matKhauTam
                );
            } catch (Exception e) {
                log.warn("Không thể gửi email cho khách hàng: {}", e.getMessage());
            }
        }

        return this.detail(kh.getId());
    }

    // ── UPDATE ────────────────────────────────────────────────────────────
    @Override
    @Transactional
    public AdminKhachHangResponse update(String id, AdminKhachHangRequest req) {
        KhachHang kh = adminKhachHangRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(MessageConstants.KHACH_HANG_NOT_FOUND + id));

        if (adminKhachHangRepository.existsByMaAndIdNot(req.getMa(), id)) {
            throw new DuplicateResourceException(MessageConstants.DUPLICATE_MA);
        }
        if (req.getSdt() != null && !req.getSdt().trim().isEmpty() && adminKhachHangRepository.existsBySdtAndIdNot(req.getSdt().trim(), id)) {
            throw new DuplicateResourceException("Số điện thoại đã tồn tại trên hệ thống");
        }
        if (adminKhachHangRepository.existsByEmailAndIdNot(req.getEmail(), id)) {
            throw new DuplicateResourceException(MessageConstants.DUPLICATE_EMAIL);
        }
        if (adminKhachHangRepository.existsByTenTaiKhoanAndIdNot(req.getTenTaiKhoan(), id)) {
            throw new DuplicateResourceException(MessageConstants.DUPLICATE_USERNAME);
        }

        // Validate độ tuổi (nếu có ngày sinh)
        if (req.getNgaySinh() != null) {
            LocalDate today = LocalDate.now();
            if (req.getNgaySinh().isAfter(today)) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Ngày sinh không thể là ngày trong tương lai.");
            }
            if (req.getNgaySinh().isAfter(today.minusYears(16))) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Khách hàng phải từ 16 tuổi trở lên.");
            }
            if (req.getNgaySinh().isBefore(today.minusYears(100))) {
                throw new com.example.be.infrastructure.exceptions.ValidationException("Ngày sinh không hợp lệ (không quá 100 tuổi).");
            }
        }

        applyEntityFields(kh, req);

        if (req.getMatKhau() != null && !req.getMatKhau().isBlank()) {
            kh.setMatKhau(passwordEncoder.encode(req.getMatKhau()));
        }

        adminKhachHangRepository.save(kh);

        if (req.getIdDiaChi() != null) {
            DiaChi dc = diaChiRepository.findById(req.getIdDiaChi())
                    .orElseThrow(() -> new ResourceNotFoundException(MessageConstants.DIA_CHI_NOT_FOUND));
            dc.setKhachHang(kh);
            dc.setLaMacDinh(true);
            diaChiRepository.save(dc);

            // Sync default address field
            kh.setDiaChi(dc);
            adminKhachHangRepository.save(kh);
        }

        return adminKhachHangRepository.detail(kh.getId());
    }

    // ── ĐỔI TRẠNG THÁI ───────────────────────────────────────────────────
    @Override
    @Transactional
    public void doiTrangThai(String id, TrangThai trangThai) {
        KhachHang kh = adminKhachHangRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(MessageConstants.KHACH_HANG_NOT_FOUND + id));
        kh.setTrangThai(trangThai);
        adminKhachHangRepository.saveAndFlush(kh);
    }

    // ── DELETE (soft) ─────────────────────────────────────────────────────
    @Override
    @Transactional
    public void delete(String id) {
        KhachHang kh = adminKhachHangRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(MessageConstants.KHACH_HANG_NOT_FOUND + id));
        kh.setTrangThai(TrangThai.NGUNG_HOAT_DONG);
        adminKhachHangRepository.save(kh);
    }

    // ── EXPORT EXCEL ──────────────────────────────────────────────────────
    @Override
    public byte[] exportExcel() {
        List<AdminKhachHangResponse> data = adminKhachHangRepository.hienThi();
        String[] headers = {"STT", "Mã", "Tên", "Email", "SĐT", "Ngày sinh", "Giới tính", "Trạng thái"};
        try {
            return ExcelUtils.exportToExcel("Danh sách khách hàng", headers, data, item -> new Object[]{
                    data.indexOf(item) + 1,
                    item.getMa(),
                    item.getTen(),
                    item.getEmail(),
                    item.getSdt(),
                    item.getNgaySinh(),
                    item.getGioiTinh(),
                    item.getTrangThai() == TrangThai.DANG_HOAT_DONG ? "Đang hoạt động" : "Ngừng hoạt động"
            });
        } catch (IOException e) {
            throw new com.example.be.infrastructure.exceptions.SystemException(
                    MessageConstants.EXCEL_EXPORT_ERROR + e.getMessage());
        }
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────────────

    /** Maps request fields to a new KhachHang entity. */
    private KhachHang toEntity(AdminKhachHangRequest req) {
        KhachHang kh = new KhachHang();
        applyEntityFields(kh, req);
        return kh;
    }

    /** Applies mutable fields from request onto an existing entity (create + update). */
    private void applyEntityFields(KhachHang kh, AdminKhachHangRequest req) {
        if (req.getMa() != null && !req.getMa().isBlank()) {
            kh.setMa(req.getMa().trim());
        }
        if (req.getTen() != null) {
            kh.setTen(req.getTen().trim().replaceAll("\\s+", " "));
        }
        if (req.getEmail() != null) {
            kh.setEmail(req.getEmail().trim());
        }
        if (req.getTenTaiKhoan() != null && !req.getTenTaiKhoan().isBlank()) {
            kh.setTenTaiKhoan(req.getTenTaiKhoan().trim());
        }
        kh.setGioiTinh(req.getGioiTinh());
        if (req.getSdt() != null) {
            kh.setSdt(req.getSdt().trim());
        }
        kh.setNgaySinh(req.getNgaySinh());
        if (req.getHinhAnh() != null) {
            kh.setHinhAnh(req.getHinhAnh().trim());
        }
        if (req.getGhiChu() != null) {
            kh.setGhiChu(req.getGhiChu().trim());
        }
    }

    /**
     * Resolves and persists the address for a newly created KhachHang.
     * Returns the saved DiaChi or null if no address data provided.
     */
    private DiaChi resolveAddress(AdminKhachHangRequest request, KhachHang kh) {
        if (request.getTinh() != null && !request.getTinh().trim().isEmpty()) {
            DiaChi dc = new DiaChi();
            dc.setTinh(request.getTinh().trim());
            dc.setThanhPho(request.getThanhPho() != null ? request.getThanhPho().trim() : null);
            dc.setPhuongXa(request.getPhuongXa() != null ? request.getPhuongXa().trim() : null);
            dc.setDiaChiChiTiet(request.getDiaChiChiTiet() != null ? request.getDiaChiChiTiet().trim().replaceAll("\\s+", " ") : null);
            dc.setTenNguoiNhan(kh.getTen());
            dc.setSdtNguoiNhan(kh.getSdt());
            dc.setKhachHang(kh);
            dc.setLaMacDinh(true);
            return diaChiRepository.save(dc);
        }
        if (request.getIdDiaChi() != null) {
            DiaChi dc = diaChiRepository.findById(request.getIdDiaChi())
                    .orElseThrow(() -> new ResourceNotFoundException(MessageConstants.DIA_CHI_NOT_FOUND));
            dc.setKhachHang(kh);
            dc.setLaMacDinh(true);
            return diaChiRepository.save(dc);
        }
        return null;
    }
}
