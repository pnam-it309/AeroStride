package com.example.be.core.customer.doitra.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.doitra.model.request.CustomerDoiTraRequest;
import com.example.be.core.customer.doitra.service.CustomerDoiTraService;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_DOI_TRA)
@RequiredArgsConstructor
public class CustomerDoiTraController {

    private final CustomerDoiTraService customerDoiTraService;

    @PostMapping
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<Map<String, Object>>> createRequest(
            @Valid @RequestBody CustomerDoiTraRequest request,
            Authentication authentication) {
        Map<String, Object> res = customerDoiTraService.createRequest(request, authentication.getName());
        return ResponseEntity.ok(ApiResponse.success(res, "Đã gửi yêu cầu đổi size / trả hàng thành công. AeroStride sẽ phản hồi sớm!"));
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getByOrder(
            @PathVariable String orderId,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(customerDoiTraService.getByOrder(orderId, authentication.getName())));
    }
}
