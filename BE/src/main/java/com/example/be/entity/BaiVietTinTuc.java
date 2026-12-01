package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "bai_viet_tin_tuc")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaiVietTinTuc extends PrimaryEntity {

    @Column(name = "tieu_de", nullable = false, length = 300)
    private String tieuDe;

    @Column(name = "danh_muc", nullable = false, length = 100)
    private String danhMuc;

    @Lob
    @Column(name = "hinh_anh", columnDefinition = "LONGTEXT")
    private String hinhAnh;

    @Column(name = "ngay_dang", length = 50)
    private String ngayDang;

    @Column(name = "tac_gia", length = 120)
    private String tacGia;

    @Builder.Default
    @Column(name = "luot_thich")
    private Integer luotThich = 0;

    @Column(name = "tom_tat", columnDefinition = "TEXT")
    private String tomTat;

    @Lob
    @Column(name = "noi_dung", columnDefinition = "LONGTEXT")
    private String noiDung;

    @Lob
    @Column(name = "binh_luan_json", columnDefinition = "LONGTEXT")
    private String binhLuanJson;

    @Builder.Default
    @Column(name = "hien_thi", nullable = false)
    private Boolean hienThi = true;
}
