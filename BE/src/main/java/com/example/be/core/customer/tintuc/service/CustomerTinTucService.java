package com.example.be.core.customer.tintuc.service;

import com.example.be.core.customer.tintuc.model.request.CustomerBinhLuanRequest;
import com.example.be.core.customer.tintuc.model.response.CustomerTinTucResponse;

import java.util.List;

public interface CustomerTinTucService {
    void seedDefaultArticlesIfEmpty();
    List<CustomerTinTucResponse> getArticles(String keyword, String category);
    CustomerTinTucResponse getArticleById(String id);
    int likeArticle(String id);
    CustomerTinTucResponse.BinhLuanResponse commentArticle(String id, CustomerBinhLuanRequest request);
}
