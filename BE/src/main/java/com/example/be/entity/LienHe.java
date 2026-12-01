package com.example.be.entity;

import com.example.be.core.common.base.PrimaryEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "lien_he")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LienHe extends PrimaryEntity {

    @Column(name = "ten", nullable = false, length = 150)
    private String ten;

    @Column(name = "sdt", length = 30)
    private String sdt;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "chu_de", length = 200)
    private String chuDe;

    @Column(name = "noi_dung", columnDefinition = "TEXT")
    private String noiDung;

    @Builder.Default
    @Column(name = "trang_thai_xu_ly", nullable = false, length = 30)
    private String trangThaiXuLy = "MOI"; // MOI | DANG_XU_LY | DA_PHAN_HOI

    @Column(name = "ghi_chu_admin", columnDefinition = "TEXT")
    private String ghiChuAdmin;
}
