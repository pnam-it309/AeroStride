package com.example.be.repository;

import com.example.be.entity.BaiVietTinTuc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BaiVietTinTucRepository extends JpaRepository<BaiVietTinTuc, String> {
    List<BaiVietTinTuc> findByHienThiTrueOrderByNgayTaoDesc();
    List<BaiVietTinTuc> findAllByOrderByNgayTaoDesc();
}
