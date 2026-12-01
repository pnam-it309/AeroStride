package com.example.be.repository;

import com.example.be.entity.ThongBaoCoHang;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThongBaoCoHangRepository extends JpaRepository<ThongBaoCoHang, String> {

    boolean existsByEmailIgnoreCaseAndChiTietSanPhamIdAndDaGuiFalse(String email, String chiTietSanPhamId);

    List<ThongBaoCoHang> findByChiTietSanPhamIdAndDaGuiFalse(String chiTietSanPhamId);

    List<ThongBaoCoHang> findByDaGuiFalseOrderByNgayTaoDesc();
}
