package com.example.be.core.customer.cms.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.entity.BannerTrangChu;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.repository.BannerTrangChuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER + "/cms")
@RequiredArgsConstructor
public class CustomerCmsController {

    private final BannerTrangChuRepository bannerRepository;

    @GetMapping("/banners")
    public ResponseEntity<ApiResponse<List<BannerTrangChu>>> getActiveBanners() {
        return ResponseEntity.ok(ApiResponse.success(bannerRepository.findByHienThiTrueOrderByThuTuAscNgayTaoDesc()));
    }
}
