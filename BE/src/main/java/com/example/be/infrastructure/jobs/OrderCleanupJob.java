package com.example.be.infrastructure.jobs;

import com.example.be.entity.HoaDonChiTiet;
import com.example.be.infrastructure.constants.OrderStatus;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCleanupJob {

    private final EntityManager entityManager;

    @Value("${order.cleanup.threshold_ms:86400000}")
    private long thresholdMs = 86_400_000L;

    /**
     * Runs every hour to clean up zombie POS draft invoices older than the configured threshold.
     * Restores reserved POS stock on ChiTietSanPham and cleans FK child rows before deleting HoaDon.
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void execute() {
        log.info("Cron Job [OrderCleanupJob] - Started POS Draft Cleanup (thresholdMs={})", thresholdMs);
        try {
            long effectiveThreshold = thresholdMs > 0 ? thresholdMs : 86_400_000L;
            long cutoff = System.currentTimeMillis() - effectiveThreshold;

            List<String> zombieIds = entityManager.createQuery(
                            "SELECT hd.id FROM HoaDon hd WHERE hd.trangThai = :trangThai " +
                            "AND hd.nhanVien IS NOT NULL AND hd.ngayTao < :timeLimit " +
                            "AND hd.id NOT IN (SELECT d.hoaDon.id FROM DanhGiaSanPham d WHERE d.hoaDon IS NOT NULL) " +
                            "AND hd.id NOT IN (SELECT y.hoaDon.id FROM YeuCauDoiTra y WHERE y.hoaDon IS NOT NULL)",
                            String.class)
                    .setParameter("trangThai", OrderStatus.CHO_XAC_NHAN)
                    .setParameter("timeLimit", cutoff)
                    .getResultList();

            if (zombieIds.isEmpty()) {
                log.info("Cron Job [OrderCleanupJob] - No zombie POS drafts found.");
                return;
            }

            // 1. Restore stock deducted when items were added to POS draft invoices
            List<HoaDonChiTiet> draftItems = entityManager.createQuery(
                            "SELECT hdct FROM HoaDonChiTiet hdct JOIN FETCH hdct.chiTietSanPham " +
                            "WHERE hdct.hoaDon.id IN :ids", HoaDonChiTiet.class)
                    .setParameter("ids", zombieIds)
                    .getResultList();

            for (HoaDonChiTiet item : draftItems) {
                if (item.getChiTietSanPham() != null && item.getSoLuong() != null && item.getSoLuong() > 0) {
                    entityManager.createQuery(
                                    "UPDATE ChiTietSanPham c SET c.soLuong = COALESCE(c.soLuong, 0) + :qty WHERE c.id = :id")
                            .setParameter("qty", item.getSoLuong())
                            .setParameter("id", item.getChiTietSanPham().getId())
                            .executeUpdate();
                }
            }

            // 2. Clean child records referencing HoaDon
            entityManager.createQuery("DELETE FROM InventoryReservation r WHERE r.hoaDonId IN :ids")
                    .setParameter("ids", zombieIds)
                    .executeUpdate();

            entityManager.createQuery("DELETE FROM LichSuTrangThaiHoaDon ls WHERE ls.hoaDon.id IN :ids")
                    .setParameter("ids", zombieIds)
                    .executeUpdate();

            entityManager.createQuery("DELETE FROM GiaoDichThanhToan gd WHERE gd.hoaDon.id IN :ids")
                    .setParameter("ids", zombieIds)
                    .executeUpdate();

            int deletedDetails = entityManager.createQuery(
                            "DELETE FROM HoaDonChiTiet hdct WHERE hdct.hoaDon.id IN :ids")
                    .setParameter("ids", zombieIds)
                    .executeUpdate();

            int deletedInvoices = entityManager.createQuery(
                            "DELETE FROM HoaDon hd WHERE hd.id IN :ids")
                    .setParameter("ids", zombieIds)
                    .executeUpdate();

            log.info("Cron Job [OrderCleanupJob] - Finished successfully. Deleted {} zombie invoices and {} details.",
                    deletedInvoices, deletedDetails);
        } catch (Exception e) {
            log.error("Cron Job [OrderCleanupJob] - Failed with error: {}", e.getMessage(), e);
        }
    }
}
