package com.example.be.core.customer.sitemap;

import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.constants.RoutesConstant;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.repository.BaiVietTinTucRepository;
import com.example.be.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping(RoutesConstant.CUSTOMER_SITEMAP)
@RequiredArgsConstructor
public class CustomerSitemapController {

    private final SanPhamRepository sanPhamRepository;
    private final BaiVietTinTucRepository baiVietTinTucRepository;

    /**
     * Origin of the public storefront - /product/{id} is a Vue route, so this is the
     * frontend host, not the API host. Field injection rather than a constructor arg
     * because @RequiredArgsConstructor would not carry the @Value onto the parameter.
     */
    @Value("${app.public_url}")
    private String publicUrl;

    @GetMapping(value = "/products.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String getProductSitemap() {
        List<SanPham> products = sanPhamRepository.findAllByXoaMemFalseAndTrangThai(TrangThai.DANG_HOAT_DONG);
        List<BaiVietTinTuc> articles = baiVietTinTucRepository.findByHienThiTrueOrderByNgayTaoDesc();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("UTC"));

        // Trailing slashes would otherwise produce "https://host//product/1".
        String origin = publicUrl.replaceAll("/+$", "");

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        for (SanPham p : products) {
            String url = escapeXml(origin + "/product/" + p.getId());
            long timestamp = p.getNgayCapNhat() != null ? p.getNgayCapNhat() : (p.getNgayTao() != null ? p.getNgayTao() : System.currentTimeMillis());
            String lastMod = formatter.format(Instant.ofEpochMilli(timestamp));

            xml.append("  <url>\n");
            xml.append("    <loc>").append(url).append("</loc>\n");
            xml.append("    <lastmod>").append(lastMod).append("</lastmod>\n");
            xml.append("    <changefreq>weekly</changefreq>\n");
            xml.append("    <priority>0.8</priority>\n");
            xml.append("  </url>\n");
        }

        for (BaiVietTinTuc article : articles) {
            String url = escapeXml(origin + "/tin-tuc/" + article.getId());
            long timestamp = article.getNgayCapNhat() != null ? article.getNgayCapNhat() : (article.getNgayTao() != null ? article.getNgayTao() : System.currentTimeMillis());
            String lastMod = formatter.format(Instant.ofEpochMilli(timestamp));

            xml.append("  <url>\n");
            xml.append("    <loc>").append(url).append("</loc>\n");
            xml.append("    <lastmod>").append(lastMod).append("</lastmod>\n");
            xml.append("    <changefreq>weekly</changefreq>\n");
            xml.append("    <priority>0.7</priority>\n");
            xml.append("  </url>\n");
        }

        xml.append("</urlset>");
        return xml.toString();
    }

    private String escapeXml(String input) {
        if (input == null) return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
