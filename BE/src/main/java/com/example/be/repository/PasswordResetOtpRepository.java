package com.example.be.repository;

import com.example.be.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp, String> {

    Optional<PasswordResetOtp> findTopByEmailIgnoreCaseAndAccountTypeAndUsedFalseOrderByNgayTaoDesc(
            String email, String accountType);
}
