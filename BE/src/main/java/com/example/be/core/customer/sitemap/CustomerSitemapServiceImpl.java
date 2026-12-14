package com.example.be.core.customer.sitemap;

import com.example.be.entity.BaiVietTinTuc;
import com.example.be.entity.SanPham;
import com.example.be.infrastructure.constants.TrangThai;
import com.example.be.repository.BaiVietTinTucRepository;
import com.example.be.repository.SanPhamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerSitemapServiceImpl implements CustomerSitemapService {

    private final SanPhamRepository sanPhamRepository;
    private final BaiVietTinTucRepository baiVietTinTucRepository;

    @Override
    public String buildProductSitemapXml(String publicUrl) {
        List<SanPham> products = sanPhamRepository.findAllByXoaMemFalseAndTrangThai(TrangThai.DANG_HOAT_DONG);
        List<BaiVietTinTuc> articles = baiVietTinTucRepository.findByHienThiTrueOrderByNgayTaoDesc();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.of("UTC"));
        String origin = publicUrl != null ? publicUrl.replaceAll("/+$", "") : "";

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
