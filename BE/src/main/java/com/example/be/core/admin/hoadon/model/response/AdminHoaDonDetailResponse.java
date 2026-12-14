package com.example.be.core.admin.hoadon.model.response;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.List;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.OrderType;
import com.example.be.infrastructure.constants.DeliveryMethod;

@Getter
@Setter
@Builder
public class AdminHoaDonDetailResponse {
    private String id;
    private String maHoaDon;
    private OrderStatus trangThai;
    private OrderType orderType;
    private DeliveryMethod deliveryMethod;
    // Legacy field: FE va hoa don cu van doc/gui loaiDon; nguon chinh la orderType + deliveryMethod.
    private String loaiDon;
    private BigDecimal phiVanChuyen;
    private BigDecimal phiHoanHang;
    private BigDecimal tongTien;
    private BigDecimal tongTienSauGiam;
    private BigDecimal tienNguoiMua;
    private String tenNguoiNhan;
    private String diaChiNguoiNhan;
    private String soDienThoaiNguoiNhan;
    private Long ngayDuKienNhan;
    private String ghiChu;
    private Long ngayTao;
    private Long ngayCapNhat;
    private Long ngayThanhToan;

    // Hoàn phí
    private Boolean daHoanPhi;     // đã xác nhận hoàn tiền cho khách chưa
    private Boolean canHoanPhi;    // đơn có cần/được xác nhận hoàn phí không (trả trước & đã hủy/giảm tiền & chưa hoàn)
    private BigDecimal tienHoanTraTruoc; // Tiền hoàn trả trước khi giảm số lượng (nếu có)
    private BigDecimal phuPhiCanThu;     // Phụ phí phát sinh khi tăng số lượng (nếu có)

    // Sửa thông tin nhận hàng (tối đa 1 lần)
    private Boolean daSuaThongTin;
    private Boolean choPhepSuaThongTin;

    private String maPhieuGiamGia;
    private String tenPhieuGiamGia;

    private String tenKhachHang;
    private String maKhachHang;
    private String soDienThoaiKhachHang;
    private String emailKhachHang;
    private Long ngayTaoKhachHang;

    private String tenNhanVien;
    private String maNhanVien;

    private List<AdminHoaDonChiTietResponse> listsHoaDonChiTiet;
    private List<AdminLichSuHoaDonResponse> listsLichSuHoaDon;
    private List<AdminGiaoDichThanhToanResponse> listsGiaoDichThanhToan;
}
