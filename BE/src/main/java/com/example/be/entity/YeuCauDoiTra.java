package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "yeu_cau_doi_tra")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class YeuCauDoiTra extends PrimaryEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_hoa_don", nullable = false)
    @JsonIgnoreProperties({"listsHoaDonChiTiet", "listsLichSuHoaDon", "listsGiaoDichThanhToan"})
    private HoaDon hoaDon;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang")
    @JsonIgnoreProperties({"diaChi"})
    private KhachHang khachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_chi_tiet_san_pham")
    private ChiTietSanPham chiTietSanPham;

    @Column(name = "loai_yeu_cau", nullable = false, length = 30)
    private String loaiYeuCau; // DOI_SIZE | TRA_HANG

    @Builder.Default
    @Column(name = "so_luong", nullable = false)
    private Integer soLuong = 1;

    @Column(name = "size_mong_muon", length = 30)
    private String sizeMongMuon;

    @Column(name = "ly_do", columnDefinition = "TEXT")
    private String lyDo;

    @Builder.Default
    @Column(name = "trang_thai_xu_ly", nullable = false, length = 30)
    private String trangThaiXuLy = "CHO_DUYET"; // CHO_DUYET | DA_DUYET | TU_CHOI

    @Column(name = "ghi_chu_admin", columnDefinition = "TEXT")
    private String ghiChuAdmin;

    @Column(name = "nguoi_duyet", length = 100)
    private String nguoiDuyet;
}
