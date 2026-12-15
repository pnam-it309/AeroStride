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
}
