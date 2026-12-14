package com.example.be.infrastructure.security.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.security.dto.*;
import com.example.be.infrastructure.security.service.AuthAccountService;
import com.example.be.infrastructure.security.service.PasswordResetService;
import com.example.be.infrastructure.security.service.SocialAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.AUTH)
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthAccountService authAccountService;
    private final SocialAuthService socialAuthService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/social-login")
    @RateLimit(limit = 10)
    public ResponseEntity<ApiResponse<AuthResponse>> socialLogin(@Valid @RequestBody SocialLoginRequest request) {
        log.info("SOCIAL LOGIN ATTEMPT: Provider [{}] Email [{}]", request.getProvider(), request.getEmail());
        AuthResponse authResponse = socialAuthService.processSocialLogin(request);
        return ResponseEntity.ok(ApiResponse.success(authResponse, "Đăng nhập bằng " + request.getProvider() + " thành công"));
    }

    @PostMapping("/login")
    @RateLimit(limit = 5)
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("LOGIN ATTEMPT: User [{}] Type [{}]", loginRequest.getUsername(), loginRequest.getLoginType());
        return ResponseEntity.ok(ApiResponse.success(authAccountService.login(loginRequest), "Đăng nhập thành công"));
    }

    @PostMapping("/register")
    @RateLimit(limit = 5)
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        log.info("REGISTER ATTEMPT: account [{}], email [{}]", request.getTenTaiKhoan(), request.getEmail());
        return ResponseEntity.ok(ApiResponse.success(authAccountService.register(request), "Đăng ký thành công"));
    }

    @PostMapping("/refresh-token")
    @RateLimit(limit = 10)
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(@Valid @RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(ApiResponse.success(authAccountService.refreshToken(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        authAccountService.logout(authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(authAccountService.getCurrentUser(authentication)));
    }

    @PutMapping("/change-password")
    public ResponseEntity<ApiResponse<String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request, Authentication authentication) {
        authAccountService.changePassword(request, authentication);
        return ResponseEntity.ok(ApiResponse.success("Đổi mật khẩu thành công"));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> updateProfile(
            @RequestBody UpdateProfileRequest request, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                authAccountService.updateProfile(request, authentication),
                "Cập nhật thông tin thành công"));
    }

    @PostMapping("/forgot-password")
    @RateLimit(limit = 5)
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String accountType = body.getOrDefault("accountType", VaiTro.CUSTOMER);
        passwordResetService.requestOtp(email, accountType);
        return ResponseEntity.ok(ApiResponse.success(null, "Mã xác thực OTP đã được gửi đến email của bạn (có hiệu lực 10 phút)."));
    }

    @PostMapping("/verify-otp")
    @RateLimit(limit = 10)
    public ResponseEntity<ApiResponse<Void>> verifyOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String accountType = body.getOrDefault("accountType", VaiTro.CUSTOMER);
        String otpCode = body.get("otpCode");
        passwordResetService.verifyOtp(email, accountType, otpCode);
        return ResponseEntity.ok(ApiResponse.success(null, "Xác thực mã OTP thành công."));
    }

    @PostMapping("/reset-password")
    @RateLimit(limit = 5)
    public ResponseEntity<ApiResponse<Void>> resetPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String accountType = body.getOrDefault("accountType", VaiTro.CUSTOMER);
        String otpCode = body.get("otpCode");
        String newPassword = body.get("newPassword");
        passwordResetService.resetPassword(email, accountType, otpCode, newPassword);
        return ResponseEntity.ok(ApiResponse.success(null, "Đặt lại mật khẩu thành công! Bạn có thể đăng nhập bằng mật khẩu mới."));
    }
}
