package com.example.be.core.admin.doitra.service;

import java.util.List;
import java.util.Map;

public interface AdminDoiTraService {
    List<Map<String, Object>> list(String trangThai);
    void approve(String id, Map<String, String> body, String actor);
    void reject(String id, Map<String, String> body, String actor);
}
