package com.example.be.repository;

import com.example.be.entity.GiaoDichThanhToan;
import com.example.be.entity.HoaDon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GiaoDichThanhToanRepository extends JpaRepository<GiaoDichThanhToan, String> {
    List<GiaoDichThanhToan> findAllByHoaDon(HoaDon hoaDon);

    @EntityGraph(attributePaths = {"hoaDon", "hoaDon.khachHang", "phuongThucThanhToan"})
    @Query("SELECT g FROM GiaoDichThanhToan g " +
           "LEFT JOIN g.hoaDon hd " +
           "LEFT JOIN hd.khachHang kh " +
           "WHERE (:kw IS NULL OR :kw = '' " +
           "  OR LOWER(COALESCE(g.maGiaoDichThanhToan, '')) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "  OR LOWER(COALESCE(g.maGiaoDichNgoai, '')) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "  OR LOWER(COALESCE(g.maThamChieu, '')) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "  OR LOWER(COALESCE(hd.maHoaDon, '')) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "  OR LOWER(COALESCE(hd.tenNguoiNhan, '')) LIKE LOWER(CONCAT('%', :kw, '%')) " +
           "  OR LOWER(COALESCE(kh.ten, '')) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
           "ORDER BY g.ngayTao DESC")
    Page<GiaoDichThanhToan> searchTransactions(@Param("kw") String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"hoaDon", "phuongThucThanhToan"})
    List<GiaoDichThanhToan> findAllByOrderByNgayTaoDesc();

    @Query("SELECT " +
           "COALESCE(SUM(CASE WHEN (hd IS NULL OR COALESCE(hd.daHoanPhi, false) = false) " +
           "  AND (hd IS NULL OR hd.trangThai NOT IN (com.example.be.infrastructure.constants.OrderStatus.DA_HUY, com.example.be.infrastructure.constants.OrderStatus.HOAN_DON)) " +
           "  AND (g.trangThai = com.example.be.infrastructure.constants.TrangThai.NGUNG_HOAT_DONG " +
           "       OR (g.maGiaoDichNgoai IS NOT NULL AND TRIM(g.maGiaoDichNgoai) <> '') " +
           "       OR (hd IS NOT NULL AND (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.HOAN_THANH " +
           "           OR (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.XAC_NHAN " +
           "               AND NOT (UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%COD%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIỀN MẶT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%COD%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIỀN MẶT%'))))) " +
           "  THEN COALESCE(g.soTien, 0) ELSE 0 END), 0), " +
           "COALESCE(SUM(CASE WHEN g.ngayTao >= :startOfTodayMs " +
           "  AND (hd IS NULL OR COALESCE(hd.daHoanPhi, false) = false) " +
           "  AND (hd IS NULL OR hd.trangThai NOT IN (com.example.be.infrastructure.constants.OrderStatus.DA_HUY, com.example.be.infrastructure.constants.OrderStatus.HOAN_DON)) " +
           "  AND (g.trangThai = com.example.be.infrastructure.constants.TrangThai.NGUNG_HOAT_DONG " +
           "       OR (g.maGiaoDichNgoai IS NOT NULL AND TRIM(g.maGiaoDichNgoai) <> '') " +
           "       OR (hd IS NOT NULL AND (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.HOAN_THANH " +
           "           OR (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.XAC_NHAN " +
           "               AND NOT (UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%COD%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIỀN MẶT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%COD%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIỀN MẶT%'))))) " +
           "  THEN COALESCE(g.soTien, 0) ELSE 0 END), 0), " +
           "COALESCE(SUM(CASE WHEN (hd IS NULL OR COALESCE(hd.daHoanPhi, false) = false) " +
           "  AND (hd IS NULL OR hd.trangThai NOT IN (com.example.be.infrastructure.constants.OrderStatus.DA_HUY, com.example.be.infrastructure.constants.OrderStatus.HOAN_DON)) " +
           "  AND (g.trangThai = com.example.be.infrastructure.constants.TrangThai.NGUNG_HOAT_DONG " +
           "       OR (g.maGiaoDichNgoai IS NOT NULL AND TRIM(g.maGiaoDichNgoai) <> '') " +
           "       OR (hd IS NOT NULL AND (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.HOAN_THANH " +
           "           OR (hd.trangThai = com.example.be.infrastructure.constants.OrderStatus.XAC_NHAN " +
           "               AND NOT (UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%COD%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(g.loaiGiaoDich, '')) LIKE '%TIỀN MẶT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%COD%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIEN_MAT%' OR UPPER(COALESCE(pt.ten, '')) LIKE '%TIỀN MẶT%'))))) " +
           "  THEN 1 ELSE 0 END), 0), " +
           "COALESCE(SUM(CASE WHEN (hd IS NULL OR COALESCE(hd.daHoanPhi, false) = false) " +
           "  AND hd IS NOT NULL AND hd.trangThai IN (com.example.be.infrastructure.constants.OrderStatus.DA_HUY, com.example.be.infrastructure.constants.OrderStatus.HOAN_DON) " +
           "  THEN 1 ELSE 0 END), 0), " +
           "COALESCE(SUM(CASE WHEN hd IS NOT NULL AND hd.daHoanPhi = true " +
           "  THEN COALESCE(hd.phiHoanHang, COALESCE(g.soTien, 0)) ELSE 0 END), 0) " +
           "FROM GiaoDichThanhToan g LEFT JOIN g.hoaDon hd LEFT JOIN g.phuongThucThanhToan pt")
    List<Object[]> aggregatePaymentStatistics(@Param("startOfTodayMs") long startOfTodayMs);
}
