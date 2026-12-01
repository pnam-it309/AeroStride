package com.example.be.core.customer.backinstock.service;

import com.example.be.core.notification.EmailService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.ThongBaoCoHang;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.ThongBaoCoHangRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BackInStockService {

    private final ThongBaoCoHangRepository thongBaoRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;
    private final EmailService emailService;

    @Value("${app.frontend_url:https://aerostride.vn}")
    private String frontendUrl;

    @Transactional
    public void subscribe(String rawEmail, String idChiTietSanPham) {
        if (rawEmail == null || rawEmail.isBlank() || !rawEmail.contains("@")) {
            throw new BusinessException("Vui lòng nhập địa chỉ email hợp lệ.");
        }
        if (idChiTietSanPham == null || idChiTietSanPham.isBlank()) {
            throw new BusinessException("Vui lòng chọn màu sắc và kích cỡ cần theo dõi.");
        }
        String email = rawEmail.trim().toLowerCase();
        ChiTietSanPham ctsp = chiTietSanPhamRepository.findById(idChiTietSanPham)
                .orElseThrow(() -> new BusinessException("Không tìm thấy biến thể sản phẩm."));

        if (ctsp.getSoLuong() != null && ctsp.getSoLuong() > 0) {
            throw new BusinessException("Size này hiện vẫn đang còn hàng (" + ctsp.getSoLuong() + " đôi), bạn có thể đặt mua ngay!");
        }
        if (thongBaoRepository.existsByEmailIgnoreCaseAndChiTietSanPhamIdAndDaGuiFalse(email, idChiTietSanPham)) {
            throw new BusinessException("Email này đã được đăng ký nhận thông báo cho size đang chọn rồi.");
        }

        thongBaoRepository.save(ThongBaoCoHang.builder()
                .email(email)
                .chiTietSanPham(ctsp)
                .sanPham(ctsp.getSanPham())
                .tenKichThuoc(ctsp.getKichThuoc() != null ? ctsp.getKichThuoc().getTen() : null)
                .tenMauSac(ctsp.getMauSac() != null ? ctsp.getMauSac().getTen() : null)
                .daGui(false)
                .build());
    }

    @Transactional
    public int notifySubscribersIfBackInStock(ChiTietSanPham ctsp) {
        if (ctsp == null || ctsp.getId() == null || ctsp.getSoLuong() == null || ctsp.getSoLuong() <= 0) {
            return 0;
        }
        List<ThongBaoCoHang> subscribers = thongBaoRepository.findByChiTietSanPhamIdAndDaGuiFalse(ctsp.getId());
        if (subscribers.isEmpty()) {
            return 0;
        }

        String tenSp = ctsp.getSanPham() != null ? ctsp.getSanPham().getTen() : "Sản phẩm AeroStride";
        String color = ctsp.getMauSac() != null ? ctsp.getMauSac().getTen() : "";
        String size = ctsp.getKichThuoc() != null ? ctsp.getKichThuoc().getTen() : "";
        String variantLabel = (color + " / " + size).trim();
        String productUrl = ctsp.getSanPham() != null
                ? frontendUrl + "/product/" + ctsp.getSanPham().getId()
                : frontendUrl;

        int sent = 0;
        long now = System.currentTimeMillis();
        for (ThongBaoCoHang sub : subscribers) {
            try {
                emailService.guiEmailCoHangLai(sub.getEmail(), tenSp, variantLabel, productUrl);
                sub.setDaGui(true);
                sub.setNgayGui(now);
                thongBaoRepository.save(sub);
                sent++;
            } catch (Exception e) {
                log.error("[BackInStock] Không thể gửi mail tới {}: {}", sub.getEmail(), e.getMessage());
            }
        }
        return sent;
    }
}
