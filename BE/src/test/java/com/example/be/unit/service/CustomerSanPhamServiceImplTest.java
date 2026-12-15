package com.example.be.unit.service;

import com.example.be.core.common.dto.PageResponse;
import com.example.be.core.customer.sanpham.model.request.CustomerSearchProductRequest;
import com.example.be.core.customer.sanpham.model.request.RecommendQuizRequest;
import com.example.be.core.customer.sanpham.model.response.CustomerProductDetailResponse;
import com.example.be.core.customer.sanpham.model.response.CustomerProductFormOptionsResponse;
import com.example.be.core.customer.sanpham.model.response.CustomerProductResponse;
import com.example.be.core.customer.sanpham.model.response.CustomerProductVariantStats;
import com.example.be.core.customer.sanpham.model.response.RecommendQuizResponse;
import com.example.be.core.customer.sanpham.repository.*;
import com.example.be.core.customer.sanpham.service.impl.CustomerSanPhamServiceImpl;
import com.example.be.entity.*;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.infrastructure.exceptions.ResourceNotFoundException;
import com.example.be.repository.HoaDonChiTietRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerSanPhamServiceImplTest {

    @Mock private CustomerSanPhamRepository customerSanPhamRepository;
    @Mock private CustomerSanPhamChiTietRepository customerSanPhamChiTietRepository;
    @Mock private CustomerSanPhamAnhChiTietRepository customerSanPhamAnhChiTietRepository;
    @Mock private CustomerSanPhamChiTietDotGiamGiaRepository customerSanPhamChiTietDotGiamGiaRepository;
    @Mock private HoaDonChiTietRepository hoaDonChiTietRepository;
    @Mock private CustomerSanPhamThuongHieuRepository thuongHieuRepository;
    @Mock private CustomerSanPhamXuatXuRepository xuatXuRepository;
    @Mock private CustomerSanPhamMucDichChayRepository mucDichChayRepository;
    @Mock private CustomerSanPhamCoGiayRepository coGiayRepository;
    @Mock private CustomerSanPhamChatLieuRepository chatLieuRepository;
    @Mock private CustomerSanPhamDeGiayRepository deGiayRepository;
    @Mock private CustomerSanPhamMauSacRepository mauSacRepository;
    @Mock private CustomerSanPhamKichThuocRepository kichThuocRepository;

    @InjectMocks
    private CustomerSanPhamServiceImpl service;

    @Test
    @SuppressWarnings("unchecked")
    void getProducts_sortsByJavaLevelPriceAndAttachesVariantStats() {
        SanPham sp1 = new SanPham();
        sp1.setId("sp-1");
        sp1.setMa("SP01");
        sp1.setTen("Alpha");
        sp1.setTrangThai(TrangThai.DANG_HOAT_DONG);

        SanPham sp2 = new SanPham();
        sp2.setId("sp-2");
        sp2.setMa("SP02");
        sp2.setTen("Beta");
        sp2.setTrangThai(TrangThai.DANG_HOAT_DONG);

        CustomerProductVariantStats st1 = new CustomerProductVariantStats("sp-1", 2L, 10L, new BigDecimal("2000000"), new BigDecimal("2200000"));
        CustomerProductVariantStats st2 = new CustomerProductVariantStats("sp-2", 1L, 5L, new BigDecimal("1000000"), new BigDecimal("1000000"));

        when(customerSanPhamRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sp1, sp2)));
        when(customerSanPhamChiTietRepository.summarizeBySanPhamIds(anyList())).thenReturn(List.of(st1, st2));
        when(customerSanPhamAnhChiTietRepository.findFirstVariantImagesBySanPhamIds(anyList()))
                .thenReturn(List.<Object[]>of(new Object[]{"sp-1", "img1.jpg"}));

        CustomerSearchProductRequest req = new CustomerSearchProductRequest();
        req.setSortBy("price_asc");

        PageResponse<CustomerProductResponse> page = service.getProducts(req);
        assertEquals(2, page.getContent().size());
        assertEquals("sp-2", page.getContent().get(0).getId());
        assertEquals("img1.jpg", page.getContent().get(1).getHinhAnh());
    }

    @Test
    void getProductDetail_returnsActiveVariantsOrThrowsWhenInactive() {
        SanPham inactive = new SanPham();
        inactive.setId("sp-off");
        inactive.setTrangThai(TrangThai.NGUNG_HOAT_DONG);
        when(customerSanPhamRepository.findByIdNotDeleted("sp-off")).thenReturn(Optional.of(inactive));
        assertThrows(ResourceNotFoundException.class, () -> service.getProductDetail("sp-off"));

        ThuongHieu th = new ThuongHieu();
        th.setId("th-1");
        th.setTen("Nike");
        SanPham active = new SanPham();
        active.setId("sp-1");
        active.setMa("SP01");
        active.setTen("Pegasus");
        active.setThuongHieu(th);
        active.setTrangThai(TrangThai.DANG_HOAT_DONG);

        MauSac ms = new MauSac();
        ms.setId("ms-1");
        ms.setTen("Đen");
        ms.setTrangThai(TrangThai.DANG_HOAT_DONG);
        ms.setXoaMem(false);
        KichThuoc kt = new KichThuoc();
        kt.setId("kt-1");
        kt.setTen("41");
        kt.setTrangThai(TrangThai.DANG_HOAT_DONG);
        kt.setXoaMem(false);

        ChiTietSanPham v = ChiTietSanPham.builder()
                .sanPham(active).mauSac(ms).kichThuoc(kt)
                .giaBan(new BigDecimal("1500000")).soLuong(4)
                .xoaMem(false)
                .build();
        v.setId("v-1");
        v.setTrangThai(TrangThai.DANG_HOAT_DONG);

        when(customerSanPhamRepository.findByIdNotDeleted("sp-1")).thenReturn(Optional.of(active));
        when(customerSanPhamChiTietRepository.findBySanPhamIdAndXoaMemFalseOrderByNgayTaoDesc("sp-1"))
                .thenReturn(List.of(v));
        when(customerSanPhamAnhChiTietRepository.findAllByChiTietSanPhamIdInAndXoaMemFalseOrderByHinhAnhDaiDienDescNgayTaoAsc(List.of("v-1")))
                .thenReturn(List.of());
        when(customerSanPhamChiTietDotGiamGiaRepository.findAllByChiTietSanPhamIdIn(List.of("v-1")))
                .thenReturn(List.of());
        when(hoaDonChiTietRepository.countSoldQuantityBySanPhamId("sp-1")).thenReturn(12);

        CustomerProductDetailResponse detail = service.getProductDetail("sp-1");
        assertEquals("Pegasus", detail.getTenSanPham());
        assertEquals(4, detail.getTotalStock());
        assertEquals(12, detail.getDaBan());
        assertEquals(List.of("41"), detail.getAvailableSizesByColor().get("Đen"));
    }

    @Test
    void getFormOptionsAndRecommendQuiz_returnExpectedOptionsAndSteps() {
        ThuongHieu th = new ThuongHieu();
        th.setId("th-1");
        th.setTen("Asics");
        th.setTrangThai(TrangThai.DANG_HOAT_DONG);
        when(thuongHieuRepository.findAll(any(Sort.class))).thenReturn(List.of(th));
        when(xuatXuRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(mucDichChayRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(coGiayRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(chatLieuRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(deGiayRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(mauSacRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(kichThuocRepository.findAll(any(Sort.class))).thenReturn(List.of());

        CustomerProductFormOptionsResponse opts = service.getFormOptions();
        assertEquals(1, opts.getThuongHieus().size());

        RecommendQuizRequest quizReq = new RecommendQuizRequest();
        quizReq.setAnswers(Map.of());
        RecommendQuizResponse step1 = service.getRecommendQuiz(quizReq);
        assertEquals("gioiTinh", step1.getNextQuestion().getKey());
    }
}
