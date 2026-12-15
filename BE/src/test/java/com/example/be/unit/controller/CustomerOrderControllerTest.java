package com.example.be.unit.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.common.service.IdempotencyService;
import com.example.be.core.customer.order.controller.CustomerOrderController;
import com.example.be.core.customer.order.model.request.CustomerOrderCheckoutRequest;
import com.example.be.core.customer.order.model.request.CustomerUpdateItemsRequest;
import com.example.be.core.customer.order.model.request.CustomerUpdateShippingRequest;
import com.example.be.core.customer.order.model.response.CustomerOrderResponse;
import com.example.be.core.customer.order.model.response.CustomerOrderStatsResponse;
import com.example.be.core.customer.order.service.CustomerOrderService;
import com.example.be.entity.PhieuGiamGia;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerOrderControllerTest {

    @Mock private CustomerOrderService customerOrderService;
    @Mock private IdempotencyService idempotencyService;

    @InjectMocks
    private CustomerOrderController controller;

    private Authentication auth(String user) {
        TestingAuthenticationToken token = new TestingAuthenticationToken(user, null, "ROLE_KHACH_HANG");
        token.setAuthenticated(true);
        return token;
    }

    @Test
    @SuppressWarnings("unchecked")
    void checkout_usesIdempotencyKeyWhenProvidedAndPassesNullForAnonymous() {
        CustomerOrderCheckoutRequest req = new CustomerOrderCheckoutRequest();
        CustomerOrderResponse resp = CustomerOrderResponse.builder().id("hd-1").maHoaDon("HD01").build();

        when(idempotencyService.executeIdempotent(
                eq("idem-1"), anyString(), eq(CustomerOrderResponse.class), any(Supplier.class), anyLong()))
                .thenAnswer(inv -> {
                    Supplier<CustomerOrderResponse> sup = inv.getArgument(3);
                    return new IdempotencyService.ExecutionResult<>(sup.get(), false);
                });
        when(customerOrderService.checkout(req, "cust1")).thenReturn(resp);

        ResponseEntity<ApiResponse<CustomerOrderResponse>> res =
                controller.checkout(req, "idem-1", auth("cust1"));
        assertEquals("HD01", res.getBody().getData().getMaHoaDon());

        // Anonymous without idempotency key
        Authentication anon = new TestingAuthenticationToken("anonymousUser", null);
        anon.setAuthenticated(true);
        when(customerOrderService.checkout(req, null)).thenReturn(resp);
        ResponseEntity<ApiResponse<CustomerOrderResponse>> anonRes = controller.checkout(req, null, anon);
        assertTrue(anonRes.getBody().isSuccess());
    }

    @Test
    void orderEndpoints_delegateToServiceWithAuthenticatedPrincipal() {
        Authentication user = auth("cust1");
        CustomerOrderResponse order = CustomerOrderResponse.builder().id("hd-1").maHoaDon("HD01").build();

        when(customerOrderService.getMyOrders("cust1", "CHO_XAC_NHAN", "HD")).thenReturn(List.of(order));
        assertEquals(1, controller.getMyOrders("CHO_XAC_NHAN", "HD", user).getBody().getData().size());

        CustomerOrderStatsResponse stats = CustomerOrderStatsResponse.builder().total(3).completed(1).build();
        when(customerOrderService.getMyOrderStats("cust1")).thenReturn(stats);
        assertEquals(3, controller.getMyOrderStats(user).getBody().getData().getTotal());

        when(customerOrderService.trackOrder("HD01", "0901234567")).thenReturn(order);
        assertEquals("HD01", controller.trackOrder("HD01", "0901234567").getBody().getData().getMaHoaDon());

        when(customerOrderService.getOrderDetail("hd-1", "cust1")).thenReturn(order);
        assertEquals("hd-1", controller.getOrderDetail("hd-1", user).getBody().getData().getId());

        assertTrue(controller.cancelOrder("hd-1", user).getBody().isSuccess());
        verify(customerOrderService).cancelOrder("hd-1", "cust1");

        CustomerUpdateShippingRequest shipReq = new CustomerUpdateShippingRequest();
        when(customerOrderService.updateShippingInfo("hd-1", shipReq, "cust1")).thenReturn(order);
        assertTrue(controller.updateShipping("hd-1", shipReq, user).getBody().isSuccess());

        CustomerUpdateItemsRequest itemsReq = new CustomerUpdateItemsRequest();
        when(customerOrderService.updateItems("hd-1", itemsReq, "cust1")).thenReturn(order);
        assertTrue(controller.updateItems("hd-1", itemsReq, user).getBody().isSuccess());

        when(customerOrderService.createVnPayUrl("hd-1", "https://ret", "cust1")).thenReturn("https://vnpay");
        assertEquals("https://vnpay", controller.createVnPayUrl("hd-1", "https://ret", user).getBody().getData());

        PhieuGiamGia v = new PhieuGiamGia();
        v.setMa("PUB10");
        when(customerOrderService.getAvailableVouchers(new BigDecimal("500000"), null)).thenReturn(List.of(v));
        assertEquals(1, controller.getAvailableVouchers(new BigDecimal("500000"), null).getBody().getData().size());
    }
}
