package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "lich_su_ton_kho")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LichSuTonKho extends PrimaryEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_chi_tiet_san_pham", nullable = false)
    @JsonIgnoreProperties({"anhChiTietSanPhams", "chiTietDotGiamGias", "hoaDonChiTiets"})
    private ChiTietSanPham chiTietSanPham;

    @Column(name = "loai_bien_dong", nullable = false, length = 30)
    private String loaiBienDong; // NHAP_KHO | BAN_HANG | HUY_DON | DOI_TRA | DIEU_CHINH

    @Column(name = "so_luong_thay_doi", nullable = false)
    private Integer soLuongThayDoi;

    @Column(name = "ton_truoc", nullable = false)
    private Integer tonTruoc;

    @Column(name = "ton_sau", nullable = false)
    private Integer tonSau;

    @Column(name = "ma_tham_chieu", length = 100)
    private String maThamChieu;

    @Column(name = "ghi_chu", length = 500)
    private String ghiChu;

    @Column(name = "nguoi_thuc_hien", length = 100)
    private String nguoiThucHien;
}
