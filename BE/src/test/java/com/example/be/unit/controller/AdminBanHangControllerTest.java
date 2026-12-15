package com.example.be.unit.controller;

import com.example.be.core.admin.banhang.controller.AdminBanHangController;
import com.example.be.core.admin.banhang.model.request.AdminBanHangCheckoutRequest;
import com.example.be.core.admin.banhang.model.request.AdminBanHangHoaDonChiTietRequest;
import com.example.be.core.admin.banhang.model.request.AdminBanHangUpdateShippingRequest;
import com.example.be.core.admin.banhang.model.response.*;
import com.example.be.core.admin.banhang.service.AdminBanHangService;
import com.example.be.entity.PhieuGiamGia;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminBanHangControllerTest {

    @Mock
    private AdminBanHangService adminBanHangService;

    @InjectMocks
    private AdminBanHangController controller;

    @Test
    void allPosEndpoints_delegateCorrectlyToService() {
        AdminBanHangHoaDonResponse inv = AdminBanHangHoaDonResponse.builder().id("hd-pos-1").maHoaDon("POS01").build();

        when(adminBanHangService.getHoaDonCho()).thenReturn(List.of(inv));
        assertEquals(1, controller.getHoaDonCho().getBody().getData().size());

        when(adminBanHangService.createHoaDon()).thenReturn(inv);
        assertEquals("POS01", controller.createHoaDon().getBody().getData().getMaHoaDon());

        assertTrue(controller.deleteHoaDon("hd-pos-1").getBody().isSuccess());
        verify(adminBanHangService).deleteHoaDon("hd-pos-1");

        AdminBanHangHoaDonChiTietRequest addReq = new AdminBanHangHoaDonChiTietRequest();
        when(adminBanHangService.addSanPham("hd-pos-1", addReq)).thenReturn(inv);
        assertEquals("hd-pos-1", controller.addProduct("hd-pos-1", addReq).getBody().getData().getId());

        when(adminBanHangService.updateSoLuong("hd-pos-1", "hdct-1", 3)).thenReturn(inv);
        assertNotNull(controller.updateQuantity("hd-pos-1", "hdct-1", 3).getBody().getData());

        assertTrue(controller.removeProduct("hd-pos-1", "hdct-1").getBody().isSuccess());
        verify(adminBanHangService).removeHoaDonChiTiet("hd-pos-1", "hdct-1");

        when(adminBanHangService.setKhachHang("hd-pos-1", "kh-1")).thenReturn(inv);
        assertNotNull(controller.setKhachHang("hd-pos-1", "kh-1").getBody().getData());

        when(adminBanHangService.setPhieuGiamGia("hd-pos-1", "pgg-1")).thenReturn(inv);
        assertNotNull(controller.setVoucher("hd-pos-1", "pgg-1").getBody().getData());

        AdminBanHangUpdateShippingRequest shipReq = new AdminBanHangUpdateShippingRequest();
        when(adminBanHangService.updateShippingAndChannel("hd-pos-1", shipReq)).thenReturn(inv);
        assertNotNull(controller.updateShipping("hd-pos-1", shipReq).getBody().getData());

        AdminBanHangCheckoutRequest checkoutReq = new AdminBanHangCheckoutRequest();
        assertTrue(controller.checkout("hd-pos-1", checkoutReq).getBody().isSuccess());
        verify(adminBanHangService).checkout("hd-pos-1", checkoutReq);

        when(adminBanHangService.searchSanPham("nike", null, null, null, null, null, null, null, null))
                .thenReturn(List.of(BanHangSanPhamResponse.builder().id("sp-1").build()));
        assertEquals(1, controller.searchSanPham("nike", null, null, null, null, null, null, null, null)
                .getBody().getData().size());

        when(adminBanHangService.searchKhachHang("090")).thenReturn(List.of(AdminBanHangKhachHangResponse.builder().id("kh-1").build()));
        assertEquals(1, controller.searchKhachHang("090").getBody().getData().size());

        PhieuGiamGia v = new PhieuGiamGia();
        when(adminBanHangService.getVouchers(new BigDecimal("500000"))).thenReturn(List.of(v));
        assertEquals(1, controller.getVouchers(new BigDecimal("500000")).getBody().getData().size());

        when(adminBanHangService.getBestVoucher("hd-pos-1")).thenReturn(v);
        assertNotNull(controller.getBestVoucher("hd-pos-1").getBody().getData());

        when(adminBanHangService.getProductSuggestions("hd-pos-1"))
                .thenReturn(List.of(new ProductSuggestionResponse()));
        assertEquals(1, controller.getProductSuggestions("hd-pos-1").getBody().getData().size());

        AdminBanHangPaymentStatusResponse payStatus = AdminBanHangPaymentStatusResponse.builder().isPaid(true).build();
        when(adminBanHangService.checkPaymentStatus("hd-pos-1")).thenReturn(payStatus);
        assertTrue(controller.checkPaymentStatus("hd-pos-1").getBody().getData().getIsPaid());
    }
}
