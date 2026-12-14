package com.example.be.core.customer.order.repository;

import com.example.be.repository.HoaDonRepository;
import com.example.be.entity.HoaDon;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerOrderHoaDonRepository extends HoaDonRepository {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HoaDon h WHERE h.id = :id")
    Optional<HoaDon> findByIdWithLock(@Param("id") String id);

    List<HoaDon> findByKhachHangId(String khachHangId);

    @EntityGraph(attributePaths = {
        "khachHang",
        "listsHoaDonChiTiet",
        "listsHoaDonChiTiet.chiTietSanPham",
        "listsHoaDonChiTiet.chiTietSanPham.sanPham",
        "listsHoaDonChiTiet.chiTietSanPham.mauSac",
        "listsHoaDonChiTiet.chiTietSanPham.kichThuoc",
        "listsHoaDonChiTiet.chiTietSanPham.anhChiTietSanPhams",
        "listsLichSuHoaDon",
        "listsGiaoDichThanhToan"
    })
    List<HoaDon> findByKhachHangIdOrderByNgayTaoDesc(String khachHangId);

    java.util.Optional<HoaDon> findByMaHoaDon(String maHoaDon);
    List<HoaDon> findAllBySoDienThoaiNguoiNhanOrderByNgayTaoDesc(String soDienThoaiNguoiNhan);

    @Query("SELECT h FROM HoaDon h WHERE h.soDienThoaiNguoiNhan = :sdt OR (h.khachHang IS NOT NULL AND h.khachHang.sdt = :sdt) ORDER BY h.ngayTao DESC")
    List<HoaDon> findAllBySoDienThoaiOrderByNgayTaoDesc(@Param("sdt") String sdt);
}
