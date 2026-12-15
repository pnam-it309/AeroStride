package com.example.be.infrastructure.security.service;

import com.example.be.core.notification.EmailService;
import com.example.be.entity.KhachHang;
import com.example.be.entity.PasswordResetOtp;
import com.example.be.entity.RefreshToken;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.security.JwtTokenProvider;
import com.example.be.infrastructure.security.dto.AuthResponse;
import com.example.be.infrastructure.security.dto.SocialLoginRequest;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.repository.PasswordResetOtpRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SocialAuthAndPasswordResetFixesTest {

    @Mock private KhachHangRepository khachHangRepository;
    @Mock private NhanVienRepository nhanVienRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private RestTemplate restTemplate;

    @Mock private PasswordResetOtpRepository otpRepository;
    @Mock private EmailService emailService;

    @Test
    void socialAuth_rejectsMismatchedGoogleAudAndFacebookAppId_andAcceptsValidGoogleAud() {
        SocialAuthService service = new SocialAuthService(
                khachHangRepository, nhanVienRepository, jwtTokenProvider, refreshTokenService, passwordEncoder);
        service.setRestTemplate(restTemplate);
        ReflectionTestUtils.setField(service, "googleClientId", "aero-google-client-id");
        ReflectionTestUtils.setField(service, "facebookAppId", "aero-fb-app-id");

        when(restTemplate.getForEntity(contains("tokeninfo?id_token=bad-google"), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"aud\":\"other-client-id\",\"email\":\"u@gmail.com\",\"sub\":\"g1\"}"));
        SocialLoginRequest badGoogle = new SocialLoginRequest();
        badGoogle.setProvider("GOOGLE");
        badGoogle.setToken("bad-google");
        assertThrows(BusinessException.class, () -> service.processSocialLogin(badGoogle));

        when(restTemplate.getForEntity(contains("graph.facebook.com/app?access_token=bad-fb"), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"id\":\"wrong-fb-app\"}"));
        SocialLoginRequest badFb = new SocialLoginRequest();
        badFb.setProvider("FACEBOOK");
        badFb.setToken("bad-fb");
        assertThrows(BusinessException.class, () -> service.processSocialLogin(badFb));

        when(restTemplate.getForEntity(contains("tokeninfo?id_token=good-google"), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{\"aud\":\"aero-google-client-id\",\"sub\":\"g999\",\"name\":\"Runner\"}"));
        when(khachHangRepository.findFirstByEmailIgnoreCase("google_g999@social.aerostride.me")).thenReturn(Optional.empty());
        when(khachHangRepository.findByTenTaiKhoan(anyString())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(khachHangRepository.save(any(KhachHang.class))).thenAnswer(inv -> {
            KhachHang saved = inv.getArgument(0);
            saved.setId("kh-new");
            return saved;
        });
        when(jwtTokenProvider.generateToken(anyString())).thenReturn("jwt-123");
        RefreshToken rt = new RefreshToken();
        rt.setToken("rt-123");
        when(refreshTokenService.createRefreshToken(anyString(), anyString())).thenReturn(rt);

        SocialLoginRequest goodGoogle = new SocialLoginRequest();
        goodGoogle.setProvider("GOOGLE");
        goodGoogle.setToken("good-google");
        AuthResponse res = service.processSocialLogin(goodGoogle);
        assertEquals("jwt-123", res.getAccessToken());
    }

    @Test
    void passwordReset_locksAndInvalidatesOtpAfterFiveWrongAttempts() {
        PasswordResetService service = new PasswordResetService(
                otpRepository, khachHangRepository, nhanVienRepository, passwordEncoder, emailService);

        PasswordResetOtp otp = PasswordResetOtp.builder()
                .email("user@aerostride.me")
                .accountType("CUSTOMER")
                .otpCode("654321")
                .expiresAt(System.currentTimeMillis() + 60_000L)
                .used(false)
                .attemptCount(0)
                .build();
        otp.setId("otp-1");

        when(otpRepository.findTopByEmailIgnoreCaseAndAccountTypeAndUsedFalseOrderByNgayTaoDesc("user@aerostride.me", "CUSTOMER"))
                .thenAnswer(inv -> Boolean.TRUE.equals(otp.getUsed()) ? Optional.empty() : Optional.of(otp));
        when(otpRepository.save(any(PasswordResetOtp.class))).thenAnswer(inv -> inv.getArgument(0));

        for (int i = 1; i <= PasswordResetService.MAX_OTP_ATTEMPTS; i++) {
            assertThrows(BusinessException.class,
                    () -> service.resetPassword("user@aerostride.me", "CUSTOMER", "000000", "newpass123"));
            assertEquals(i, otp.getAttemptCount());
        }
        assertTrue(otp.getUsed(), "OTP must be invalidated after 5 failed attempts");

        assertThrows(BusinessException.class,
                () -> service.resetPassword("user@aerostride.me", "CUSTOMER", "654321", "newpass123"));
        verify(khachHangRepository, never()).save(any());
    }
}
