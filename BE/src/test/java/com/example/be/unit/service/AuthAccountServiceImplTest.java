package com.example.be.unit.service;

import com.example.be.entity.KhachHang;
import com.example.be.entity.NhanVien;
import com.example.be.entity.PhanQuyen;
import com.example.be.entity.RefreshToken;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.exceptions.UnauthorizedException;
import com.example.be.infrastructure.security.JwtTokenProvider;
import com.example.be.infrastructure.security.dto.*;
import com.example.be.infrastructure.security.service.RefreshTokenService;
import com.example.be.infrastructure.security.service.impl.AuthAccountServiceImpl;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthAccountServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private KhachHangRepository khachHangRepository;
    @Mock
    private NhanVienRepository nhanVienRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthAccountServiceImpl authAccountService;

    @AfterEach
    void clearCtx() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void login_prefixesLoginTypeAndReturnsTokens() {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin01");
        req.setPassword("secret");
        req.setLoginType("admin");

        User principal = new User("admin01", "encoded", List.of(new SimpleGrantedAuthority(VaiTro.ROLE_ADMIN)));
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtTokenProvider.generateToken(auth)).thenReturn("jwt-token");
        when(refreshTokenService.createRefreshToken("admin01", VaiTro.ROLE_ADMIN))
                .thenReturn(RefreshToken.builder().token("refresh-1").build());

        AuthResponse res = authAccountService.login(req);
        assertEquals("jwt-token", res.getAccessToken());
        assertEquals("refresh-1", res.getRefreshToken());
        assertEquals("admin01", res.getUsername());
        assertEquals(VaiTro.ROLE_ADMIN, res.getRole());
    }

    @Test
    void register_rejectsDuplicateUsernameOrEmailOrPhone() {
        RegisterRequest req = new RegisterRequest();
        req.setTenTaiKhoan("user1");
        req.setEmail("u1@test.com");
        req.setSdt("0901234567");
        req.setMatKhau("123456");

        when(khachHangRepository.existsByTenTaiKhoanIgnoreCase("user1")).thenReturn(true);
        assertThrows(BusinessException.class, () -> authAccountService.register(req));

        when(khachHangRepository.existsByTenTaiKhoanIgnoreCase("user1")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("u1@test.com")).thenReturn(true);
        assertThrows(BusinessException.class, () -> authAccountService.register(req));

        when(khachHangRepository.existsByEmailIgnoreCase("u1@test.com")).thenReturn(false);
        when(khachHangRepository.findFirstBySdt("0901234567")).thenReturn(Optional.of(new KhachHang()));
        assertThrows(BusinessException.class, () -> authAccountService.register(req));
    }

    @Test
    void register_savesCustomerAndAutoLogsIn() {
        RegisterRequest req = new RegisterRequest();
        req.setTen("Nguyen Van A");
        req.setTenTaiKhoan("user1");
        req.setEmail("U1@test.com");
        req.setSdt("0901234567");
        req.setMatKhau("123456");

        when(khachHangRepository.existsByTenTaiKhoanIgnoreCase("user1")).thenReturn(false);
        when(khachHangRepository.existsByEmailIgnoreCase("u1@test.com")).thenReturn(false);
        when(khachHangRepository.findFirstBySdt("0901234567")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("123456")).thenReturn("hashed");
        when(khachHangRepository.existsByMa(any())).thenReturn(false);

        User principal = new User("user1", "hashed", List.of(new SimpleGrantedAuthority(VaiTro.ROLE_CUSTOMER)));
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(jwtTokenProvider.generateToken(auth)).thenReturn("jwt-new");
        when(refreshTokenService.createRefreshToken("user1", VaiTro.ROLE_CUSTOMER))
                .thenReturn(RefreshToken.builder().token("ref-new").build());

        AuthResponse res = authAccountService.register(req);
        assertEquals("jwt-new", res.getAccessToken());
        assertEquals("ref-new", res.getRefreshToken());
        verify(khachHangRepository).save(any(KhachHang.class));
    }

    @Test
    void refreshToken_andLogout_workAndThrowOnInvalid() {
        TokenRefreshRequest badReq = new TokenRefreshRequest();
        badReq.setRefreshToken("bad");
        when(refreshTokenService.findByToken("bad")).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> authAccountService.refreshToken(badReq));

        RefreshToken rt = RefreshToken.builder().token("good").build();
        TokenRefreshRequest goodReq = new TokenRefreshRequest();
        goodReq.setRefreshToken("good");
        when(refreshTokenService.findByToken("good")).thenReturn(Optional.of(rt));
        when(refreshTokenService.verifyExpiration(rt)).thenReturn(rt);
        when(refreshTokenService.getUsernameFromToken(rt)).thenReturn("user1");
        when(jwtTokenProvider.generateToken("user1")).thenReturn("new-jwt");

        AuthResponse res = authAccountService.refreshToken(goodReq);
        assertEquals("new-jwt", res.getAccessToken());

        Authentication auth = new UsernamePasswordAuthenticationToken("user1", null, List.of());
        authAccountService.logout(auth);
        verify(refreshTokenService).deleteByUsername("user1");
    }

    @Test
    void getCurrentUser_handlesStaffCustomerAndUnauthenticated() {
        assertThrows(UnauthorizedException.class, () -> authAccountService.getCurrentUser(null));

        Authentication staffAuth = new UsernamePasswordAuthenticationToken(
                "ADMIN|nv1", null, List.of(new SimpleGrantedAuthority(VaiTro.ROLE_ADMIN)));
        NhanVien nv = new NhanVien();
        nv.setId("nv-1");
        nv.setTenTaiKhoan("nv1");
        nv.setTen("Admin");
        PhanQuyen pq = new PhanQuyen();
        pq.setTen("Quản lý");
        nv.setPhanQuyen(pq);
        when(nhanVienRepository.findCurrentProfileByIdentifier("nv1")).thenReturn(Optional.of(nv));

        CurrentUserResponse staffRes = authAccountService.getCurrentUser(staffAuth);
        assertEquals("nv-1", staffRes.getId());
        assertEquals("Quản lý", staffRes.getChucVu());

        Authentication custAuth = new UsernamePasswordAuthenticationToken(
                "CLIENT|kh1@test.com", null, List.of());
        when(nhanVienRepository.findCurrentProfileByIdentifier("kh1@test.com")).thenReturn(Optional.empty());
        when(khachHangRepository.findByTenTaiKhoan("kh1@test.com")).thenReturn(Optional.empty());
        KhachHang kh = new KhachHang();
        kh.setId("kh-1");
        kh.setTenTaiKhoan("kh1");
        kh.setEmail("kh1@test.com");
        kh.setNgaySinh(LocalDate.of(2000, 1, 1));
        when(khachHangRepository.findFirstByEmailIgnoreCase("kh1@test.com")).thenReturn(Optional.of(kh));

        CurrentUserResponse custRes = authAccountService.getCurrentUser(custAuth);
        assertEquals(VaiTro.ROLE_CUSTOMER, custRes.getRole());
        assertEquals("2000-01-01", custRes.getNgaySinh());
    }

    @Test
    void changePassword_andUpdateProfile_validateAndPersist() {
        Authentication staffAuth = new UsernamePasswordAuthenticationToken(
                "nv1", null, List.of(new SimpleGrantedAuthority(VaiTro.ROLE_STAFF)));
        NhanVien nv = new NhanVien();
        nv.setId("nv-1");
        nv.setTenTaiKhoan("nv1");
        nv.setMatKhau("old-hash");
        when(nhanVienRepository.findCurrentProfileByIdentifier("nv1")).thenReturn(Optional.of(nv));

        ChangePasswordRequest wrongOld = new ChangePasswordRequest();
        wrongOld.setMatKhauCu("wrong");
        wrongOld.setMatKhauMoi("newpass");
        wrongOld.setXacNhanMatKhau("newpass");
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);
        assertThrows(BusinessException.class, () -> authAccountService.changePassword(wrongOld, staffAuth));

        ChangePasswordRequest validPass = new ChangePasswordRequest();
        validPass.setMatKhauCu("old");
        validPass.setMatKhauMoi("newpass");
        validPass.setXacNhanMatKhau("newpass");
        when(passwordEncoder.matches("old", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("newpass")).thenReturn("new-hash");
        authAccountService.changePassword(validPass, staffAuth);
        assertEquals("new-hash", nv.getMatKhau());

        UpdateProfileRequest profReq = UpdateProfileRequest.builder()
                .ten("Updated Staff")
                .email("staff@test.com")
                .sdt("0988888888")
                .diaChiChiTiet("123 Street")
                .build();
        when(nhanVienRepository.existsByEmailAndIdNot("staff@test.com", "nv-1")).thenReturn(false);
        when(nhanVienRepository.existsBySdtAndIdNot("0988888888", "nv-1")).thenReturn(false);
        when(nhanVienRepository.save(nv)).thenReturn(nv);

        CurrentUserResponse updated = authAccountService.updateProfile(profReq, staffAuth);
        assertEquals("Updated Staff", updated.getTen());
        assertEquals("staff@test.com", updated.getEmail());
    }
}
