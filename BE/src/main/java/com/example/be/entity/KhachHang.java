package com.example.be.entity;

import com.example.be.core.common.base.BaseCodeNameEntity;
import com.example.be.infrastructure.annotations.CodePrefix;
import jakarta.persistence.*;
import lombok.*;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;

@Entity
@Table(name = "khach_hang")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@CodePrefix("KH")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@AttributeOverrides({
    @AttributeOverride(name = "ma", column = @Column(name = "ma_nguoi_dung")),
    @AttributeOverride(name = "ten", column = @Column(name = "ten_nguoi_dung"))
})
public class KhachHang extends BaseCodeNameEntity {

    @Column(name = "email", unique = true)
    private String email;

    @Column(name = "ten_tai_khoan", unique = true)
    private String tenTaiKhoan;

    @Column(name = "mat_khau")
    private String matKhau;

    @Column(name = "gioi_tinh")
    private Boolean gioiTinh;

    @Column(name = "sdt")
    private String sdt;

    @Column(name = "ngay_sinh")
    private LocalDate ngaySinh;

    @Lob
    @Column(name = "hinh_anh", columnDefinition = "LONGTEXT")
    private String hinhAnh;

    @Column(name = "ghi_chu")
    private String ghiChu;

    @ManyToOne
    @JoinColumn(name = "id_dia_chi", referencedColumnName ="id")
    private DiaChi diaChi;

    @Column(name = "xoa_mem")
    private Boolean xoaMem;

    @Builder.Default
    @Column(name = "diem_tich_luy")
    private Integer diemTichLuy = 0;

    @Builder.Default
    @Column(name = "hang_thanh_vien", length = 20)
    private String hangThanhVien = "DONG"; // DONG | BAC | VANG

}
