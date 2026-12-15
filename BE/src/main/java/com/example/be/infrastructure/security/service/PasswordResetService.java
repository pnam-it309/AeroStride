package com.example.be.infrastructure.security.service;

import com.example.be.core.notification.EmailService;
import com.example.be.entity.KhachHang;
import com.example.be.entity.NhanVien;
import com.example.be.entity.PasswordResetOtp;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.repository.PasswordResetOtpRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Optional;

@Service
@Slf4j
public class PasswordResetService {

    public static final int MAX_OTP_ATTEMPTS = 5;
    private static final int OTP_EXPIRE_MINUTES = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PasswordResetOtpRepository otpRepository;
    private final KhachHangRepository khachHangRepository;
    private final NhanVienRepository nhanVienRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final TransactionTemplate requiresNewTx;

    @Autowired
    public PasswordResetService(
            PasswordResetOtpRepository otpRepository,
            KhachHangRepository khachHangRepository,
            NhanVienRepository nhanVienRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            @Autowired(required = false) PlatformTransactionManager transactionManager
    ) {
        this.otpRepository = otpRepository;
        this.khachHangRepository = khachHangRepository;
        this.nhanVienRepository = nhanVienRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        if (transactionManager != null) {
            TransactionTemplate tpl = new TransactionTemplate(transactionManager);
            tpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            this.requiresNewTx = tpl;
        } else {
            this.requiresNewTx = null;
        }
    }

    public PasswordResetService(
            PasswordResetOtpRepository otpRepository,
            KhachHangRepository khachHangRepository,
            NhanVienRepository nhanVienRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this(otpRepository, khachHangRepository, nhanVienRepository, passwordEncoder, emailService, null);
    }

    private String normalizeAccountType(String accountType) {
        return "ADMIN".equalsIgnoreCase(accountType) ? "ADMIN" : "CUSTOMER";
    }

    @Transactional
    public void requestOtp(String rawEmail, String rawAccountType) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw new BusinessException("Vui lòng nhập địa chỉ email.");
        }
        String email = rawEmail.trim().toLowerCase();
        String accountType = normalizeAccountType(rawAccountType);

        // Prevent user enumeration: silently return without leaking whether an account exists or is disabled
        String displayName;
        if ("ADMIN".equals(accountType)) {
            NhanVien nv = nhanVienRepository.findFirstByEmailIgnoreCase(email).orElse(null);
            if (nv == null || Boolean.TRUE.equals(nv.getXoaMem())) {
                log.info("Password reset OTP skipped for unknown/disabled ADMIN email.");
                return;
            }
            displayName = nv.getTen();
        } else {
            KhachHang kh = khachHangRepository.findFirstByEmailIgnoreCase(email).orElse(null);
            if (kh == null || Boolean.TRUE.equals(kh.getXoaMem())) {
                log.info("Password reset OTP skipped for unknown/disabled CUSTOMER email.");
                return;
            }
            displayName = kh.getTen();
        }

        // Invalidate previous active OTP if any
        otpRepository.findTopByEmailIgnoreCaseAndAccountTypeAndUsedFalseOrderByNgayTaoDesc(email, accountType)
                .ifPresent(prev -> {
                    prev.setUsed(true);
                    otpRepository.save(prev);
                });

        String otpCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        long expiresAt = System.currentTimeMillis() + OTP_EXPIRE_MINUTES * 60_000L;

        PasswordResetOtp otp = PasswordResetOtp.builder()
                .email(email)
                .accountType(accountType)
                .otpCode(otpCode)
                .expiresAt(expiresAt)
                .used(false)
                .attemptCount(0)
                .build();
        otpRepository.save(otp);

        log.info("Issued password reset OTP for accountType={} email={} (expires in {} min)",
                accountType, maskEmail(email), OTP_EXPIRE_MINUTES);
        emailService.guiEmailOtpQuenMatKhau(email, displayName, otpCode, OTP_EXPIRE_MINUTES);
    }

    public void verifyOtp(String rawEmail, String rawAccountType, String otpCode) {
        validateOtpEntity(rawEmail, rawAccountType, otpCode);
    }

    @Transactional
    public void resetPassword(String rawEmail, String rawAccountType, String otpCode, String newPassword) {
        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new BusinessException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        PasswordResetOtp otp = validateOtpEntity(rawEmail, rawAccountType, otpCode);
        String email = otp.getEmail();
        String accountType = otp.getAccountType();

        if ("ADMIN".equals(accountType)) {
            NhanVien nv = nhanVienRepository.findFirstByEmailIgnoreCase(email)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản nhân viên/quản trị."));
            nv.setMatKhau(passwordEncoder.encode(newPassword.trim()));
            nhanVienRepository.save(nv);
        } else {
            KhachHang kh = khachHangRepository.findFirstByEmailIgnoreCase(email)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy tài khoản khách hàng."));
            kh.setMatKhau(passwordEncoder.encode(newPassword.trim()));
            khachHangRepository.save(kh);
        }

        otp.setUsed(true);
        otpRepository.save(otp);
    }

    private PasswordResetOtp validateOtpEntity(String rawEmail, String rawAccountType, String otpCode) {
        if (rawEmail == null || rawEmail.isBlank() || otpCode == null || otpCode.isBlank()) {
            throw new BusinessException("Vui lòng nhập đầy đủ email và mã OTP.");
        }
        String email = rawEmail.trim().toLowerCase();
        String accountType = normalizeAccountType(rawAccountType);

        Optional<PasswordResetOtp> opt = otpRepository
                .findTopByEmailIgnoreCaseAndAccountTypeAndUsedFalseOrderByNgayTaoDesc(email, accountType);
        PasswordResetOtp entity = opt.orElseThrow(() -> new BusinessException("Mã OTP không tồn tại hoặc đã được sử dụng."));

        if (entity.getExpiresAt() == null || System.currentTimeMillis() > entity.getExpiresAt()) {
            throw new BusinessException("Mã OTP đã hết hạn. Vui lòng yêu cầu mã mới.");
        }

        int currentAttempts = entity.getAttemptCount() != null ? entity.getAttemptCount() : 0;
        if (currentAttempts >= MAX_OTP_ATTEMPTS) {
            persistFailedAttempt(entity, currentAttempts);
            throw new BusinessException("Mã OTP đã bị vô hiệu hóa do nhập sai quá " + MAX_OTP_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới.");
        }

        byte[] expectedBytes = entity.getOtpCode().getBytes(StandardCharsets.UTF_8);
        byte[] providedBytes = otpCode.trim().getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, providedBytes)) {
            int nextAttempts = currentAttempts + 1;
            persistFailedAttempt(entity, nextAttempts);
            if (nextAttempts >= MAX_OTP_ATTEMPTS) {
                throw new BusinessException("Bạn đã nhập sai mã OTP quá " + MAX_OTP_ATTEMPTS + " lần. Mã OTP đã bị vô hiệu hóa, vui lòng yêu cầu mã mới.");
            }
            int remaining = MAX_OTP_ATTEMPTS - nextAttempts;
            throw new BusinessException("Mã OTP không chính xác. Bạn còn " + remaining + " lần thử.");
        }
        return entity;
    }

    private void persistFailedAttempt(PasswordResetOtp entity, int nextAttempts) {
        entity.setAttemptCount(nextAttempts);
        if (nextAttempts >= MAX_OTP_ATTEMPTS) {
            entity.setUsed(true);
        }
        if (requiresNewTx != null) {
            requiresNewTx.execute(status -> {
                otpRepository.save(entity);
                return null;
            });
        } else {
            otpRepository.save(entity);
        }
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
