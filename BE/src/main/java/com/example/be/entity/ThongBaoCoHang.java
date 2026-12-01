package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "thong_bao_co_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ThongBaoCoHang extends PrimaryEntity {

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_chi_tiet_san_pham")
    @JsonIgnoreProperties({"anhChiTietSanPhams", "chiTietDotGiamGias", "hoaDonChiTiets"})
    private ChiTietSanPham chiTietSanPham;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham")
    @JsonIgnoreProperties({"chiTietSanPhams"})
    private SanPham sanPham;

    @Column(name = "ten_kich_thuoc", length = 50)
    private String tenKichThuoc;

    @Column(name = "ten_mau_sac", length = 50)
    private String tenMauSac;

    @Builder.Default
    @Column(name = "da_gui", nullable = false)
    private Boolean daGui = false;

    @Column(name = "ngay_gui")
    private Long ngayGui;
}
