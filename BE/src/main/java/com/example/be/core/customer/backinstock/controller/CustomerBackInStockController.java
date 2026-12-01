package com.example.be.core.customer.backinstock.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.backinstock.service.BackInStockService;
import com.example.be.infrastructure.constants.RoutesConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER + "/back-in-stock")
@RequiredArgsConstructor
public class CustomerBackInStockController {

    private final BackInStockService backInStockService;

    @PostMapping("/subscribe")
    public ResponseEntity<ApiResponse<Void>> subscribe(@RequestBody Map<String, String> body) {
        String email = body != null ? body.get("email") : null;
        String idChiTietSanPham = body != null ? body.get("idChiTietSanPham") : null;
        backInStockService.subscribe(email, idChiTietSanPham);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã đăng ký thành công! Chúng tôi sẽ báo qua email ngay khi size này về hàng."));
    }
}
