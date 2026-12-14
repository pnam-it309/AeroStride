package com.example.be.core.customer.profile.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.profile.model.request.CustomerAddressRequest;
import com.example.be.core.customer.profile.model.request.CustomerChangePasswordRequest;
import com.example.be.core.customer.profile.model.request.CustomerUpdateProfileRequest;
import com.example.be.core.customer.profile.model.response.CustomerProfileResponse;
import com.example.be.core.customer.profile.service.CustomerProfileService;
import com.example.be.entity.DiaChi;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CUSTOMER_PROFILE)
@RequiredArgsConstructor
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;

    @GetMapping("/me")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<CustomerProfileResponse>> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.getMyProfile(authentication.getName())));
    }

    @PutMapping("/update")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<String>> updateProfile(
            @Valid @RequestBody CustomerUpdateProfileRequest request,
            Authentication authentication) {
        customerProfileService.updateProfile(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật hồ sơ thành công"));
    }

    @PutMapping("/change-password")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<String>> changePassword(
            @Valid @RequestBody CustomerChangePasswordRequest request,
            Authentication authentication) {
        customerProfileService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(ApiResponse.success("Đổi mật khẩu thành công"));
    }

    @GetMapping("/addresses")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<List<DiaChi>>> getMyAddresses(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.getMyAddresses(authentication.getName())));
    }

    @PostMapping("/addresses")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<DiaChi>> addAddress(
            @RequestBody CustomerAddressRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(customerProfileService.addAddress(authentication.getName(), request)));
    }

    @PutMapping("/addresses/{id}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<DiaChi>> updateAddress(
            @PathVariable String id,
            @RequestBody CustomerAddressRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.updateAddress(authentication.getName(), id, request),
                "Cập nhật địa chỉ thành công"));
    }

    @DeleteMapping("/addresses/{id}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @PathVariable String id,
            Authentication authentication) {
        customerProfileService.deleteAddress(authentication.getName(), id);
        return ResponseEntity.ok(ApiResponse.success(null, "Xóa địa chỉ thành công"));
    }

    @PatchMapping("/addresses/{id}/default")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<DiaChi>> setDefaultAddress(
            @PathVariable String id,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
                customerProfileService.setDefaultAddress(authentication.getName(), id),
                "Đã đặt làm địa chỉ mặc định"));
    }
}

