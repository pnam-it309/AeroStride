package com.example.be.core.admin.lienhe.service;

import com.example.be.entity.LienHe;

import java.util.List;
import java.util.Map;

public interface AdminLienHeService {
    List<LienHe> list(String trangThai, String keyword);
    LienHe updateStatus(String id, Map<String, String> body);
    void delete(String id);
}
