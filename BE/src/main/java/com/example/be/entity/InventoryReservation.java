package com.example.be.entity;

import com.example.be.infrastructure.constants.EntityProperties;
import com.example.be.infrastructure.constants.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tracks temporary stock holds placed during online checkout to prevent overselling
 * before payment confirmation or automatic expiration release.
 */
@Entity
@Table(
        name = "inventory_reservation",
        indexes = {
                @Index(name = "idx_inv_res_hoa_don", columnList = "hoa_don_id"),
                @Index(name = "idx_inv_res_status_expires", columnList = "status, expires_at"),
                @Index(name = "idx_inv_res_ctsp", columnList = "chi_tiet_san_pham_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(length = EntityProperties.LENGTH_ID, updatable = false)
    private String id;

    @Column(name = "hoa_don_id", length = EntityProperties.LENGTH_ID, nullable = false)
    private String hoaDonId;

    @Column(name = "chi_tiet_san_pham_id", length = EntityProperties.LENGTH_ID, nullable = false)
    private String chiTietSanPhamId;

    @Column(name = "so_luong", nullable = false)
    private Integer soLuong;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Long expiresAt;

    @Column(name = "created_at", nullable = false)
    private Long createdAt;

    @Column(name = "updated_at")
    private Long updatedAt;
}
