package com.example.be.core.notification;

import com.example.be.core.notification.dto.EmailRequest;

public interface EmailService {

    /**
     * Sends an HTML email based on a Thymeleaf template.
     * @param request The email request containing recipient, subject, template, and variables.
     */
    void sendHtmlEmail(EmailRequest request);

    /**
     * Sends a welcome email to a new user.
     * @param to Recipient email address.
     * @param name User's name.
     */
    void sendWelcomeEmail(String to, String name);

    /**
     * Sends account credentials email to a newly created KhachHang.
     * @param to          Recipient email.
     * @param tenKhachHang Customer's display name.
     * @param tenTaiKhoan  Generated username.
     * @param matKhau      Plain-text temporary password.
     */
    void guiEmailTaiKhoanKhachHang(String to, String tenKhachHang,
                                   String tenTaiKhoan, String matKhau);

    /**
     * Sends account credentials email to a newly created NhanVien.
     * @param to          Recipient email.
     * @param tenNhanVien Employee's display name.
     * @param tenTaiKhoan Generated username.
     * @param matKhau     Plain-text temporary password.
     * @param vaiTro      Role/position label.
     */
    void guiEmailTaiKhoanNhanVien(String to, String tenNhanVien,
                                  String tenTaiKhoan, String matKhau, String vaiTro);

    /**
     * Sends an order status-change notification to the customer.
     * @param to             Recipient email.
     * @param tenKhachHang   Customer's display name.
     * @param maHoaDon       Invoice code.
     * @param trangThaiLabel Human-readable new status label.
     * @param ghiChu         Optional note attached to the status change.
     */
    void guiEmailCapNhatTrangThaiHoaDon(String to, String tenKhachHang, String maHoaDon,
                                        String trangThaiLabel, String ghiChu);

    void guiEmailXacNhanDatHang(String to, String tenNguoiNhan, String maHoaDon,
                                String soDienThoai, String diaChi, String phuongThuc,
                                java.math.BigDecimal tamTinh, java.math.BigDecimal phiVanChuyen,
                                java.math.BigDecimal tienGiam, java.math.BigDecimal tongTien,
                                java.util.List<java.util.Map<String, Object>> items);

    void guiEmailVanChuyen(String to, String tenKhachHang, String maHoaDon,
                           String maVanDon, String donViVanChuyen, Long ngayGiaoDuKien, String linkTraCuu);

    void guiEmailChucMungSinhNhat(String to, String tenKhachHang, String maVoucher,
                                 String tenVoucher, java.math.BigDecimal giaTriGiam, String loaiGiam, Long ngayHetHan);

    void guiEmailOtpQuenMatKhau(String to, String displayName, String otpCode, int expireMinutes);

    void guiEmailCoHangLai(String to, String tenSanPham, String tenBienThe, String productUrl);
}
