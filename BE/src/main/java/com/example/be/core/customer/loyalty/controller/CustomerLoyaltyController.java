package com.example.be.core.customer.loyalty.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.entity.KhachHang;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.KhachHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER + "/loyalty")
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
public class CustomerLoyaltyController {

    private final LoyaltyService loyaltyService;
    private final KhachHangRepository khachHangRepository;

    private KhachHang requireCustomer(Authentication authentication) {
        return khachHangRepository.findByTenTaiKhoan(authentication.getName())
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng."));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMyLoyalty(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(loyaltyService.getLoyaltySummary(requireCustomer(authentication))));
    }

    @PostMapping("/redeem")
    public ResponseEntity<ApiResponse<Map<String, Object>>> redeemVoucher(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        String packageCode = body != null ? body.get("packageCode") : null;
        Map<String, Object> result = loyaltyService.redeemVoucher(requireCustomer(authentication), packageCode);
        return ResponseEntity.ok(ApiResponse.success(result, "Đổi điểm thành công! Mã voucher: " + result.get("voucherCode")));
    }
}
