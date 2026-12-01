package com.example.be.core.customer.tintuc.controller;

import com.example.be.core.common.dto.ApiResponse;
import com.example.be.core.customer.tintuc.model.request.CustomerBinhLuanRequest;
import com.example.be.core.customer.tintuc.model.response.CustomerTinTucResponse;
import com.example.be.entity.BaiVietTinTuc;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.repository.BaiVietTinTucRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping(RoutesConstant.CUSTOMER_TIN_TUC)
@RequiredArgsConstructor
public class CustomerTinTucController {

    private final BaiVietTinTucRepository tinTucRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void seedDefaultArticlesIfEmpty() {
        try {
            if (tinTucRepository.count() > 0) {
                return;
            }
            seedOne(
                    "Xu hướng giày thể thao 2026: Lên ngôi của các tông màu Retro & Công nghệ Đệm khí",
                    "Giới giày",
                    "https://images.unsplash.com/photo-1608231387042-66d1773070a5?auto=format&fit=crop&q=80&w=800",
                    "15 Thg 07, 2026",
                    "Nguyễn Huy Đức",
                    128,
                    "Năm 2026 chứng kiến sự trở lại mạnh mẽ của các thiết kế thập niên 90 kết hợp với phối màu cổ điển cá tính.",
                    """
                    <p>Thời trang thể thao năm 2026 không chỉ xoay quanh sự tối giản mà đang trỗi dậy mạnh mẽ xu hướng <strong>Retro Vintage</strong> kết hợp công nghệ hiện đại.</p>
                    <h3>1. Sự thống trị của phối màu Pastel và Metallic</h3>
                    <p>Những gam màu nhẹ nhàng như xanh sage, kem ấm, kết hợp chi tiết xám bạc mang lại nét tương phản đầy thu hút.</p>
                    <h3>2. Đế giày dạng Bọt khí siêu nhẹ (Ultra Foam)</h3>
                    <p>Công nghệ đế bọt mật độ kép mới giúp hoàn trả lực tốt hơn 35% so với thế hệ tiền nhiệm, giảm tối đa chấn thương cho cổ chân.</p>
                    """,
                    List.of(new CustomerTinTucResponse.BinhLuanResponse("Minh Anh", "Phối màu retro đẹp xuất sắc, vừa làm đôi Pegasus màu này tuần trước!", "16/07/2026"))
            );
            seedOne(
                    "Khai trương cửa hàng flagship thứ 50 của AeroStride tại Đà Nẵng",
                    "Sự kiện",
                    "https://images.unsplash.com/photo-1497215842964-222b430dc094?auto=format&fit=crop&q=80&w=800",
                    "02 Thg 07, 2026",
                    "Hoàng Phương Nam",
                    254,
                    "Sự kiện đánh dấu cột mốc quan trọng trong quá trình phủ sóng toàn quốc với không gian trải nghiệm AI độc đáo.",
                    """
                    <p>AeroStride chính thức khai trương Cửa hàng Flagship rộng hơn 500m² tại trung tâm TP. Đà Nẵng tích hợp công nghệ AI tư vấn chọn size & dáng chân.</p>
                    """,
                    List.of(new CustomerTinTucResponse.BinhLuanResponse("Quốc Bảo", "Quá đỉnh! Sáng nay vừa qua trải nghiệm cực chuẩn.", "03/07/2026"))
            );
            seedOne(
                    "Black Friday Sớm: Giảm giá đến 50% toàn bộ siêu phẩm chạy bộ",
                    "Khuyến mãi",
                    "https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&q=80&w=800",
                    "28 Thg 06, 2026",
                    "Phí Thu Trang",
                    310,
                    "Cơ hội duy nhất trong năm để sở hữu những đôi giày chính hãng Nike, Adidas, Puma với mức giá ưu đãi.",
                    """
                    <p>Chương trình siêu ưu đãi chính thức bắt đầu từ ngày 28/06 đến 05/07 với mức giảm 20% đến 50% tại hệ thống AeroStride.</p>
                    """,
                    List.of()
            );
            seedOne(
                    "Bí kíp bảo quản và vệ sinh giày thể thao đúng cách trong mùa mưa",
                    "Bảo quản",
                    "https://images.unsplash.com/photo-1512374382149-233c42b6a83b?auto=format&fit=crop&q=80&w=800",
                    "20 Thg 06, 2026",
                    "Lê Thị Thu Huyền",
                    95,
                    "Đừng để những cơn mưa bất chợt làm hỏng đôi giày đắt tiền của bạn. Hãy bỏ túi ngay những mẹo đơn giản này.",
                    """
                    <p>Mùa mưa ẩm ướt là kẻ thù số một của chất liệu da lộn và vải dệt flyknit. Hãy dùng xịt chống nước Nano và phơi nơi thoáng gió thay vì sấy nóng.</p>
                    """,
                    List.of()
            );
        } catch (Exception e) {
            log.warn("Không thể khởi tạo dữ liệu tin tức mặc định: {}", e.getMessage());
        }
    }

