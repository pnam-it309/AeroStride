package com.example.be.repository;

import com.example.be.entity.PhieuGiamGiaCaNhan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PhieuGiamGiaCaNhanRepository extends JpaRepository<PhieuGiamGiaCaNhan, String> {

    // Danh sách phiếu giảm giá cá nhân đã phát cho một khách hàng
    List<PhieuGiamGiaCaNhan> findByKhachHangId(String khachHangId);

    // Đánh dấu đã sử dụng một cách atomic để chống dùng trùng khi checkout đồng thời
    @Modifying(flushAutomatically = true)
    @Query("UPDATE PhieuGiamGiaCaNhan p SET p.daSuDung = true, p.ngaySuDung = :now " +
           "WHERE p.id = :id AND (p.daSuDung IS NULL OR p.daSuDung = false) AND (p.xoaMem IS NULL OR p.xoaMem = false)")
    int markUsedIfUnused(@Param("id") String id, @Param("now") Long now);
}
