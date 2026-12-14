package com.example.be.core.customer.cms.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.cms.service.CustomerCmsService;
import com.example.be.entity.BannerTrangChu;
import com.example.be.infrastructure.constants.RoutesConstant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_CMS)
@RequiredArgsConstructor
public class CustomerCmsController {

    private final CustomerCmsService customerCmsService;

    @GetMapping("/banners")
    public ResponseEntity<ApiResponse<List<BannerTrangChu>>> getActiveBanners() {
        return ResponseEntity.ok(ApiResponse.success(customerCmsService.getActiveBanners()));
    }
}
