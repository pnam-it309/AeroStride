package com.example.be.core.customer.profile.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.profile.model.response.CustomerProfileResponse;
import com.example.be.entity.DiaChi;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.repository.DiaChiRepository;
import com.example.be.repository.KhachHangRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CUSTOMER_PROFILE)
@RequiredArgsConstructor
public class CustomerProfileController {

    private final KhachHangRepository khachHangRepository;
    private final DiaChiRepository diaChiRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/me")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getMyProfile(Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        CustomerProfileResponse.CustomerProfileResponseBuilder builder = CustomerProfileResponse.builder()
                .id(khachHang.getId())
                .tenTaiKhoan(khachHang.getTenTaiKhoan())
                .email(khachHang.getEmail())
                .ten(khachHang.getTen())
                .sdt(khachHang.getSdt())
                .ngaySinh(khachHang.getNgaySinh())
                .gioiTinh(khachHang.getGioiTinh())
                .hinhAnh(khachHang.getHinhAnh());

        java.util.List<DiaChi> diaChis = diaChiRepository.findByKhachHangId(khachHang.getId());

        Optional<DiaChi> defaultDiaChi = diaChis.stream()
                .filter(dc -> Boolean.TRUE.equals(dc.getLaMacDinh()))
                .findFirst();

        if (defaultDiaChi.isEmpty() && !diaChis.isEmpty()) {
            defaultDiaChi = Optional.of(diaChis.get(0));
        }

        if (defaultDiaChi.isPresent()) {
            DiaChi dc = defaultDiaChi.get();
            builder.diaChiChiTiet(dc.getDiaChiChiTiet())
                   .phuongXa(dc.getPhuongXa())
                   .quanHuyen(dc.getThanhPho())
                   .tinhThanh(dc.getTinh());

            if (dc.getTenNguoiNhan() != null) {
                builder.ten(dc.getTenNguoiNhan());
            }
            if (dc.getSdtNguoiNhan() != null) {
                builder.sdt(dc.getSdtNguoiNhan());
            }
        }

