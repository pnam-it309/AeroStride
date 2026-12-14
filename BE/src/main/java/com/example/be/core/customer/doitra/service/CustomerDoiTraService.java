package com.example.be.core.customer.doitra.service;

import java.util.List;
import java.util.Map;

public interface CustomerDoiTraService {
    Map<String, Object> createRequest(Map<String, Object> body, String username);
    List<Map<String, Object>> getByOrder(String orderId, String username);
}
