package com.example.be.core.customer.tintuc.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.tintuc.model.request.CustomerBinhLuanRequest;
import com.example.be.core.customer.tintuc.model.response.CustomerTinTucResponse;
import com.example.be.core.customer.tintuc.service.CustomerTinTucService;
import com.example.be.infrastructure.constants.RoutesConstant;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CUSTOMER_TIN_TUC)
@RequiredArgsConstructor
public class CustomerTinTucController {

    private final CustomerTinTucService customerTinTucService;

    @PostConstruct
    public void seedDefaultArticlesIfEmpty() {
        try {
            customerTinTucService.seedDefaultArticlesIfEmpty();
        } catch (Exception e) {
            log.warn("Không thể khởi tạo dữ liệu tin tức mặc định: {}", e.getMessage());
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerTinTucResponse>>> getArticles(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(ApiResponse.success(customerTinTucService.getArticles(keyword, category)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerTinTucResponse>> getArticleById(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(customerTinTucService.getArticleById(id)));
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<ApiResponse<Integer>> likeArticle(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.success(customerTinTucService.likeArticle(id), "Thả tim bài viết thành công!"));
    }

    @PostMapping("/{id}/comment")
    public ResponseEntity<ApiResponse<CustomerTinTucResponse.BinhLuanResponse>> commentArticle(
            @PathVariable String id,
            @Valid @RequestBody CustomerBinhLuanRequest request) {
        return ResponseEntity.ok(ApiResponse.success(customerTinTucService.commentArticle(id, request), "Gửi bình luận thành công!"));
    }
}