        return ResponseEntity.ok(ApiResponse.success(builder.build()));
    }

    @PutMapping("/update")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<String>> updateProfile(
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody com.example.be.core.customer.profile.model.request.CustomerUpdateProfileRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        khachHang.setTen(request.getTen());
        khachHang.setSdt(request.getSdt());
        if (request.getNgaySinh() != null) {
            khachHang.setNgaySinh(request.getNgaySinh());
        }
        if (request.getGioiTinh() != null) {
            khachHang.setGioiTinh(request.getGioiTinh());
        }
        if (request.getHinhAnh() != null && !request.getHinhAnh().isEmpty()) {
            khachHang.setHinhAnh(request.getHinhAnh());
        }

        if (request.getTinh() != null || request.getThanhPho() != null || request.getPhuongXa() != null || request.getDiaChiChiTiet() != null) {
            java.util.List<DiaChi> diaChis = diaChiRepository.findByKhachHangId(khachHang.getId());
            Optional<DiaChi> defaultDiaChi = diaChis.stream().filter(dc -> Boolean.TRUE.equals(dc.getLaMacDinh())).findFirst();
            if (defaultDiaChi.isEmpty() && !diaChis.isEmpty()) {
                defaultDiaChi = Optional.of(diaChis.get(0));
            }
            DiaChi dc = defaultDiaChi.orElseGet(() -> DiaChi.builder()
                        .maDiaChi("DC" + System.currentTimeMillis())
                        .khachHang(khachHang)
                        .laMacDinh(true)
                        .build());
            dc.setTenNguoiNhan(khachHang.getTen());
            dc.setSdtNguoiNhan(khachHang.getSdt());
            if (request.getTinh() != null) dc.setTinh(request.getTinh());
            if (request.getThanhPho() != null) dc.setThanhPho(request.getThanhPho());
            if (request.getPhuongXa() != null) dc.setPhuongXa(request.getPhuongXa());
            if (request.getDiaChiChiTiet() != null) dc.setDiaChiChiTiet(request.getDiaChiChiTiet());
            DiaChi saved = diaChiRepository.save(dc);
            khachHang.setDiaChi(saved);
        }

        khachHangRepository.save(khachHang);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật hồ sơ thành công"));
    }

    @PutMapping("/change-password")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<String>> changePassword(
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody com.example.be.core.customer.profile.model.request.CustomerChangePasswordRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        if (!passwordEncoder.matches(request.getMatKhauCu(), khachHang.getMatKhau())) {
            throw new RuntimeException("Mật khẩu cũ không chính xác");
        }

        if (!request.getMatKhauMoi().equals(request.getXacNhanMatKhau())) {
            throw new RuntimeException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }

        khachHang.setMatKhau(passwordEncoder.encode(request.getMatKhauMoi()));
        khachHangRepository.save(khachHang);
        return ResponseEntity.ok(ApiResponse.success("Đổi mật khẩu thành công"));
    }

    @GetMapping("/addresses")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<java.util.List<DiaChi>>> getMyAddresses(Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        java.util.List<DiaChi> diaChis = diaChiRepository.findByKhachHangId(khachHang.getId());
        return ResponseEntity.ok(ApiResponse.success(diaChis));
    }

    @PostMapping("/addresses")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<DiaChi>> addAddress(
            @RequestBody com.example.be.core.customer.profile.model.request.CustomerAddressRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        java.util.List<DiaChi> existingList = diaChiRepository.findByKhachHangId(khachHang.getId());
        boolean makeDefault = Boolean.TRUE.equals(request.getLaMacDinh()) || existingList.isEmpty();

        if (makeDefault) {
            existingList.forEach(dc -> {
                dc.setLaMacDinh(false);
                diaChiRepository.save(dc);
            });
        }

        DiaChi newAddress = DiaChi.builder()
                .maDiaChi("DC" + System.currentTimeMillis())
                .tenNguoiNhan(request.getTenNguoiNhan())
                .sdtNguoiNhan(request.getSdtNguoiNhan())
                .tinh(request.getTinh())
                .thanhPho(request.getThanhPho())
                .phuongXa(request.getPhuongXa())
                .diaChiChiTiet(request.getDiaChiChiTiet())
                .khachHang(khachHang)
                .laMacDinh(makeDefault)
                .build();

        DiaChi saved = diaChiRepository.save(newAddress);

        if (makeDefault) {
            khachHang.setDiaChi(saved);
            khachHangRepository.save(khachHang);
        }

        return ResponseEntity.ok(ApiResponse.success(saved));
    }

    @PutMapping("/addresses/{id}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<DiaChi>> updateAddress(
            @PathVariable String id,
            @RequestBody com.example.be.core.customer.profile.model.request.CustomerAddressRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        DiaChi address = diaChiRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy địa chỉ"));
        if (address.getKhachHang() == null || !address.getKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Bạn không có quyền chỉnh sửa địa chỉ này");
        }

        if (request.getTenNguoiNhan() != null) address.setTenNguoiNhan(request.getTenNguoiNhan());
        if (request.getSdtNguoiNhan() != null) address.setSdtNguoiNhan(request.getSdtNguoiNhan());
        if (request.getTinh() != null) address.setTinh(request.getTinh());
        if (request.getThanhPho() != null) address.setThanhPho(request.getThanhPho());
        if (request.getPhuongXa() != null) address.setPhuongXa(request.getPhuongXa());
        if (request.getDiaChiChiTiet() != null) address.setDiaChiChiTiet(request.getDiaChiChiTiet());

        if (Boolean.TRUE.equals(request.getLaMacDinh())) {
            java.util.List<DiaChi> all = diaChiRepository.findByKhachHangId(khachHang.getId());
            for (DiaChi dc : all) {
                dc.setLaMacDinh(dc.getId().equals(id));
                diaChiRepository.save(dc);
            }
            khachHang.setDiaChi(address);
            khachHangRepository.save(khachHang);
        }

        DiaChi saved = diaChiRepository.save(address);
        return ResponseEntity.ok(ApiResponse.success(saved, "Cập nhật địa chỉ thành công"));
    }

    @DeleteMapping("/addresses/{id}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable String id,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        DiaChi address = diaChiRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy địa chỉ"));
        if (address.getKhachHang() == null || !address.getKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Bạn không có quyền xóa địa chỉ này");
        }

        boolean wasDefault = Boolean.TRUE.equals(address.getLaMacDinh())
                || (khachHang.getDiaChi() != null && khachHang.getDiaChi().getId().equals(id));

        if (khachHang.getDiaChi() != null && khachHang.getDiaChi().getId().equals(id)) {
            khachHang.setDiaChi(null);
            khachHangRepository.save(khachHang);
        }

        diaChiRepository.delete(address);

        if (wasDefault) {
            java.util.List<DiaChi> remaining = diaChiRepository.findByKhachHangId(khachHang.getId());
            if (!remaining.isEmpty()) {
                DiaChi nextDefault = remaining.get(0);
                nextDefault.setLaMacDinh(true);
                diaChiRepository.save(nextDefault);
                khachHang.setDiaChi(nextDefault);
                khachHangRepository.save(khachHang);
            }
        }

        return ResponseEntity.ok(ApiResponse.success(null, "Xóa địa chỉ thành công"));
    }

    @PatchMapping("/addresses/{id}/default")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    @Transactional
    public ResponseEntity<ApiResponse<DiaChi>> setDefaultAddress(
            @PathVariable String id,
            Authentication authentication) {
        String username = authentication.getName();
        KhachHang khachHang = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin khách hàng"));

        DiaChi target = diaChiRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy địa chỉ"));
        if (target.getKhachHang() == null || !target.getKhachHang().getId().equals(khachHang.getId())) {
            throw new RuntimeException("Bạn không có quyền cập nhật địa chỉ này");
        }

        java.util.List<DiaChi> all = diaChiRepository.findByKhachHangId(khachHang.getId());
        for (DiaChi dc : all) {
            dc.setLaMacDinh(dc.getId().equals(id));
            diaChiRepository.save(dc);
        }
        khachHang.setDiaChi(target);
        khachHangRepository.save(khachHang);

        return ResponseEntity.ok(ApiResponse.success(target, "Đã đặt làm địa chỉ mặc định"));
    }
}

