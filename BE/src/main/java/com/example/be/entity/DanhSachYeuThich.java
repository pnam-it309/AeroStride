package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "danh_sach_yeu_thich",
        uniqueConstraints = @UniqueConstraint(name = "uk_wishlist_kh_sp", columnNames = {"id_khach_hang", "id_san_pham"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DanhSachYeuThich extends PrimaryEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_khach_hang", nullable = false)
    @JsonIgnoreProperties({"diaChi"})
    private KhachHang khachHang;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_san_pham", nullable = false)
    @JsonIgnoreProperties({"chiTietSanPhams"})
    private SanPham sanPham;
}
