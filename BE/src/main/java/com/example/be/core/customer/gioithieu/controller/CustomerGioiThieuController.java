package com.example.be.core.customer.gioithieu.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.gioithieu.service.CustomerGioiThieuService;
import com.example.be.infrastructure.constants.RoutesConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_GIOI_THIEU)
@RequiredArgsConstructor
public class CustomerGioiThieuController {

    private final CustomerGioiThieuService customerGioiThieuService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAboutStats() {
        return ResponseEntity.ok(ApiResponse.success(customerGioiThieuService.getAboutStats(), "Lấy chỉ số thống kê thành công"));
    }

    @GetMapping("/team")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getLeadershipTeam() {
        return ResponseEntity.ok(ApiResponse.success(customerGioiThieuService.getLeadershipTeam(), "Lấy danh sách ban lãnh đạo thành công"));
    }

    @GetMapping("/brands")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getBrandList() {
        return ResponseEntity.ok(ApiResponse.success(customerGioiThieuService.getBrandList(), "Lấy danh sách thương hiệu thành công"));
    }

    @GetMapping("/stores")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getStoreBranches() {
        return ResponseEntity.ok(ApiResponse.success(customerGioiThieuService.getStoreBranches(), "Lấy danh sách cửa hàng thành công"));
    }
}
