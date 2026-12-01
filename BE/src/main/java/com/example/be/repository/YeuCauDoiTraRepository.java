package com.example.be.repository;

import com.example.be.entity.YeuCauDoiTra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YeuCauDoiTraRepository extends JpaRepository<YeuCauDoiTra, String> {

    List<YeuCauDoiTra> findAllByOrderByNgayTaoDesc();

    List<YeuCauDoiTra> findByTrangThaiXuLyOrderByNgayTaoDesc(String trangThaiXuLy);

    List<YeuCauDoiTra> findByKhachHangIdOrderByNgayTaoDesc(String khachHangId);

    List<YeuCauDoiTra> findByHoaDonIdOrderByNgayTaoDesc(String hoaDonId);
}
