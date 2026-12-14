package com.example.be.core.customer.wishlist.service;

import java.util.List;
import java.util.Map;

public interface CustomerWishlistService {
    List<Map<String, Object>> getWishlist(String username);
    void addToWishlist(String username, String sanPhamId);
    void removeFromWishlist(String username, String sanPhamId);
    void syncWishlist(String username, List<String> productIds);
}
