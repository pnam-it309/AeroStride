package com.example.be.core.admin.danhgia.model.response;

import com.example.be.entity.DanhGiaSanPham;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminDanhGiaResponse {
    private String id;
    private String tenKhachHang;
    private String soDienThoai;
    private String tenSanPham;
    private String hinhAnhSanPham;
    private Integer diemDanhGia;
    private String noiDung;
    private String hinhAnhDanhGia;
    private String videoDanhGia;
    private DanhGiaSanPham.TrangThaiDanhGia trangThai;
    private Long ngayTao;
    private String phanHoiShop;
    private Long ngayPhanHoi;
    private String nguoiPhanHoi;

    public AdminDanhGiaResponse(DanhGiaSanPham entity) {
        this.id = entity.getId();
        if (entity.getKhachHang() != null) {
            this.tenKhachHang = entity.getKhachHang().getTen();
            this.soDienThoai = entity.getKhachHang().getSdt();
        } else if (entity.getHoaDon() != null) {
            this.tenKhachHang = entity.getHoaDon().getTenNguoiNhan();
            this.soDienThoai = entity.getHoaDon().getSoDienThoaiNguoiNhan();
        }
        if (entity.getSanPham() != null) {
            this.tenSanPham = entity.getSanPham().getTen();
            this.hinhAnhSanPham = entity.getSanPham().getHinhAnh();
        }
        this.diemDanhGia = entity.getDiemDanhGia();
        this.noiDung = entity.getNoiDung();
        this.hinhAnhDanhGia = entity.getHinhAnh();
        this.videoDanhGia = entity.getVideo();
        this.trangThai = entity.getTrangThai();
        this.ngayTao = entity.getNgayTao();
        this.phanHoiShop = entity.getPhanHoiShop();
        this.ngayPhanHoi = entity.getNgayPhanHoi();
        this.nguoiPhanHoi = entity.getNguoiPhanHoi();
    }
}
