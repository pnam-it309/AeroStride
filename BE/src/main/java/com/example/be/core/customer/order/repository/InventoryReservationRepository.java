package com.example.be.core.customer.order.repository;

import com.example.be.entity.InventoryReservation;
import com.example.be.infrastructure.constants.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, String> {

    List<InventoryReservation> findByHoaDonIdAndStatus(String hoaDonId, ReservationStatus status);

    List<InventoryReservation> findByStatusAndExpiresAtBefore(ReservationStatus status, Long expiresAt);

    boolean existsByHoaDonIdAndStatus(String hoaDonId, ReservationStatus status);
}
