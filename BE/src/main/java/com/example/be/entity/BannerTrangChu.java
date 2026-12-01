package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "banner_trang_chu")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BannerTrangChu extends PrimaryEntity {

    @Column(name = "tieu_de", nullable = false, length = 250)
    private String tieuDe;

    @Column(name = "mo_ta_ngan", length = 500)
    private String moTaNgan;

    @Column(name = "nhan_tag", length = 80)
    private String nhanTag;

    @Lob
    @Column(name = "hinh_anh", columnDefinition = "LONGTEXT")
    private String hinhAnh;

    @Column(name = "duong_dan_dich", length = 255)
    private String duongDanDich;

    @Builder.Default
    @Column(name = "thu_tu")
    private Integer thuTu = 1;

    @Builder.Default
    @Column(name = "hien_thi", nullable = false)
    private Boolean hienThi = true;
}