    private void seedOne(String title, String category, String image, String date, String author, int likes, String excerpt, String content,
                         List<CustomerTinTucResponse.BinhLuanResponse> comments) {
        try {
            tinTucRepository.save(BaiVietTinTuc.builder()
                    .tieuDe(title)
                    .danhMuc(category)
                    .hinhAnh(image)
                    .ngayDang(date)
                    .tacGia(author)
                    .luotThich(likes)
                    .tomTat(excerpt)
                    .noiDung(content)
                    .binhLuanJson(objectMapper.writeValueAsString(comments))
                    .hienThi(true)
                    .build());
        } catch (Exception ignored) {
        }
    }

    private List<CustomerTinTucResponse.BinhLuanResponse> parseComments(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private CustomerTinTucResponse toResponse(BaiVietTinTuc a) {
        return CustomerTinTucResponse.builder()
                .id(a.getId())
                .title(a.getTieuDe())
                .category(a.getDanhMuc())
                .image(a.getHinhAnh())
                .date(a.getNgayDang())
                .author(a.getTacGia())
                .likes(a.getLuotThich() != null ? a.getLuotThich() : 0)
                .excerpt(a.getTomTat())
                .content(a.getNoiDung())
                .comments(parseComments(a.getBinhLuanJson()))
                .build();
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<CustomerTinTucResponse>>> getArticles(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {

        List<CustomerTinTucResponse> result = tinTucRepository.findByHienThiTrueOrderByNgayTaoDesc().stream()
                .map(this::toResponse)
                .filter(a -> category == null || category.equalsIgnoreCase("Tất cả") || (a.getCategory() != null && a.getCategory().equalsIgnoreCase(category)))
                .filter(a -> keyword == null || keyword.isBlank() ||
                        (a.getTitle() != null && a.getTitle().toLowerCase().contains(keyword.toLowerCase())) ||
                        (a.getExcerpt() != null && a.getExcerpt().toLowerCase().contains(keyword.toLowerCase())))
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<CustomerTinTucResponse>> getArticleById(@PathVariable String id) {
        BaiVietTinTuc article = tinTucRepository.findById(id).orElse(null);
        if (article == null || !Boolean.TRUE.equals(article.getHienThi())) {
            return ResponseEntity.badRequest().body(ApiResponse.error(404, "Không tìm thấy bài viết"));
        }
        return ResponseEntity.ok(ApiResponse.success(toResponse(article)));
    }

    @PostMapping("/{id}/like")
    @Transactional
    public ResponseEntity<ApiResponse<Integer>> likeArticle(@PathVariable String id) {
        BaiVietTinTuc article = tinTucRepository.findById(id).orElse(null);
        if (article == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error(400, "Bài viết không tồn tại"));
        }
        int nextLikes = (article.getLuotThich() != null ? article.getLuotThich() : 0) + 1;
        article.setLuotThich(nextLikes);
        tinTucRepository.save(article);
        return ResponseEntity.ok(ApiResponse.success(nextLikes, "Thả tim bài viết thành công!"));
    }

    @PostMapping("/{id}/comment")
    @Transactional
    public ResponseEntity<ApiResponse<CustomerTinTucResponse.BinhLuanResponse>> commentArticle(
            @PathVariable String id,
            @Valid @RequestBody CustomerBinhLuanRequest request) {
        BaiVietTinTuc article = tinTucRepository.findById(id).orElse(null);
        if (article == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error(400, "Bài viết không tồn tại"));
        }
        String name = (request.getName() != null && !request.getName().isBlank()) ? request.getName().trim() : "Bạn đọc AeroStride";
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        List<CustomerTinTucResponse.BinhLuanResponse> comments = parseComments(article.getBinhLuanJson());
        CustomerTinTucResponse.BinhLuanResponse comment = new CustomerTinTucResponse.BinhLuanResponse(name, request.getText().trim(), date);
        comments.add(comment);
        try {
            article.setBinhLuanJson(objectMapper.writeValueAsString(comments));
            tinTucRepository.save(article);
        } catch (Exception ignored) {
        }

        return ResponseEntity.ok(ApiResponse.success(comment, "Gửi bình luận thành công!"));
    }
}
