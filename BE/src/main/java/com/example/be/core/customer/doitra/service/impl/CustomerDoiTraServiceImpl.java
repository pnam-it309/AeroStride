package com.example.be.core.customer.doitra.service.impl;

import com.example.be.core.customer.doitra.model.request.CustomerDoiTraRequest;
import com.example.be.core.customer.doitra.service.CustomerDoiTraService;
import com.example.be.entity.ChiTietSanPham;
import com.example.be.entity.HoaDon;
import com.example.be.entity.HoaDonChiTiet;
import com.example.be.entity.KhachHang;
import com.example.be.entity.YeuCauDoiTra;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import com.example.be.repository.ChiTietSanPhamRepository;
import com.example.be.repository.HoaDonRepository;
import com.example.be.repository.KhachHangRepository;
import com.example.be.repository.YeuCauDoiTraRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerDoiTraServiceImpl implements CustomerDoiTraService {

    private final YeuCauDoiTraRepository yeuCauDoiTraRepository;
    private final HoaDonRepository hoaDonRepository;
    private final KhachHangRepository khachHangRepository;
    private final ChiTietSanPhamRepository chiTietSanPhamRepository;

    @Override
    @Transactional
    public Map<String, Object> createRequest(Map<String, Object> body, String username) {
        if (body == null) {
            throw new BusinessException("Dữ liệu yêu cầu không hợp lệ.");
        }
        int parsedQty = 1;
        if (body.get("soLuong") != null) {
            try {
                parsedQty = Integer.parseInt(String.valueOf(body.get("soLuong")));
            } catch (NumberFormatException e) {
                throw new BusinessException("Số lượng đổi/trả không hợp lệ.");
            }
        }
        CustomerDoiTraRequest dto = CustomerDoiTraRequest.builder()
                .idHoaDon(body.get("idHoaDon") != null ? String.valueOf(body.get("idHoaDon")) : null)
                .idChiTietSanPham(body.get("idChiTietSanPham") != null ? String.valueOf(body.get("idChiTietSanPham")) : null)
                .loaiYeuCau(body.get("loaiYeuCau") != null ? String.valueOf(body.get("loaiYeuCau")) : "DOI_SIZE")
                .soLuong(parsedQty)
                .sizeMongMuon(body.get("sizeMongMuon") != null ? String.valueOf(body.get("sizeMongMuon")) : null)
                .lyDo(body.get("lyDo") != null ? String.valueOf(body.get("lyDo")) : "")
                .build();
        return createRequest(dto, username);
    }

    @Override
    @Transactional
    public Map<String, Object> createRequest(CustomerDoiTraRequest request, String username) {
        if (request == null || request.getIdHoaDon() == null || request.getIdHoaDon().isBlank()) {
            throw new BusinessException("Thiếu mã hóa đơn.");
        }

        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));

        String idHoaDon = request.getIdHoaDon().trim();
        HoaDon hd = hoaDonRepository.findById(idHoaDon)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng.", HttpStatus.NOT_FOUND));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(kh.getId())) {
            throw new BusinessException("Bạn không có quyền gửi yêu cầu cho đơn hàng này.", HttpStatus.FORBIDDEN);
        }
        if (hd.getTrangThai() != OrderStatus.HOAN_THANH) {
            throw new BusinessException("Chỉ có thể yêu cầu đổi size / trả hàng đối với đơn hàng đã HOÀN THÀNH.");
        }

        String loaiYeuCau = request.getLoaiYeuCau() != null ? request.getLoaiYeuCau().trim() : "DOI_SIZE";
        if (!"DOI_SIZE".equals(loaiYeuCau) && !"TRA_HANG".equals(loaiYeuCau)) {
            throw new BusinessException("Loại yêu cầu không hợp lệ (DOI_SIZE hoặc TRA_HANG).");
        }

        String lyDo = request.getLyDo() != null ? request.getLyDo().trim() : "";
        if (lyDo.length() < 5) {
            throw new BusinessException("Vui lòng nhập lý do đổi/trả (tối thiểu 5 ký tự).");
        }

        int soLuong = request.getSoLuong() != null ? request.getSoLuong() : 1;
        if (soLuong < 1) {
            throw new BusinessException("Số lượng đổi/trả phải tối thiểu là 1.");
        }

        String sizeMongMuon = request.getSizeMongMuon() != null ? request.getSizeMongMuon().trim() : null;
        if (sizeMongMuon != null && sizeMongMuon.isEmpty()) {
            sizeMongMuon = null;
        }

        String variantId = request.getIdChiTietSanPham() != null ? request.getIdChiTietSanPham().trim() : null;
        if (variantId != null && variantId.isEmpty()) {
            variantId = null;
        }

        if ("DOI_SIZE".equals(loaiYeuCau)) {
            if (variantId == null) {
                throw new BusinessException("Vui lòng chọn sản phẩm cụ thể khi yêu cầu đổi size.");
            }
            if (sizeMongMuon == null) {
                throw new BusinessException("Vui lòng chọn kích thước mong muốn khi yêu cầu đổi size.");
            }
        }

        Set<HoaDonChiTiet> orderItems = hd.getListsHoaDonChiTiet();
        ChiTietSanPham ctsp = null;
        int purchasedQtyForScope = Integer.MAX_VALUE;

        if (variantId != null) {
            if (orderItems == null || orderItems.isEmpty()) {
                throw new BusinessException("Đơn hàng không có chi tiết sản phẩm để đối chiếu.");
            }
            String targetVariantId = variantId;
            List<HoaDonChiTiet> matchingItems = orderItems.stream()
                    .filter(item -> item.getChiTietSanPham() != null && targetVariantId.equals(item.getChiTietSanPham().getId()))
                    .toList();
            if (matchingItems.isEmpty()) {
                throw new BusinessException("Sản phẩm được chọn không nằm trong đơn hàng này.");
            }
            purchasedQtyForScope = matchingItems.stream()
                    .mapToInt(item -> item.getSoLuong() != null ? item.getSoLuong() : 0)
                    .sum();
            ctsp = matchingItems.get(0).getChiTietSanPham();
            if (ctsp == null) {
                ctsp = chiTietSanPhamRepository.findById(targetVariantId).orElse(null);
            }
            if ("DOI_SIZE".equals(loaiYeuCau) && ctsp != null) {
                if (ctsp.getKichThuoc() != null && ctsp.getKichThuoc().getTen() != null
                        && sizeMongMuon.equalsIgnoreCase(ctsp.getKichThuoc().getTen().trim())) {
                    throw new BusinessException("Kích thước mong muốn phải khác kích thước hiện tại của sản phẩm.");
                }
                if (ctsp.getSanPham() != null && ctsp.getSanPham().getId() != null) {
                    List<ChiTietSanPham> productVariants = chiTietSanPhamRepository.findAllBySanPhamId(ctsp.getSanPham().getId());
                    if (productVariants != null && !productVariants.isEmpty()) {
                        String originalColorId = ctsp.getMauSac() != null ? ctsp.getMauSac().getId() : null;
                        String desired = sizeMongMuon;
                        boolean hasMatchingSize = productVariants.stream()
                                .filter(v -> !Boolean.TRUE.equals(v.getXoaMem()))
                                .filter(v -> v.getKichThuoc() != null && v.getKichThuoc().getTen() != null
                                        && desired.equalsIgnoreCase(v.getKichThuoc().getTen().trim()))
                                .anyMatch(v -> originalColorId == null
                                        || (v.getMauSac() != null && originalColorId.equals(v.getMauSac().getId())));
                        if (!hasMatchingSize) {
                            throw new BusinessException("Kích thước mong muốn (" + desired + ") không khả dụng cho sản phẩm này.");
                        }
                    }
                }
            }
        } else if (orderItems != null && !orderItems.isEmpty()) {
            purchasedQtyForScope = orderItems.stream()
                    .mapToInt(item -> item.getSoLuong() != null ? item.getSoLuong() : 0)
                    .sum();
        }

        if (soLuong > purchasedQtyForScope) {
            throw new BusinessException("Số lượng yêu cầu (" + soLuong + ") vượt quá số lượng đã mua (" + purchasedQtyForScope + ").");
        }

        List<YeuCauDoiTra> existingRequests = yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc(idHoaDon);
        if (existingRequests != null && !existingRequests.isEmpty()) {
            String finalVariantId = variantId;
            boolean hasPendingDuplicate = existingRequests.stream()
                    .filter(r -> "CHO_DUYET".equals(r.getTrangThaiXuLy()))
                    .anyMatch(r -> {
                        if (finalVariantId == null || r.getChiTietSanPham() == null) {
                            return true;
                        }
                        return finalVariantId.equals(r.getChiTietSanPham().getId());
                    });
            if (hasPendingDuplicate) {
                throw new BusinessException("Đã có yêu cầu đổi/trả đang chờ duyệt cho sản phẩm/đơn hàng này.");
            }

            int alreadyApprovedQty = existingRequests.stream()
                    .filter(r -> "DA_DUYET".equals(r.getTrangThaiXuLy()))
                    .filter(r -> finalVariantId == null || r.getChiTietSanPham() == null
                            || finalVariantId.equals(r.getChiTietSanPham().getId()))
                    .mapToInt(r -> r.getSoLuong() != null ? r.getSoLuong() : 0)
                    .sum();
            if (alreadyApprovedQty + soLuong > purchasedQtyForScope) {
                throw new BusinessException("Tổng số lượng đã duyệt và yêu cầu mới vượt quá số lượng đã mua.");
            }
        }

        YeuCauDoiTra saved = yeuCauDoiTraRepository.save(YeuCauDoiTra.builder()
                .hoaDon(hd)
                .khachHang(kh)
                .chiTietSanPham(ctsp)
                .loaiYeuCau(loaiYeuCau)
                .soLuong(soLuong)
                .sizeMongMuon(sizeMongMuon)
                .lyDo(lyDo)
                .trangThaiXuLy("CHO_DUYET")
                .build());

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("trangThaiXuLy", saved.getTrangThaiXuLy());
        res.put("loaiYeuCau", saved.getLoaiYeuCau());
        res.put("soLuong", saved.getSoLuong());
        return res;
    }

    @Override
    public List<Map<String, Object>> getByOrder(String orderId, String username) {
        KhachHang kh = khachHangRepository.findByTenTaiKhoan(username)
                .orElseThrow(() -> new BusinessException("Không tìm thấy thông tin khách hàng.", HttpStatus.NOT_FOUND));
        HoaDon hd = hoaDonRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đơn hàng.", HttpStatus.NOT_FOUND));
        if (hd.getKhachHang() == null || !hd.getKhachHang().getId().equals(kh.getId())) {
            throw new BusinessException("Bạn không có quyền xem yêu cầu đổi/trả của đơn hàng này.", HttpStatus.FORBIDDEN);
        }

        List<YeuCauDoiTra> list = yeuCauDoiTraRepository.findByHoaDonIdOrderByNgayTaoDesc(orderId);
        return list.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("idChiTietSanPham", r.getChiTietSanPham() != null ? r.getChiTietSanPham().getId() : null);
            m.put("loaiYeuCau", r.getLoaiYeuCau());
            m.put("soLuong", r.getSoLuong());
            m.put("sizeMongMuon", r.getSizeMongMuon());
            m.put("lyDo", r.getLyDo());
            m.put("trangThaiXuLy", r.getTrangThaiXuLy());
            m.put("ghiChuAdmin", r.getGhiChuAdmin());
            m.put("ngayTao", r.getNgayTao());
            return m;
        }).toList();
    }
}
