package com.example.be.core.admin.doitra.service;

import com.example.be.core.admin.doitra.model.request.AdminDoiTraActionRequest;

import java.util.List;
import java.util.Map;

public interface AdminDoiTraService {

    List<Map<String, Object>> list(String trangThai);

    void approve(String id, Map<String, String> body, String actor);

    void reject(String id, Map<String, String> body, String actor);

    default void approve(String id, AdminDoiTraActionRequest request, String actor) {
        Map<String, String> body = (request != null && request.getGhiChuAdmin() != null)
                ? Map.of("ghiChuAdmin", request.getGhiChuAdmin())
                : null;
        approve(id, body, actor);
    }

    default void reject(String id, AdminDoiTraActionRequest request, String actor) {
        Map<String, String> body = (request != null && request.getGhiChuAdmin() != null)
                ? Map.of("ghiChuAdmin", request.getGhiChuAdmin())
                : null;
        reject(id, body, actor);
    }
}
