package com.example.be.repository;

import com.example.be.entity.DanhSachYeuThich;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DanhSachYeuThichRepository extends JpaRepository<DanhSachYeuThich, String> {

    List<DanhSachYeuThich> findByKhachHangIdOrderByNgayTaoDesc(String khachHangId);

    Optional<DanhSachYeuThich> findByKhachHangIdAndSanPhamId(String khachHangId, String sanPhamId);

    boolean existsByKhachHangIdAndSanPhamId(String khachHangId, String sanPhamId);

    void deleteByKhachHangIdAndSanPhamId(String khachHangId, String sanPhamId);
}
