package com.example.be.core.customer.gioithieu.service;

import java.util.List;
import java.util.Map;

public interface CustomerGioiThieuService {
    Map<String, Object> getAboutStats();
    List<Map<String, Object>> getLeadershipTeam();
    List<Map<String, Object>> getBrandList();
    List<Map<String, Object>> getStoreBranches();
}
