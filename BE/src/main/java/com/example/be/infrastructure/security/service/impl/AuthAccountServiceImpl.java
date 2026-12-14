package com.example.be.infrastructure.security.service.impl;

import com.example.be.entity.KhachHang;
import com.example.be.entity.NhanVien;
import com.example.be.entity.RefreshToken;
import com.example.be.infrastructure.constants.SecurityConstants;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.exceptions.UnauthorizedException;
import com.example.be.infrastructure.security.JwtTokenProvider;
import com.example.be.infrastructure.security.dto.*;
import com.example.be.infrastructure.security.service.AuthAccountService;
import com.example.be.infrastructure.security.service.RefreshTokenService;
import com.example.be.infrastructure.security.service.TokenBlacklistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.utils.CodeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthAccountServiceImpl implements AuthAccountService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired(required = false)
    private TokenBlacklistService tokenBlacklistService;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest loginRequest) {
        String identifier = loginRequest.getUsername();
        if (loginRequest.getLoginType() != null && !loginRequest.getLoginType().isBlank()) {
            identifier = loginRequest.getLoginType().toUpperCase() + "|" + identifier;
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtTokenProvider.generateToken(authentication);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String role = userDetails.getAuthorities().iterator().next().getAuthority();
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getUsername(), role);

        return AuthResponse.builder()
                .accessToken(jwt)
                .refreshToken(refreshToken.getToken())
                .username(userDetails.getUsername())
                .role(role)
                .build();
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.getTenTaiKhoan() != null ? request.getTenTaiKhoan().trim() : "";
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String sdt = request.getSdt() != null ? request.getSdt().trim() : "";

        if (khachHangRepository.existsByTenTaiKhoanIgnoreCase(username)) {
            throw new BusinessException("Tên tài khoản '" + username + "' đã được sử dụng. Vui lòng chọn tên tài khoản khác.");
        }
        if (khachHangRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Email '" + email + "' đã tồn tại trong hệ thống. Vui lòng đăng nhập hoặc sử dụng chức năng Đăng nhập bằng Google / Quên mật khẩu.");
        }
        if (!sdt.isBlank() && khachHangRepository.findFirstBySdt(sdt).isPresent()) {
            throw new BusinessException("Số điện thoại '" + sdt + "' đã được sử dụng cho một tài khoản khác.");
        }

        KhachHang khachHang = KhachHang.builder()
                .tenTaiKhoan(username)
                .email(email)
                .sdt(sdt)
                .matKhau(passwordEncoder.encode(request.getMatKhau()))
                .ngaySinh(request.getNgaySinh())
                .gioiTinh(request.getGioiTinh() == null || request.getGioiTinh())
                .xoaMem(false)
                .build();
        khachHang.setTen(request.getTen());
        khachHang.setMa(CodeUtils.generateRandom(KhachHang.class, khachHangRepository::existsByMa));
        khachHangRepository.save(khachHang);

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken("CLIENT|" + username, request.getMatKhau()));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String role = userDetails.getAuthorities().iterator().next().getAuthority();
        String jwt = jwtTokenProvider.generateToken(authentication);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getUsername(), role);

        return AuthResponse.builder()
                .accessToken(jwt)
                .refreshToken(refreshToken.getToken())
                .username(userDetails.getUsername())
                .role(role)
                .build();
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(TokenRefreshRequest request) {
        return refreshTokenService.findByToken(request.getRefreshToken())
                .map(refreshTokenService::verifyExpiration)
                .map(token -> {
                    String username = refreshTokenService.getUsernameFromToken(token);
                    assertAccountStillActive(username);
                    String newAccessToken = jwtTokenProvider.generateToken(username);
                    return AuthResponse.builder()
                            .accessToken(newAccessToken)
                            .refreshToken(request.getRefreshToken())
                            .username(username)
                            .build();
                })
                .orElseThrow(() -> new BusinessException("Refresh token không hợp lệ!"));
    }

    @Override
    @Transactional
    public void logout(Authentication authentication) {
        blacklistActiveRequestJwt();
        if (authentication != null) {
            refreshTokenService.deleteByUsername(authentication.getName());
        }
        SecurityContextHolder.clearContext();
    }

    private void assertAccountStillActive(String username) {
        Optional<NhanVien> nv = nhanVienRepository.findCurrentProfileByIdentifier(username);
        if (nv.isPresent()) {
            if (Boolean.TRUE.equals(nv.get().getXoaMem()) || TrangThai.NGUNG_HOAT_DONG.equals(nv.get().getTrangThai())) {
                refreshTokenService.deleteByUsername(username);
                throw new UnauthorizedException("Tài khoản đã bị vô hiệu hóa.");
            }
            return;
        }
        Optional<KhachHang> kh = khachHangRepository.findByTenTaiKhoan(username);
        if (kh.isPresent() && (Boolean.TRUE.equals(kh.get().getXoaMem()) || TrangThai.NGUNG_HOAT_DONG.equals(kh.get().getTrangThai()))) {
            refreshTokenService.deleteByUsername(username);
            throw new UnauthorizedException("Tài khoản đã bị vô hiệu hóa.");
        }
    }

    private void blacklistActiveRequestJwt() {
        if (tokenBlacklistService == null) {
            return;
        }
        var attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
            return;
        }
        String authHeader = servletAttrs.getRequest().getHeader(SecurityConstants.JWT_HEADER);
        if (authHeader != null && authHeader.startsWith(SecurityConstants.JWT_PREFIX)) {
            String jwt = authHeader.substring(SecurityConstants.JWT_PREFIX.length()).trim();
            if (!jwt.isBlank()) {
                tokenBlacklistService.blacklistToken(jwt, 86_400_000L);
            }
        }
    }

    @Override
    public CurrentUserResponse getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Bạn chưa đăng nhập");
        }
        String identifier = normalizeAuthenticationName(authentication.getName());
        String role = authentication.getAuthorities().isEmpty()
                ? null
                : authentication.getAuthorities().iterator().next().getAuthority();

        Optional<NhanVien> optionalNv = nhanVienRepository.findCurrentProfileByIdentifier(identifier);
        if (optionalNv.isPresent()) {
            NhanVien nv = optionalNv.get();
            return CurrentUserResponse.builder()
                    .id(nv.getId())
                    .tenTaiKhoan(nv.getTenTaiKhoan())
                    .ten(nv.getTen())
                    .chucVu(nv.getPhanQuyen() != null ? nv.getPhanQuyen().getTen() : null)
                    .role(role)
                    .ma(nv.getMa())
                    .email(nv.getEmail())
                    .sdt(nv.getSdt())
                    .hinhAnh(nv.getHinhAnh())
                    .gioiTinh(nv.getGioiTinh())
                    .ngaySinh(nv.getNgaySinh() != null ? nv.getNgaySinh().toString() : null)
                    .diaChiChiTiet(nv.getDiaChiChiTiet())
                    .phuongXa(nv.getPhuongXa())
                    .thanhPho(nv.getThanhPho())
                    .tinh(nv.getTinh())
                    .build();
        }

        Optional<KhachHang> optionalKh = khachHangRepository.findByTenTaiKhoan(identifier);
        if (optionalKh.isEmpty()) {
            optionalKh = khachHangRepository.findFirstByEmailIgnoreCase(identifier);
        }
        if (optionalKh.isPresent()) {
            KhachHang kh = optionalKh.get();
            return CurrentUserResponse.builder()
                    .id(kh.getId())
                    .tenTaiKhoan(kh.getTenTaiKhoan())
                    .ten(kh.getTen())
                    .chucVu("Khách hàng")
                    .role(role != null ? role : VaiTro.ROLE_CUSTOMER)
                    .ma(kh.getMa())
                    .email(kh.getEmail())
                    .sdt(kh.getSdt())
                    .hinhAnh(kh.getHinhAnh())
                    .gioiTinh(kh.getGioiTinh())
                    .ngaySinh(kh.getNgaySinh() != null ? kh.getNgaySinh().toString() : null)
                    .build();
        }

        throw new UnauthorizedException("Không tìm thấy thông tin tài khoản");
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, Authentication authentication) {
        NhanVien nv = requireCurrentNhanVien(authentication);
        if (!passwordEncoder.matches(request.getMatKhauCu(), nv.getMatKhau())) {
            throw new BusinessException("Mật khẩu cũ không chính xác");
        }
        if (!request.getMatKhauMoi().equals(request.getXacNhanMatKhau())) {
            throw new BusinessException("Mật khẩu mới và xác nhận mật khẩu không khớp");
        }
        nv.setMatKhau(passwordEncoder.encode(request.getMatKhauMoi()));
        nhanVienRepository.save(nv);
    }

    @Override
    @Transactional
    public CurrentUserResponse updateProfile(UpdateProfileRequest request, Authentication authentication) {
        NhanVien nv = requireCurrentNhanVien(authentication);

        if (request.getTen() != null && !request.getTen().isBlank()) {
            nv.setTen(request.getTen().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String email = request.getEmail().trim();
            if (nhanVienRepository.existsByEmailAndIdNot(email, nv.getId())) {
                throw new BusinessException("Email đã được sử dụng bởi tài khoản khác");
            }
            nv.setEmail(email);
        }
        if (request.getSdt() != null && !request.getSdt().isBlank()) {
            String sdt = request.getSdt().trim();
            if (nhanVienRepository.existsBySdtAndIdNot(sdt, nv.getId())) {
                throw new BusinessException("Số điện thoại đã được sử dụng bởi tài khoản khác");
            }
            nv.setSdt(sdt);
        }
        if (request.getGioiTinh() != null) {
            nv.setGioiTinh(request.getGioiTinh());
        }
        if (request.getNgaySinh() != null) {
            nv.setNgaySinh(request.getNgaySinh());
        }
        if (request.getDiaChiChiTiet() != null) {
            nv.setDiaChiChiTiet(request.getDiaChiChiTiet().trim());
        }
        if (request.getPhuongXa() != null) {
            nv.setPhuongXa(request.getPhuongXa().trim());
        }
        if (request.getThanhPho() != null) {
            nv.setThanhPho(request.getThanhPho().trim());
        }
        if (request.getTinh() != null) {
            nv.setTinh(request.getTinh().trim());
        }
        if (request.getHinhAnh() != null) {
            nv.setHinhAnh(request.getHinhAnh());
        }

        NhanVien updated = nhanVienRepository.save(nv);
        String role = authentication.getAuthorities().isEmpty()
                ? null
                : authentication.getAuthorities().iterator().next().getAuthority();

        return CurrentUserResponse.builder()
                .id(updated.getId())
                .tenTaiKhoan(updated.getTenTaiKhoan())
                .ten(updated.getTen())
                .chucVu(updated.getPhanQuyen() != null ? updated.getPhanQuyen().getTen() : null)
                .role(role)
                .ma(updated.getMa())
                .email(updated.getEmail())
                .sdt(updated.getSdt())
                .hinhAnh(updated.getHinhAnh())
                .gioiTinh(updated.getGioiTinh())
                .ngaySinh(updated.getNgaySinh() != null ? updated.getNgaySinh().toString() : null)
                .diaChiChiTiet(updated.getDiaChiChiTiet())
                .phuongXa(updated.getPhuongXa())
                .thanhPho(updated.getThanhPho())
                .tinh(updated.getTinh())
                .build();
    }

    private String normalizeAuthenticationName(String authenticationName) {
        if (authenticationName == null) {
            return "";
        }
        int separatorIndex = authenticationName.indexOf('|');
        if (separatorIndex >= 0 && separatorIndex + 1 < authenticationName.length()) {
            return authenticationName.substring(separatorIndex + 1);
        }
        return authenticationName;
    }

    private NhanVien requireCurrentNhanVien(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Bạn chưa đăng nhập");
        }
        String identifier = normalizeAuthenticationName(authentication.getName());
        return nhanVienRepository.findCurrentProfileByIdentifier(identifier)
                .orElseThrow(() -> new UnauthorizedException("Không tìm thấy thông tin nhân viên"));
    }
}
