package com.example.be.core.customer.order.service;

import com.example.be.core.customer.order.repository.CustomerOrderChiTietSanPhamRepository;
import com.example.be.core.customer.order.repository.InventoryReservationRepository;
import com.example.be.entity.InventoryReservation;
import com.example.be.infrastructure.constants.ReservationStatus;
import com.example.be.infrastructure.exceptions.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Manages atomic inventory reservations for online checkout so concurrent buyers cannot
 * oversell the last units while payment is pending.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryReservationService {

    public static final long DEFAULT_RESERVATION_TTL_MS = 30L * 60L * 1000L; // 30 minutes

    private final InventoryReservationRepository reservationRepository;
    private final CustomerOrderChiTietSanPhamRepository chiTietSanPhamRepository;

    @Transactional
    public void reserveForOrder(String hoaDonId, Map<String, Integer> variantQuantities, long ttlMillis) {
        if (hoaDonId == null || variantQuantities == null || variantQuantities.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        long expiresAt = now + (ttlMillis > 0 ? ttlMillis : DEFAULT_RESERVATION_TTL_MS);

        for (Map.Entry<String, Integer> entry : variantQuantities.entrySet()) {
            String variantId = entry.getKey();
            int qty = entry.getValue() != null ? entry.getValue() : 0;
            if (qty <= 0) {
                continue;
            }
            int deducted = chiTietSanPhamRepository.deductStock(variantId, qty);
            if (deducted == 0) {
                throw new BusinessException(
                        "Sản phẩm không đủ số lượng trong kho để giữ chỗ thanh toán. Vui lòng tải lại giỏ hàng.");
            }
            InventoryReservation reservation = InventoryReservation.builder()
                    .hoaDonId(hoaDonId)
                    .chiTietSanPhamId(variantId)
                    .soLuong(qty)
                    .status(ReservationStatus.ACTIVE)
                    .expiresAt(expiresAt)
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            reservationRepository.save(reservation);
        }
        log.info("Reserved inventory for order {} ({} variants, ttl={}ms)", hoaDonId, variantQuantities.size(), ttlMillis);
    }

    @Transactional(readOnly = true)
    public boolean hasActiveReservations(String hoaDonId) {
        if (hoaDonId == null || hoaDonId.isBlank()) {
            return false;
        }
        return reservationRepository.existsByHoaDonIdAndStatus(hoaDonId, ReservationStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public Map<String, Integer> getActiveQuantitiesByVariant(String hoaDonId) {
        if (hoaDonId == null || hoaDonId.isBlank()) {
            return Map.of();
        }
        List<InventoryReservation> active = reservationRepository.findByHoaDonIdAndStatus(hoaDonId, ReservationStatus.ACTIVE);
        if (active == null || active.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> map = new java.util.HashMap<>();
        for (InventoryReservation res : active) {
            map.merge(res.getChiTietSanPhamId(), res.getSoLuong() != null ? res.getSoLuong() : 0, Integer::sum);
        }
        return map;
    }

    /**
     * Adjusts ACTIVE reservations when a customer edits item quantities on an unpaid online order.
     * Atomically deducts additional stock for positive deltas and restores stock for negative deltas.
     */
    @Transactional
    public void adjustForOrder(String hoaDonId, Map<String, Integer> newQuantities) {
        if (hoaDonId == null || hoaDonId.isBlank() || newQuantities == null || newQuantities.isEmpty()) {
            return;
        }
        List<InventoryReservation> active = reservationRepository.findByHoaDonIdAndStatus(hoaDonId, ReservationStatus.ACTIVE);
        if (active == null || active.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (InventoryReservation res : active) {
            Integer targetQty = newQuantities.get(res.getChiTietSanPhamId());
            if (targetQty == null) {
                continue;
            }
            int currentQty = res.getSoLuong() != null ? res.getSoLuong() : 0;
            int delta = targetQty - currentQty;
            if (delta == 0) {
                continue;
            }
            if (delta > 0) {
                int deducted = chiTietSanPhamRepository.deductStock(res.getChiTietSanPhamId(), delta);
                if (deducted == 0) {
                    throw new BusinessException(
                            "Sản phẩm không đủ số lượng trong kho để tăng giữ chỗ. Vui lòng thử lại.");
                }
            } else {
                chiTietSanPhamRepository.restoreStock(res.getChiTietSanPhamId(), -delta);
            }
            res.setSoLuong(targetQty);
            res.setUpdatedAt(now);
        }
        reservationRepository.saveAll(active);
        log.info("Adjusted inventory reservations for order {}", hoaDonId);
    }

    /**
     * Marks all ACTIVE reservations for the order as COMMITTED when payment or admin confirmation succeeds.
     * Returns true if active reservations were present (meaning stock was already deducted at checkout).
     */
    @Transactional
    public boolean commitForOrder(String hoaDonId) {
        if (hoaDonId == null || hoaDonId.isBlank()) {
            return false;
        }
        List<InventoryReservation> active = reservationRepository.findByHoaDonIdAndStatus(hoaDonId, ReservationStatus.ACTIVE);
        if (active == null || active.isEmpty()) {
            return false;
        }
        long now = System.currentTimeMillis();
        for (InventoryReservation res : active) {
            res.setStatus(ReservationStatus.COMMITTED);
            res.setUpdatedAt(now);
        }
        reservationRepository.saveAll(active);
        log.info("Committed {} inventory reservations for order {}", active.size(), hoaDonId);
        return true;
    }

    /**
     * Releases all ACTIVE reservations for an order and atomically restores stock.
     */
    @Transactional
    public int releaseForOrder(String hoaDonId, String reason) {
        if (hoaDonId == null || hoaDonId.isBlank()) {
            return 0;
        }
        List<InventoryReservation> active = reservationRepository.findByHoaDonIdAndStatus(hoaDonId, ReservationStatus.ACTIVE);
        if (active == null || active.isEmpty()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        for (InventoryReservation res : active) {
            chiTietSanPhamRepository.restoreStock(res.getChiTietSanPhamId(), res.getSoLuong());
            res.setStatus(ReservationStatus.RELEASED);
            res.setUpdatedAt(now);
        }
        reservationRepository.saveAll(active);
        log.info("Released {} inventory reservations for order {} (reason={})", active.size(), hoaDonId, reason);
        return active.size();
    }

    /**
     * Releases all ACTIVE reservations whose TTL has expired and restores their stock atomically.
     */
    @Transactional
    public Set<String> releaseExpiredReservations() {
        long now = System.currentTimeMillis();
        List<InventoryReservation> expired = reservationRepository.findByStatusAndExpiresAtBefore(ReservationStatus.ACTIVE, now);
        Set<String> affectedOrderIds = new HashSet<>();
        if (expired == null || expired.isEmpty()) {
            return affectedOrderIds;
        }
        for (InventoryReservation res : expired) {
            chiTietSanPhamRepository.restoreStock(res.getChiTietSanPhamId(), res.getSoLuong());
            res.setStatus(ReservationStatus.EXPIRED);
            res.setUpdatedAt(now);
            affectedOrderIds.add(res.getHoaDonId());
        }
        reservationRepository.saveAll(expired);
        log.info("Expired and restored {} inventory reservations across {} orders", expired.size(), affectedOrderIds.size());
        return affectedOrderIds;
    }
}
