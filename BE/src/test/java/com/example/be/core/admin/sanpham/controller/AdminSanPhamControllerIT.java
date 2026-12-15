package com.example.be.core.admin.sanpham.controller;

import com.example.be.BaseIntegrationTest;
import com.example.be.core.admin.sanpham.repository.AdminSanPhamRepository;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import com.example.be.utils.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class AdminSanPhamControllerIT extends BaseIntegrationTest {

    @Autowired
    private AdminSanPhamRepository sanPhamRepository;

    @Test
    @DisplayName("Automation API: GET /san-pham - Should return newly persisted product from DB")
    @WithMockUser(roles = VaiTro.ADMIN)
    void getProducts_Success() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String uniqueName = "Giày Nike Pegasus IT " + suffix;
        SanPham sp1 = TestDataFactory.createMockSanPham();
        sp1.setId(null);
        sp1.setMa("SP-IT-" + suffix);
        sp1.setTen(uniqueName);
        sanPhamRepository.saveAndFlush(sp1);

        mockMvc.perform(get(RoutesConstant.ADMIN_SAN_PHAM)
                        .param("page", "0")
                        .param("size", "10")
                        .param("keyword", uniqueName)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.content[0].tenSanPham").value(uniqueName))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }
}
