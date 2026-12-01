package com.example.be.repository;

import com.example.be.entity.LienHe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LienHeRepository extends JpaRepository<LienHe, String> {

    List<LienHe> findAllByOrderByNgayTaoDesc();

    List<LienHe> findByTrangThaiXuLyOrderByNgayTaoDesc(String trangThaiXuLy);

    long countByTrangThaiXuLy(String trangThaiXuLy);
}
