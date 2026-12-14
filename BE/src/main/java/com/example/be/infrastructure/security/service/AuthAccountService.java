package com.example.be.infrastructure.security.service;

import com.example.be.infrastructure.security.dto.*;
import org.springframework.security.core.Authentication;

public interface AuthAccountService {
    AuthResponse login(LoginRequest loginRequest);
    AuthResponse register(RegisterRequest request);
    AuthResponse refreshToken(TokenRefreshRequest request);
    void logout(Authentication authentication);
    CurrentUserResponse getCurrentUser(Authentication authentication);
    void changePassword(ChangePasswordRequest request, Authentication authentication);
    CurrentUserResponse updateProfile(UpdateProfileRequest request, Authentication authentication);
}
