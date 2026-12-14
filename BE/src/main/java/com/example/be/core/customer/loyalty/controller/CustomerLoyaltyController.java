package com.example.be.core.customer.loyalty.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.loyalty.service.LoyaltyService;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_LOYALTY)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
public class CustomerLoyaltyController {

    private final LoyaltyService loyaltyService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMyLoyalty(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(loyaltyService.getLoyaltySummaryByUsername(authentication.getName())));
    }

    @PostMapping("/redeem")
    public ResponseEntity<ApiResponse<Map<String, Object>>> redeemVoucher(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        String packageCode = body != null ? body.get("packageCode") : null;
        Map<String, Object> result = loyaltyService.redeemVoucherByUsername(authentication.getName(), packageCode);
        return ResponseEntity.ok(ApiResponse.success(result, "Đổi điểm thành công! Mã voucher: " + result.get("voucherCode")));
    }
}
