package com.example.be.repository;

import com.example.be.entity.BannerTrangChu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BannerTrangChuRepository extends JpaRepository<BannerTrangChu, String> {
    List<BannerTrangChu> findByHienThiTrueOrderByThuTuAscNgayTaoDesc();
    List<BannerTrangChu> findAllByOrderByThuTuAscNgayTaoDesc();
}
