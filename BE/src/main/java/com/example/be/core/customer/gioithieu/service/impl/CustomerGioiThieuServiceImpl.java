package com.example.be.core.customer.gioithieu.service.impl;

import com.example.be.core.customer.gioithieu.service.CustomerGioiThieuService;
import com.example.be.entity.DanhGiaSanPham;
import com.example.be.repository.DanhGiaSanPhamRepository;
import com.example.be.repository.NhanVienRepository;
import com.example.be.repository.SanPhamRepository;
import com.example.be.repository.ThuongHieuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerGioiThieuServiceImpl implements CustomerGioiThieuService {

    private final SanPhamRepository sanPhamRepository;
    private final ThuongHieuRepository thuongHieuRepository;
    private final NhanVienRepository nhanVienRepository;

    @Autowired(required = false)
    private DanhGiaSanPhamRepository danhGiaSanPhamRepository;

    @Override
    public Map<String, Object> getAboutStats() {
        long totalProducts = sanPhamRepository.count();
        long totalBrands = thuongHieuRepository.count();
        int totalStores = getStoreBranches().size();

        String satisfactionRate = computeRealSatisfactionRate();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalProducts", totalProducts);
        stats.put("totalBrands", totalBrands);
        stats.put("totalStores", totalStores);
        stats.put("satisfactionRate", satisfactionRate);
        return stats;
    }

    private String computeRealSatisfactionRate() {
        if (danhGiaSanPhamRepository == null) {
            return "0%";
        }
        List<DanhGiaSanPham> reviews = danhGiaSanPhamRepository.findAll().stream()
                .filter(r -> r.getTrangThai() == DanhGiaSanPham.TrangThaiDanhGia.APPROVED && r.getDiemDanhGia() != null)
                .toList();
        if (reviews.isEmpty()) {
            return "0%";
        }
        long positive = reviews.stream().filter(r -> r.getDiemDanhGia() >= 4).count();
        double rate = (positive * 100.0) / reviews.size();
        return String.format(java.util.Locale.US, "%.1f%%", rate);
    }

    @Override
    public List<Map<String, Object>> getStoreBranches() {
        return List.of(
                Map.of(
                        "id", 1,
                        "name", "AeroStride Nam Từ Liêm (Flagship)",
                        "city", "Hà Nội",
                        "address", "21A Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội",
                        "phone", "0986 525 959",
                        "time", "08:00 - 22:00"
                ),
                Map.of(
                        "id", 2,
                        "name", "AeroStride Hai Bà Trưng",
                        "city", "Hà Nội",
                        "address", "456 Phố Huế, Phường Phạm Đình Hổ, Hai Bà Trưng, Hà Nội",
                        "phone", "024 8765 4321",
                        "time", "08:00 - 22:00"
                ),
                Map.of(
                        "id", 3,
                        "name", "AeroStride Quận 1",
                        "city", "TP. Hồ Chí Minh",
                        "address", "789 Nguyễn Trãi, Phường Bến Thành, Quận 1, TP. HCM",
                        "phone", "028 9999 8888",
                        "time", "08:30 - 22:30"
                ),
                Map.of(
                        "id", 4,
                        "name", "AeroStride Gò Vấp",
                        "city", "TP. Hồ Chí Minh",
                        "address", "101 Phan Văn Trị, Phường 10, Gò Vấp, TP. HCM",
                        "phone", "028 7777 6666",
                        "time", "08:30 - 22:30"
                ),
                Map.of(
                        "id", 5,
                        "name", "AeroStride Hải Châu",
                        "city", "Đà Nẵng",
                        "address", "202 Lê Duẩn, Phường Hải Châu 1, Hải Châu, Đà Nẵng",
                        "phone", "023 5555 4444",
                        "time", "08:00 - 21:30"
                )
        );
    }

    @Override
    public List<Map<String, Object>> getLeadershipTeam() {
        Pageable pageable = PageRequest.of(0, 5, Sort.by(Sort.Direction.ASC, "ngayTao"));
        var nhanViens = nhanVienRepository.findAll(pageable).getContent();

        String[] defaultRoles = {
            "Nhà Sáng Lập & Tổng Giám Đốc (CEO)",
            "Giám Đốc Điều Hành & Vận Hành (COO)",
            "Giám Đốc Công Nghệ (CTO)",
            "Giám Đốc Marketing & Phát Triển (CMO)",
            "Giám Đốc Trải Nghiệm Khách Hàng (CXO)"
        };

        String[] defaultQuotes = {
            "Mỗi bước chạy của khách hàng là động lực để AeroStride hoàn thiện và vươn xa.",
            "Tối ưu vận hành và trải nghiệm mua sắm hoàn hảo là kim chỉ nam trong mọi hành động.",
            "Công nghệ và AI sẽ định hình lại tương lai của ngành thời trang thể thao Việt Nam.",
            "Lan tỏa tinh thần thể thao và lối sống tích cực đến hàng triệu bạn trẻ.",
            "Sự hài lòng tuyệt đối của khách hàng là thước đo giá trị lớn nhất của chúng tôi."
        };

        String[] defaultImages = {
            "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&q=80&w=600",
            "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?auto=format&fit=crop&q=80&w=600",
            "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?auto=format&fit=crop&q=80&w=600",
            "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?auto=format&fit=crop&q=80&w=600",
            "https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?auto=format&fit=crop&q=80&w=600"
        };

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < nhanViens.size(); i++) {
            var nv = nhanViens.get(i);
            if (Boolean.TRUE.equals(nv.getXoaMem())) {
                continue;
            }
            Map<String, Object> map = new HashMap<>();
            map.put("id", nv.getId());
            map.put("name", nv.getTen() != null ? nv.getTen() : "Quản lý " + (i + 1));

            String roleName = nv.getPhanQuyen() != null && nv.getPhanQuyen().getTen() != null
                    ? nv.getPhanQuyen().getTen()
                    : defaultRoles[i % defaultRoles.length];
            map.put("role", roleName);

            String img = nv.getHinhAnh();
            if (img == null || img.isBlank()) {
                img = defaultImages[i % defaultImages.length];
            }
            map.put("image", img);
            map.put("quote", defaultQuotes[i % defaultQuotes.length]);
            result.add(map);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getBrandList() {
        var brands = thuongHieuRepository.findAll(Sort.by(Sort.Direction.ASC, "ten"));

        Map<String, String> defaultBrandImages = new HashMap<>();
        defaultBrandImages.put("NIKE", "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("ADIDAS", "https://images.unsplash.com/photo-1587563871167-1ee9c731aefb?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("PUMA", "https://images.unsplash.com/photo-1608231387042-66d1773070a5?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("NEW BALANCE", "https://images.unsplash.com/photo-1539185441755-769473a23570?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("CONVERSE", "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("KAMITO", "https://images.unsplash.com/photo-1552346154-21d32810aba3?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("MIZUNO", "https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("ASICS", "https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("MOLTEN", "https://images.unsplash.com/photo-1519766304817-4f37bda74a29?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("DONG LUC", "https://images.unsplash.com/photo-1579338559194-a162d19bf842?auto=format&fit=crop&q=80&w=600");
        defaultBrandImages.put("ĐỘNG LỰC", "https://images.unsplash.com/photo-1579338559194-a162d19bf842?auto=format&fit=crop&q=80&w=600");

        Map<String, String> defaultBrandLogos = new HashMap<>();
        defaultBrandLogos.put("NIKE", "https://upload.wikimedia.org/wikipedia/commons/a/a6/Logo_NIKE.svg");
        defaultBrandLogos.put("ADIDAS", "https://upload.wikimedia.org/wikipedia/commons/2/20/Adidas_Logo.svg");
        defaultBrandLogos.put("PUMA", "https://upload.wikimedia.org/wikipedia/en/d/dc/Puma_complete_logo.svg");
        defaultBrandLogos.put("NEW BALANCE", "https://upload.wikimedia.org/wikipedia/commons/e/ea/New_Balance_logo.svg");
        defaultBrandLogos.put("CONVERSE", "https://upload.wikimedia.org/wikipedia/commons/3/30/Converse_logo.svg");
        defaultBrandLogos.put("MIZUNO", "https://upload.wikimedia.org/wikipedia/commons/c/c9/Mizuno_logo.svg");
        defaultBrandLogos.put("ASICS", "https://upload.wikimedia.org/wikipedia/commons/b/b1/Asics_Logo.svg");
        defaultBrandLogos.put("KAMITO", "https://kamito.vn/images/logo.png");
        defaultBrandLogos.put("MOLTEN", "https://upload.wikimedia.org/wikipedia/commons/8/87/Molten_Corporation_logo.svg");
        defaultBrandLogos.put("DONG LUC", "https://dongluc.vn/images/logo.png");
        defaultBrandLogos.put("ĐỘNG LỰC", "https://dongluc.vn/images/logo.png");

        String genericShoeImg = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&q=80&w=600";
        String genericLogo = "https://upload.wikimedia.org/wikipedia/commons/a/a6/Logo_NIKE.svg";

        List<Map<String, Object>> result = new ArrayList<>();
        for (var b : brands) {
            if (Boolean.TRUE.equals(b.getXoaMem())) continue;

            Map<String, Object> map = new HashMap<>();
            map.put("id", b.getId());
            map.put("name", b.getTen());
            map.put("ma", b.getMa());

            String upperName = b.getTen() != null ? b.getTen().toUpperCase().trim() : "";
            map.put("image", defaultBrandImages.getOrDefault(upperName, genericShoeImg));
            map.put("logo", defaultBrandLogos.getOrDefault(upperName, genericLogo));
            result.add(map);
        }
        return result;
    }
}
