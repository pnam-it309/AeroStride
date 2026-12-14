package com.example.be.core.customer.lienhe.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.lienhe.model.request.CustomerLienHeRequest;
import com.example.be.core.customer.lienhe.service.CustomerLienHeService;
import com.example.be.entity.LienHe;
import com.example.be.infrastructure.config.ratelimit.RateLimit;
import com.example.be.infrastructure.constants.RoutesConstant;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CUSTOMER_LIEN_HE)
@RequiredArgsConstructor
public class CustomerLienHeController {

    private final CustomerLienHeService customerLienHeService;

    @PostMapping
    @RateLimit(limit = 5, windowSeconds = 60)
    public ResponseEntity<ApiResponse<LienHe>> submitContact(@Valid @RequestBody CustomerLienHeRequest request) {
        log.info("Khách hàng gửi yêu cầu liên hệ: Tên={}, SĐT={}, Chủ đề={}", request.getTen(), request.getSdt(), request.getChuDe());
        LienHe saved = customerLienHeService.submitContact(request);
        return ResponseEntity.ok(ApiResponse.success(saved, "Cảm ơn bạn! Yêu cầu hỗ trợ đã được gửi thành công. AeroStride sẽ sớm phản hồi."));
    }
}
