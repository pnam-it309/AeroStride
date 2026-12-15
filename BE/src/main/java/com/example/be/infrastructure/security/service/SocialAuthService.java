package com.example.be.infrastructure.security.service;

import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.infrastructure.security.JwtTokenProvider;
import com.example.be.infrastructure.security.dto.AuthResponse;
import com.example.be.infrastructure.security.dto.SocialLoginRequest;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.utils.CodeUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SocialAuthService {

    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private RestTemplate restTemplate = new RestTemplate();

    @Value("${app.oauth.google.client-id:}")
    private String googleClientId;

    @Value("${app.oauth.facebook.app-id:}")
    private String facebookAppId;

    // Package-private for unit testing
    void setRestTemplate(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Transactional
    public AuthResponse processSocialLogin(SocialLoginRequest request) {
        String provider = request.getProvider() != null ? request.getProvider().toUpperCase().trim() : "";
        if (!"GOOGLE".equals(provider) && !"FACEBOOK".equals(provider)) {
            throw new BusinessException("Phương thức đăng nhập không hợp lệ. Chỉ hỗ trợ GOOGLE hoặc FACEBOOK");
        }

        String token = request.getToken();
        if (token == null || token.isBlank()) {
            throw new BusinessException("Thiếu token xác thực từ " + provider);
        }

        // 1. Bắt buộc xác thực trực tiếp token và app/client audience với provider
        SocialUserInfo verifiedInfo;
        try {
            verifiedInfo = "GOOGLE".equals(provider)
                    ? verifyGoogleToken(token.trim())
                    : verifyFacebookToken(token.trim());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Xác thực token {} thất bại: {}", provider, e.getMessage());
            throw new BusinessException("Token đăng nhập " + provider + " không hợp lệ hoặc đã hết hạn.");
        }

        if (verifiedInfo == null || ((verifiedInfo.email == null || verifiedInfo.email.isBlank())
                && (verifiedInfo.id == null || verifiedInfo.id.isBlank()))) {
            throw new BusinessException("Không thể xác thực tài khoản từ " + provider + ".");
        }

        String email = verifiedInfo.email;
        String name = (verifiedInfo.name != null && !verifiedInfo.name.isBlank()) ? verifiedInfo.name : request.getName();
        String avatarUrl = (verifiedInfo.avatarUrl != null && !verifiedInfo.avatarUrl.isBlank()) ? verifiedInfo.avatarUrl : request.getAvatarUrl();
        String providerId = verifiedInfo.id;

        // 2. Chuẩn hóa thông tin
        if ((email == null || email.isBlank()) && (providerId != null && !providerId.isBlank())) {
            email = provider.toLowerCase() + "_" + providerId + "@social.aerostride.me";
        }

        if (email == null || email.isBlank()) {
            throw new BusinessException("Không lấy được thông tin email từ tài khoản " + provider);
        }

        email = email.trim().toLowerCase();

        if (name == null || name.isBlank()) {
            name = "Khách hàng " + ("GOOGLE".equals(provider) ? "Google" : "Facebook");
        }

        // 3. Tìm hoặc tạo mới khách hàng theo email
        KhachHang khachHang = findOrCreateCustomer(email, name, avatarUrl, provider, providerId);

        // 4. Tạo token đăng nhập
        String username = khachHang.getTenTaiKhoan();
        String role = VaiTro.ROLE_CUSTOMER;
        String accessToken = jwtTokenProvider.generateToken(username);
        var refreshToken = refreshTokenService.createRefreshToken(username, role);

        log.info("Social login thành công cho khách hàng: [{}] via [{}]", username, provider);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .username(username)
                .role(role)
                .build();
    }

    private KhachHang findOrCreateCustomer(String email, String name, String avatarUrl, String provider, String providerId) {
        Optional<KhachHang> existingByEmail = khachHangRepository.findFirstByEmailIgnoreCase(email);
        if (existingByEmail.isPresent()) {
            KhachHang kh = existingByEmail.get();
            boolean needSave = false;

            if ((kh.getHinhAnh() == null || kh.getHinhAnh().isBlank()) && avatarUrl != null && !avatarUrl.isBlank()) {
                kh.setHinhAnh(avatarUrl);
                needSave = true;
            }
            if ((kh.getTen() == null || kh.getTen().isBlank()) && name != null && !name.isBlank()) {
                kh.setTen(name);
                needSave = true;
            }
            if (Boolean.TRUE.equals(kh.getXoaMem()) || TrangThai.NGUNG_HOAT_DONG.equals(kh.getTrangThai())) {
                throw new BusinessException("Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ quản trị viên.");
            }
            if (needSave) {
                kh = khachHangRepository.save(kh);
            }
            log.info("Đã liên kết đăng nhập {} với tài khoản khách hàng có sẵn: username=[{}], email=[{}]",
                    provider, kh.getTenTaiKhoan(), kh.getEmail());
            return kh;
        }

        String baseUsername = email.contains("@") ? email.substring(0, email.indexOf('@')).replaceAll("[^a-zA-Z0-9_]", "") : provider.toLowerCase() + "_" + (providerId != null ? providerId : System.currentTimeMillis());
        if (baseUsername.length() < 3) {
            baseUsername = provider.toLowerCase() + "_" + baseUsername;
        }
        String candidateUsername = baseUsername;
        int counter = 1;
        while (khachHangRepository.findByTenTaiKhoan(candidateUsername).isPresent()) {
            candidateUsername = baseUsername + counter;
            counter++;
        }

        KhachHang newKhachHang = KhachHang.builder()
                .tenTaiKhoan(candidateUsername)
                .email(email)
                .matKhau(passwordEncoder.encode(UUID.randomUUID().toString()))
                .hinhAnh(avatarUrl)
                .xoaMem(false)
                .build();

        newKhachHang.setTen(name);
        newKhachHang.setMa(CodeUtils.generateRandom(KhachHang.class, khachHangRepository::existsByMa));
        newKhachHang.setTrangThai(TrangThai.DANG_HOAT_DONG);

        return khachHangRepository.save(newKhachHang);
    }

    private SocialUserInfo verifyGoogleToken(String token) {
        Set<String> allowedGoogleClientIds = parseAllowedIds(googleClientId);
        if (allowedGoogleClientIds.isEmpty()) {
            throw new BusinessException("Đăng nhập Google chưa được cấu hình Client ID trên máy chủ.");
        }

        // A. Thử xác thực qua Google tokeninfo (id_token)
        SocialUserInfo info = fetchGoogleTokenInfo("id_token", token, allowedGoogleClientIds);
        if (info != null) {
            return info;
        }

        // B. Thử xác thực qua Google tokeninfo (OAuth access_token) để kiểm tra aud/azp
        SocialUserInfo accessInfo = fetchGoogleTokenInfo("access_token", token, allowedGoogleClientIds);
        if (accessInfo != null) {
            if (accessInfo.name == null || accessInfo.avatarUrl == null) {
                enrichFromGoogleUserInfo(token, accessInfo);
            }
            return accessInfo;
        }

        return null;
    }

    private SocialUserInfo fetchGoogleTokenInfo(String paramName, String token, Set<String> allowedClientIds) {
        try {
            String url = UriComponentsBuilder
                    .fromUriString("https://oauth2.googleapis.com/tokeninfo")
                    .queryParam(paramName, token)
                    .toUriString();
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                return null;
            }
            JsonNode node = objectMapper.readTree(response.getBody());
            String aud = node.hasNonNull("aud") ? node.get("aud").asText().trim() : "";
            String azp = node.hasNonNull("azp") ? node.get("azp").asText().trim() : "";
            boolean matchesClient = (!aud.isEmpty() && allowedClientIds.contains(aud))
                    || (!azp.isEmpty() && allowedClientIds.contains(azp));
            if (!matchesClient) {
                log.warn("Rejected Google token with mismatched aud/azp: aud={}, azp={}", aud, azp);
                throw new BusinessException("Token Google không thuộc ứng dụng AeroStride.");
            }
            SocialUserInfo info = new SocialUserInfo();
            if (node.hasNonNull("email")) info.email = node.get("email").asText();
            if (node.hasNonNull("name")) info.name = node.get("name").asText();
            if (node.hasNonNull("picture")) info.avatarUrl = node.get("picture").asText();
            if (node.hasNonNull("sub")) info.id = node.get("sub").asText();
            return info;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void enrichFromGoogleUserInfo(String token, SocialUserInfo target) {
        try {
            String url = UriComponentsBuilder
                    .fromUriString("https://www.googleapis.com/oauth2/v3/userinfo")
                    .queryParam("access_token", token)
                    .toUriString();
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                if ((target.email == null || target.email.isBlank()) && node.hasNonNull("email")) {
                    target.email = node.get("email").asText();
                }
                if ((target.name == null || target.name.isBlank()) && node.hasNonNull("name")) {
                    target.name = node.get("name").asText();
                }
                if ((target.avatarUrl == null || target.avatarUrl.isBlank()) && node.hasNonNull("picture")) {
                    target.avatarUrl = node.get("picture").asText();
                }
                if ((target.id == null || target.id.isBlank()) && node.hasNonNull("sub")) {
                    target.id = node.get("sub").asText();
                }
            }
        } catch (Exception ignored) {}
    }

    private SocialUserInfo verifyFacebookToken(String token) {
        Set<String> allowedFbAppIds = parseAllowedIds(facebookAppId);
        if (allowedFbAppIds.isEmpty()) {
            throw new BusinessException("Đăng nhập Facebook chưa được cấu hình App ID trên máy chủ.");
        }

        try {
            // 1. Verify token belongs to configured AeroStride Facebook App ID
            String appUrl = UriComponentsBuilder
                    .fromUriString("https://graph.facebook.com/app")
                    .queryParam("access_token", token)
                    .toUriString();
            ResponseEntity<String> appResponse = restTemplate.getForEntity(appUrl, String.class);
            if (!appResponse.getStatusCode().is2xxSuccessful() || appResponse.getBody() == null) {
                return null;
            }
            JsonNode appNode = objectMapper.readTree(appResponse.getBody());
            String tokenAppId = appNode.hasNonNull("id") ? appNode.get("id").asText().trim() : "";
            if (tokenAppId.isEmpty() || !allowedFbAppIds.contains(tokenAppId)) {
                log.warn("Rejected Facebook token with mismatched app_id={}", tokenAppId);
                throw new BusinessException("Token Facebook không thuộc ứng dụng AeroStride.");
            }

            // 2. Fetch verified user profile
            String meUrl = UriComponentsBuilder
                    .fromUriString("https://graph.facebook.com/me")
                    .queryParam("fields", "id,name,email,picture.type(large)")
                    .queryParam("access_token", token)
                    .toUriString();
            ResponseEntity<String> response = restTemplate.getForEntity(meUrl, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                SocialUserInfo info = new SocialUserInfo();
                if (node.hasNonNull("email")) info.email = node.get("email").asText();
                if (node.hasNonNull("name")) info.name = node.get("name").asText();
                if (node.hasNonNull("id")) info.id = node.get("id").asText();
                if (node.has("picture") && node.get("picture").has("data") && node.get("picture").get("data").has("url")) {
                    info.avatarUrl = node.get("picture").get("data").get("url").asText();
                }
                return info;
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception ignored) {}
        return null;
    }

    private Set<String> parseAllowedIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty() && !s.startsWith("your_"))
                .collect(Collectors.toSet());
    }

    private static class SocialUserInfo {
        String id;
        String email;
        String name;
        String avatarUrl;
    }
}
