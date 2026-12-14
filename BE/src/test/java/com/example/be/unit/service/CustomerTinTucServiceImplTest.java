package com.example.be.unit.service;

import com.example.be.core.customer.tintuc.model.request.CustomerBinhLuanRequest;
import com.example.be.core.customer.tintuc.model.response.CustomerTinTucResponse;
import com.example.be.core.customer.tintuc.service.impl.CustomerTinTucServiceImpl;
import com.example.be.entity.BaiVietTinTuc;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.BaiVietTinTucRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerTinTucServiceImplTest {

    @Mock
    private BaiVietTinTucRepository tinTucRepository;

    @InjectMocks
    private CustomerTinTucServiceImpl service;

    @Test
    void articlesAndCommentPersistProperly() {
        BaiVietTinTuc article = BaiVietTinTuc.builder()
                .tieuDe("Giày chạy bộ 2026")
                .danhMuc("Giới giày")
                .luotThich(10)
                .hienThi(true)
                .binhLuanJson("[]")
                .build();
        article.setId("art-1");

        when(tinTucRepository.findByHienThiTrueOrderByNgayTaoDesc()).thenReturn(List.of(article));
        assertEquals(1, service.getArticles("2026", null).size());

        when(tinTucRepository.findById("art-1")).thenReturn(Optional.of(article));
        assertEquals(11, service.likeArticle("art-1"));

        CustomerBinhLuanRequest commentReq = new CustomerBinhLuanRequest();
        commentReq.setName("Nam");
        commentReq.setText("Bài viết hữu ích");
        CustomerTinTucResponse.BinhLuanResponse comment = service.commentArticle("art-1", commentReq);
        assertEquals("Nam", comment.getName());
        assertTrue(article.getBinhLuanJson().contains("Bài viết hữu ích"));
        verify(tinTucRepository, times(2)).save(article);

        when(tinTucRepository.findById("missing")).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.getArticleById("missing"));
    }
}
