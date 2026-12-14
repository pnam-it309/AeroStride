package com.example.be.core.customer.order.model.response;

import com.example.be.infrastructure.constants.DeliveryMethod;
import com.example.be.infrastructure.constants.OrderType;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderResponse {

    private String id;
    private String maHoaDon;
    private String trangThai;
    private String trangThaiDisplay;
    private BigDecimal tongTien;
    private BigDecimal phiVanChuyen;
    private BigDecimal tongTienSauGiam;
    private BigDecimal tienGiam;
    private String diaChiNguoiNhan;
    private String soDienThoaiNguoiNhan;
    private String tenNguoiNhan;
    private String emailNguoiNhan;
    private String ghiChu;
    private OrderType orderType;
    private DeliveryMethod deliveryMethod;
    // Legacy field: FE va hoa don cu van doc/gui loaiDon; nguon chinh la orderType + deliveryMethod.
    private String loaiDon;
    private String phuongThucThanhToan;
    private Long ngayTao;
    private Long ngayCapNhat;
    private Long ngayDuKienNhan;

    // Phương thức thanh toán có phải tiền mặt (COD) hay không
    private boolean laTienMat;
    // Khách có được phép sửa thông tin nhận hàng (sđt, địa chỉ) không
    private boolean choPhepSuaThongTin;
    // Đã sửa thông tin nhận hàng 1 lần rồi
    private boolean daSuaThongTin;
    // Khách có được phép sửa số lượng sản phẩm không
    private boolean choPhepSuaSanPham;
    // Khách có được phép hủy đơn không
    private boolean choPhepHuy;
    // Trạng thái đã hoàn tất thanh toán tiền chưa
    private boolean daThanhToan;
    // Đơn chuyển khoản chưa thanh toán -> cho phép thanh toán lại qua VNPay
    private boolean choPhepThanhToanLai;
    // Tiền hoàn trả trước khi giảm số lượng (nếu có)
    private BigDecimal tienHoanTraTruoc;
    // Phụ phí phát sinh khi tăng số lượng (nếu có)
    private BigDecimal phuPhiCanThu;

    // Voucher info
    private String tenVoucher;
    private String maVoucher;

    private List<OrderItemResponse> items;
    private List<OrderStatusHistory> lichSuTrangThai;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemResponse {
        private String id;
        private String idChiTietSanPham;
        private String idSanPham;
        private String tenSanPham;
        private String hinhAnh;
        private String tenMauSac;
        private String tenKichThuoc;
        private BigDecimal donGia;       // Đơn giá đã chốt trên đơn
        private BigDecimal giaHienTai;   // Giá bán hiện tại (để phát hiện đổi giá)
        private Integer phanTramGiam;
        private Integer soLuong;
        private BigDecimal thanhTien;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderStatusHistory {
        private String trangThai;
        private String trangThaiDisplay;
        private Long thoiGian;
        private String ghiChu;
    }

    // Helper to map OrderStatus enum to display string
    public static String mapTrangThaiDisplay(String trangThai) {
        return switch (trangThai) {
            case "CHO_XAC_NHAN" -> "Chờ xác nhận";
            case "XAC_NHAN" -> "Đã xác nhận";
            case "CHO_GIAO" -> "Chờ giao hàng";
            case "DANG_GIAO" -> "Đang giao hàng";
            case "HOAN_THANH" -> "Hoàn thành";
            case "DA_HUY" -> "Đã hủy";
            case "HOAN_DON" -> "Hoàn đơn";
            default -> trangThai;
        };
    }
}
