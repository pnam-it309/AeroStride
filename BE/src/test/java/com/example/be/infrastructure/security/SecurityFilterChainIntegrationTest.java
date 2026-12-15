package com.example.be.infrastructure.security;

import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.VaiTro;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.ai.openai.api-key=dummy-key",
        "app.security.prometheus-token=prom-secret-token"
})
class SecurityFilterChainIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void confirmOrderPayment_deniesUnauthenticatedAndCustomer() throws Exception {
        mockMvc.perform(post(RoutesConstant.PAYMENT + "/confirm-order/order-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "cust1", roles = VaiTro.CUSTOMER)
    void confirmOrderPayment_forbidsCustomerRole() throws Exception {
        mockMvc.perform(post(RoutesConstant.PAYMENT + "/confirm-order/order-1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "staff1", roles = VaiTro.STAFF)
    void confirmOrderPayment_allowsStaffRolePastSecurityFilter() throws Exception {
        mockMvc.perform(post(RoutesConstant.PAYMENT + "/confirm-order/non-existent-id"))
                .andExpect(status().isOk());
    }

    @Test
    void customerOrderDetail_deniesUnauthenticated() throws Exception {
        mockMvc.perform(get(RoutesConstant.CUSTOMER_ORDER + "/order-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "staff1", roles = VaiTro.STAFF)
    void customerOrderDetail_forbidsStaffRole() throws Exception {
        mockMvc.perform(get(RoutesConstant.CUSTOMER_ORDER + "/order-1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerOrderTrack_isPubliclyReachableAndValidatesParams() throws Exception {
        mockMvc.perform(get(RoutesConstant.CUSTOMER_ORDER + "/track"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerReviewSubmit_deniesUnauthenticated() throws Exception {
        mockMvc.perform(post(RoutesConstant.CUSTOMER_REVIEW + "/submit")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerReviewProduct_isPubliclyPermittedOnGet() throws Exception {
        mockMvc.perform(get(RoutesConstant.CUSTOMER_REVIEW + "/product/sp-1"))
                .andExpect(status().isOk());
    }

    @Test
    void customerDoiTraByOrder_deniesUnauthenticated() throws Exception {
        mockMvc.perform(get(RoutesConstant.CUSTOMER_DOI_TRA + "/order/order-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actuatorSensitiveEndpoints_requireAdminRole() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().is(not(401)))
                .andExpect(status().is(not(403)));
    }

    @Test
    @WithMockUser(username = "staff1", roles = VaiTro.STAFF)
    void actuatorSensitiveEndpoints_forbidStaffRole() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminGhn_deniesUnauthenticated_whileCommonGhn_isPublic() throws Exception {
        mockMvc.perform(get(RoutesConstant.ADMIN_GHN + "/provinces"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(RoutesConstant.COMMON_GHN + "/provinces"))
                .andExpect(status().isOk());
    }

    @Test
    void actuatorPrometheus_allowsValidBearerTokenAndRejectsInvalidToken() throws Exception {
        mockMvc.perform(get("/actuator/prometheus")
                        .header("Authorization", "Bearer wrong-token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/prometheus")
                        .header("Authorization", "Bearer prom-secret-token"))
                .andExpect(status().is(not(401)))
                .andExpect(status().is(not(403)));
    }

    @Test
    void vnpayMobileCallback_isPubliclyPermittedAndRedirectsToDeepLink() throws Exception {
        mockMvc.perform(get(RoutesConstant.PAYMENT + "/vnpay-mobile-callback")
                        .param("vnp_TxnRef", "ord-123"))
                .andExpect(status().isFound());
    }

    @Test
    void storageUpload_requiresAuthentication_andDeleteRequiresAdminOrStaff() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.png", "image/png", new byte[]{1, 2, 3});
        mockMvc.perform(multipart(RoutesConstant.STORAGE + "/upload").file(file))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "cust1", roles = VaiTro.CUSTOMER)
    void storageDelete_forbidsCustomerRole() throws Exception {
        mockMvc.perform(delete(RoutesConstant.STORAGE + "/files/test-id"))
                .andExpect(status().isForbidden());
    }

    @Test
    void mediaListAndDelete_requireAdminOrStaff_whileSingleAssetGetIsPublic() throws Exception {
        mockMvc.perform(get(RoutesConstant.MEDIA))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(RoutesConstant.MEDIA + "/non-existent-id"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(RoutesConstant.MEDIA + "/non-existent-id"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "cust1", roles = VaiTro.CUSTOMER)
    void mediaListAndDelete_forbidCustomerRole() throws Exception {
        mockMvc.perform(get(RoutesConstant.MEDIA))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(RoutesConstant.MEDIA + "/non-existent-id"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "staff1", roles = VaiTro.STAFF)
    void mediaListAndDelete_allowStaffRole() throws Exception {
        mockMvc.perform(get(RoutesConstant.MEDIA))
                .andExpect(status().isOk());
        mockMvc.perform(delete(RoutesConstant.MEDIA + "/non-existent-id"))
                .andExpect(status().isOk());
    }
}
