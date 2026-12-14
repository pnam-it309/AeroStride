package com.example.be.core.common.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.constants.OrderConstants;
import com.example.be.infrastructure.constants.RoutesConstant;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CONFIG_SHIPPING)
public class ShippingConfigController {

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getShippingConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("freeShipThreshold", OrderConstants.FREE_SHIP_THRESHOLD);
        config.put("extraFeePerKm", OrderConstants.EXTRA_SHIPPING_FEE_PER_KM);
        config.put("baseFee", OrderConstants.DEFAULT_SHIPPING_FEE);
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    @GetMapping("/calculate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> calculateShippingFee(
            @RequestParam(required = false) Double distance,
            @RequestParam(required = false) BigDecimal totalAmount
    ) {
        BigDecimal fee = BigDecimal.ZERO;

        // 1. Kiểm tra miễn phí vận chuyển theo giá trị đơn hàng
        if (totalAmount != null && totalAmount.compareTo(OrderConstants.FREE_SHIP_THRESHOLD) >= 0) {
            Map<String, Object> result = new HashMap<>();
            result.put("fee", fee);
            result.put("message", "Miễn phí vận chuyển cho đơn hàng từ 500.000đ");
            return ResponseEntity.ok(ApiResponse.success(result));
        }

        // 2. Tính phí dựa trên khoảng cách (đồng bộ với OrderConstants.DEFAULT_SHIPPING_FEE)
        if (distance != null && distance > 0) {
            if (distance <= 5.0) {
                fee = OrderConstants.DEFAULT_SHIPPING_FEE;
            } else {
                BigDecimal extraDistance = BigDecimal.valueOf(distance - 5.0);
                BigDecimal extraFee = extraDistance.multiply(OrderConstants.EXTRA_SHIPPING_FEE_PER_KM);
                fee = OrderConstants.DEFAULT_SHIPPING_FEE.add(extraFee).min(OrderConstants.MAX_SHIPPING_FEE);
            }
        } else {
            fee = OrderConstants.DEFAULT_SHIPPING_FEE;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("fee", fee);
        result.put("message", "Phí vận chuyển tính theo khoảng cách");
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
