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
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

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
    private final RestTemplate restTemplate = new RestTemplate();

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

        // 1. Bắt buộc xác thực trực tiếp token với provider (không tin payload email/providerId từ client)
        SocialUserInfo verifiedInfo;
        try {
            verifiedInfo = "GOOGLE".equals(provider)
                    ? verifyGoogleToken(token)
                    : verifyFacebookToken(token);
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
            email = provider.toLowerCase() + "_" + providerId + "@social.aerostride.vn";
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

        // 5. Tạo token đăng nhập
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

        // Tạo tên tài khoản độc nhất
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
        // Chỉ xác thực qua Google Tokeninfo API chính thức (không decode JWT chưa verify chữ ký)
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token=" + token;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                SocialUserInfo info = new SocialUserInfo();
                if (node.has("email")) info.email = node.get("email").asText();
                if (node.has("name")) info.name = node.get("name").asText();
                if (node.has("picture")) info.avatarUrl = node.get("picture").asText();
                if (node.has("sub")) info.id = node.get("sub").asText();
                return info;
            }
        } catch (Exception ignored) {}

        // C. Thử gọi Google UserInfo API (nếu token là OAuth Access Token)
        try {
            String url = "https://www.googleapis.com/oauth2/v3/userinfo?access_token=" + token;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                SocialUserInfo info = new SocialUserInfo();
                if (node.has("email")) info.email = node.get("email").asText();
                if (node.has("name")) info.name = node.get("name").asText();
                if (node.has("picture")) info.avatarUrl = node.get("picture").asText();
                if (node.has("sub")) info.id = node.get("sub").asText();
                return info;
            }
        } catch (Exception ignored) {}

        return null;
    }

    private SocialUserInfo verifyFacebookToken(String token) {
        try {
            String url = "https://graph.facebook.com/me?fields=id,name,email,picture.type(large)&access_token=" + token;
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode node = objectMapper.readTree(response.getBody());
                SocialUserInfo info = new SocialUserInfo();
                if (node.has("email")) info.email = node.get("email").asText();
                if (node.has("name")) info.name = node.get("name").asText();
                if (node.has("id")) info.id = node.get("id").asText();
                if (node.has("picture") && node.get("picture").has("data") && node.get("picture").get("data").has("url")) {
                    info.avatarUrl = node.get("picture").get("data").get("url").asText();
                }
                return info;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static class SocialUserInfo {
        String id;
        String email;
        String name;
        String avatarUrl;
    }
}
