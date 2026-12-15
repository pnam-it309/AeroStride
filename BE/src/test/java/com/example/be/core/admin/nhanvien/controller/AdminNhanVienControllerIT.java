package com.example.be.core.admin.nhanvien.controller;

import com.example.be.BaseIntegrationTest;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminNhanVienControllerIT extends BaseIntegrationTest {

    @Test
    @DisplayName("API GET /v1/admin/nhan-vien/phan-trang - Should return success status (200)")
    @WithMockUser(roles = VaiTro.ADMIN)
    void getPage_Success() throws Exception {
        mockMvc.perform(get(RoutesConstant.ADMIN_NHAN_VIEN + RoutesConstant.PHAN_TRANG)
                        .param("page", "1")
                        .param("size", "10")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data").exists());
    }
}
