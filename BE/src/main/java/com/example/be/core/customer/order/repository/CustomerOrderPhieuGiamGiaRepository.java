package com.example.be.core.customer.order.repository;

import com.example.be.repository.PhieuGiamGiaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerOrderPhieuGiamGiaRepository extends PhieuGiamGiaRepository {

    // Trừ lượt sử dụng voucher atomic để tránh race condition khi nhiều đơn checkout đồng thời.
    @Modifying(flushAutomatically = true)
    @Query("UPDATE PhieuGiamGia p SET p.soLuong = p.soLuong - 1 WHERE p.id = :id AND p.soLuong > 0")
    int decrementQuantityIfAvailable(@Param("id") String id);
}
