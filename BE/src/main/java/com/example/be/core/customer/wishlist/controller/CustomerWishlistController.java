package com.example.be.core.customer.wishlist.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.wishlist.service.CustomerWishlistService;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_WISHLIST)
@RequiredArgsConstructor
@PreAuthorize(VaiTro.PRE_AUTH_CUSTOMER)
public class CustomerWishlistController {

    private final CustomerWishlistService customerWishlistService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getWishlist(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(customerWishlistService.getWishlist(authentication.getName())));
    }

    @PostMapping("/{sanPhamId}")
    public ResponseEntity<ApiResponse<Void>> addToWishlist(
            @PathVariable String sanPhamId,
            Authentication authentication) {
        customerWishlistService.addToWishlist(authentication.getName(), sanPhamId);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã thêm vào danh sách yêu thích."));
    }

    @DeleteMapping("/{sanPhamId}")
    public ResponseEntity<ApiResponse<Void>> removeFromWishlist(
            @PathVariable String sanPhamId,
            Authentication authentication) {
        customerWishlistService.removeFromWishlist(authentication.getName(), sanPhamId);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã bỏ khỏi danh sách yêu thích."));
    }

    @PostMapping("/sync")
    public ResponseEntity<ApiResponse<Void>> syncWishlist(
            @RequestBody List<String> productIds,
            Authentication authentication) {
        customerWishlistService.syncWishlist(authentication.getName(), productIds);
        return ResponseEntity.ok(ApiResponse.success(null, "Đã đồng bộ danh sách yêu thích."));
    }
}
