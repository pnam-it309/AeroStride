package com.example.be.core.customer.profile.service.impl;

import com.example.be.core.customer.profile.model.request.CustomerAddressRequest;
import com.example.be.core.customer.profile.model.request.CustomerChangePasswordRequest;
import com.example.be.core.customer.profile.model.request.CustomerUpdateProfileRequest;
import com.example.be.core.customer.profile.model.response.CustomerProfileResponse;
import com.example.be.core.customer.profile.service.CustomerProfileService;
import com.example.be.entity.DiaChi;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.DiaChiRepository;
import com.example.be.repository.KhachHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerProfileServiceImpl implements CustomerProfileService {

    private final KhachHangRepository khachHangRepository;
    private final DiaChiRepository diaChiRepository;
    private final PasswordEncoder passwordEncoder;

    private KhachHang requireCustomer(String username) {
        return khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng", HttpStatus.NOT_FOUND));
    }

    private DiaChi requireOwnedAddress(String id, KhachHang khachHang) {
        DiaChi address = diaChiRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy địa chỉ", HttpStatus.NOT_FOUND));
        if (address.getKhachHang() == null || !address.getKhachHang().getId().equals(khachHang.getId())) {
            throw new BusinessException("Bạn không có quyền thao tác địa chỉ này", HttpStatus.FORBIDDEN);
        }
        return address;
    }

    @Override
    public CustomerProfileResponse getMyProfile(String username) {
        KhachHang khachHang = requireCustomer(username);

        CustomerProfileResponse.CustomerProfileResponseBuilder builder = CustomerProfileResponse.builder()
                .id(khachHang.getId())
                .tenTaiKhoan(khachHang.getTenTaiKhoan())
                .email(khachHang.getEmail())
                .ten(khachHang.getTen())
                .sdt(khachHang.getSdt())
                .ngaySinh(khachHang.getNgaySinh())
                .gioiTinh(khachHang.getGioiTinh())
                .hinhAnh(khachHang.getHinhAnh());

        List<DiaChi> diaChis = diaChiRepository.findByKhachHangId(khachHang.getId());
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

        return builder.build();
    }

    @Override
    @Transactional
    public void updateProfile(String username, CustomerUpdateProfileRequest request) {
        KhachHang khachHang = requireCustomer(username);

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
            List<DiaChi> diaChis = diaChiRepository.findByKhachHangId(khachHang.getId());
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
    }

    @Override
    @Transactional
    public void changePassword(String username, CustomerChangePasswordRequest request) {
        KhachHang khachHang = requireCustomer(username);
        if (!passwordEncoder.matches(request.getMatKhauCu(), khachHang.getMatKhau())) {
            throw new BusinessException("Mật khẩu cũ không chính xác");
        }
        if (!request.getMatKhauMoi().equals(request.getXacNhanMatKhau())) {
            throw new BusinessException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }
        khachHang.setMatKhau(passwordEncoder.encode(request.getMatKhauMoi()));
        khachHangRepository.save(khachHang);
    }

    @Override
    public List<DiaChi> getMyAddresses(String username) {
        KhachHang khachHang = requireCustomer(username);
        return diaChiRepository.findByKhachHangId(khachHang.getId());
    }

    @Override
    @Transactional
    public DiaChi addAddress(String username, CustomerAddressRequest request) {
        KhachHang khachHang = requireCustomer(username);
        List<DiaChi> existingList = diaChiRepository.findByKhachHangId(khachHang.getId());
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
        return saved;
    }

    @Override
    @Transactional
    public DiaChi updateAddress(String username, String id, CustomerAddressRequest request) {
        KhachHang khachHang = requireCustomer(username);
        DiaChi address = requireOwnedAddress(id, khachHang);

        if (request.getTenNguoiNhan() != null) address.setTenNguoiNhan(request.getTenNguoiNhan());
        if (request.getSdtNguoiNhan() != null) address.setSdtNguoiNhan(request.getSdtNguoiNhan());
        if (request.getTinh() != null) address.setTinh(request.getTinh());
        if (request.getThanhPho() != null) address.setThanhPho(request.getThanhPho());
        if (request.getPhuongXa() != null) address.setPhuongXa(request.getPhuongXa());
        if (request.getDiaChiChiTiet() != null) address.setDiaChiChiTiet(request.getDiaChiChiTiet());

        if (Boolean.TRUE.equals(request.getLaMacDinh())) {
            List<DiaChi> all = diaChiRepository.findByKhachHangId(khachHang.getId());
            for (DiaChi dc : all) {
                dc.setLaMacDinh(dc.getId().equals(id));
                diaChiRepository.save(dc);
            }
            khachHang.setDiaChi(address);
            khachHangRepository.save(khachHang);
        }

        return diaChiRepository.save(address);
    }

    @Override
    @Transactional
    public void deleteAddress(String username, String id) {
        KhachHang khachHang = requireCustomer(username);
        DiaChi address = requireOwnedAddress(id, khachHang);

        boolean wasDefault = Boolean.TRUE.equals(address.getLaMacDinh())
                || (khachHang.getDiaChi() != null && khachHang.getDiaChi().getId().equals(id));

        if (khachHang.getDiaChi() != null && khachHang.getDiaChi().getId().equals(id)) {
            khachHang.setDiaChi(null);
            khachHangRepository.save(khachHang);
        }

        diaChiRepository.delete(address);

        if (wasDefault) {
            List<DiaChi> remaining = diaChiRepository.findByKhachHangId(khachHang.getId());
            if (!remaining.isEmpty()) {
                DiaChi nextDefault = remaining.get(0);
                nextDefault.setLaMacDinh(true);
                diaChiRepository.save(nextDefault);
                khachHang.setDiaChi(nextDefault);
                khachHangRepository.save(khachHang);
            }
        }
    }

    @Override
    @Transactional
    public DiaChi setDefaultAddress(String username, String id) {
        KhachHang khachHang = requireCustomer(username);
        DiaChi target = requireOwnedAddress(id, khachHang);

        List<DiaChi> all = diaChiRepository.findByKhachHangId(khachHang.getId());
        for (DiaChi dc : all) {
            dc.setLaMacDinh(dc.getId().equals(id));
            diaChiRepository.save(dc);
        }
        khachHang.setDiaChi(target);
        khachHangRepository.save(khachHang);
        return target;
    }
}
