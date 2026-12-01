package com.example.be.repository;

import com.example.be.entity.LichSuTonKho;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LichSuTonKhoRepository extends JpaRepository<LichSuTonKho, String> {

    List<LichSuTonKho> findTop200ByOrderByNgayTaoDesc();

    List<LichSuTonKho> findByLoaiBienDongOrderByNgayTaoDesc(String loaiBienDong);

    List<LichSuTonKho> findByChiTietSanPhamIdOrderByNgayTaoDesc(String chiTietSanPhamId);
}
