package com.example.be.core.customer.doitra.service;

import com.example.be.core.customer.doitra.model.request.CustomerDoiTraRequest;

import java.util.List;
import java.util.Map;

public interface CustomerDoiTraService {

    Map<String, Object> createRequest(CustomerDoiTraRequest request, String username);

    Map<String, Object> createRequest(Map<String, Object> body, String username);

    List<Map<String, Object>> getByOrder(String orderId, String username);
}
