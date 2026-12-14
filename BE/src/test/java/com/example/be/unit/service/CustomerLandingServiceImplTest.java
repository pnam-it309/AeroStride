package com.example.be.unit.service;

import com.example.be.core.customer.landing.model.response.CustomerLandingFeatureItemResponse;
import com.example.be.core.customer.landing.model.response.CustomerLandingFlashSaleResponse;
import com.example.be.core.customer.landing.repository.CustomerLandingRepository;
import com.example.be.core.customer.landing.service.impl.CustomerLandingServiceImpl;
import com.example.be.core.customer.sanpham.model.response.CustomerProductFormOptionsResponse;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamAnhChiTietRepository;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietDotGiamGiaRepository;
import com.example.be.core.customer.sanpham.repository.CustomerSanPhamChiTietRepository;
import com.example.be.core.customer.sanpham.service.CustomerSanPhamService;
import com.example.be.repository.DotGiamGiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerLandingServiceImplTest {

    @Mock private CustomerLandingRepository landingRepository;
    @Mock private CustomerSanPhamChiTietRepository chiTietSanPhamRepository;
    @Mock private CustomerSanPhamAnhChiTietRepository anhChiTietSanPhamRepository;
    @Mock private CustomerSanPhamChiTietDotGiamGiaRepository chiTietDotGiamGiaRepository;
    @Mock private DotGiamGiaRepository dotGiamGiaRepository;
    @Mock private CustomerSanPhamService sanPhamService;

    @InjectMocks
    private CustomerLandingServiceImpl service;

    @Test
    void getLandingFeatures_doesNotThrowWhenFewerThanEightItems() {
        CustomerProductFormOptionsResponse emptyOptions = CustomerProductFormOptionsResponse.builder()
                .thuongHieus(List.of())
                .chatLieus(List.of())
                .mucDichChays(List.of())
                .xuatXus(List.of())
                .build();
        when(sanPhamService.getFormOptions()).thenReturn(emptyOptions);

        List<List<CustomerLandingFeatureItemResponse>> columns = service.getLandingFeatures();
        assertEquals(6, columns.size());
        for (List<CustomerLandingFeatureItemResponse> col : columns) {
            assertEquals(9, col.size());
        }
    }

    @Test
    void getFlashSale_returnsNullWhenNoneActive() {
        when(dotGiamGiaRepository.findActiveOrUpcomingFlashSales(anyLong())).thenReturn(List.of());
        CustomerLandingFlashSaleResponse res = service.getFlashSale();
        assertNull(res);
    }
}
