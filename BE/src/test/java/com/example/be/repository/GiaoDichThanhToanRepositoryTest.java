package com.example.be.repository;

import com.example.be.entity.GiaoDichThanhToan;
import com.example.be.entity.HoaDon;
import com.example.be.entity.PhuongThucThanhToan;
import com.example.be.infrastructure.constants.OrderStatus;
import com.example.be.infrastructure.constants.TrangThai;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DataJpaTest
class GiaoDichThanhToanRepositoryTest {

    @Autowired
    @Qualifier("giaoDichThanhToanRepository")
    private GiaoDichThanhToanRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void aggregatePaymentStatistics_handlesEmptyTableAndClassifiesRealRowsCorrectly() {
        long startOfTodayMs = 2_000_000_000L;

        // 1. Empty table returns a single zero row
        List<Object[]> emptyRows = repository.aggregatePaymentStatistics(startOfTodayMs);
        assertFalse(emptyRows.isEmpty());
        Object[] empty = emptyRows.get(0);
        assertMoneyEquals("0", empty[0]);
        assertMoneyEquals("0", empty[1]);
        assertEquals(0L, ((Number) empty[2]).longValue());
        assertEquals(0L, ((Number) empty[3]).longValue());
        assertMoneyEquals("0", empty[4]);

        PhuongThucThanhToan ptCod = new PhuongThucThanhToan();
        ptCod.setMa("PT001");
        ptCod.setTen("Tiền mặt");
        ptCod.setNgayTao(startOfTodayMs);
        entityManager.persist(ptCod);

        PhuongThucThanhToan ptVnpay = new PhuongThucThanhToan();
        ptVnpay.setMa("PT002");
        ptVnpay.setTen("VNPay");
        ptVnpay.setNgayTao(startOfTodayMs);
        entityManager.persist(ptVnpay);

        // COD at XAC_NHAN (uncollected) -> pending (NOT revenue, NOT success)
        persistTx("HD-COD-XACNHAN", OrderStatus.XAC_NHAN, false, null, ptCod, "COD", null,
                TrangThai.DANG_HOAT_DONG, "400000", startOfTodayMs + 1_000);

        // Cash ("Tiền mặt") with loaiGiaoDich='PAYMENT' at XAC_NHAN -> pending
        persistTx("HD-CASH-XACNHAN", OrderStatus.XAC_NHAN, false, null, ptCod, "PAYMENT", null,
                TrangThai.DANG_HOAT_DONG, "350000", startOfTodayMs + 2_000);

        // COD at HOAN_THANH today -> success + todayRevenue
        persistTx("HD-COD-DONE", OrderStatus.HOAN_THANH, false, null, ptCod, "COD", null,
                TrangThai.DANG_HOAT_DONG, "600000", startOfTodayMs + 3_000);

        // VNPay at XAC_NHAN yesterday -> success + totalRevenue (NOT todayRevenue)
        persistTx("HD-VNPAY-OLD", OrderStatus.XAC_NHAN, false, null, ptVnpay, "ONLINE", "VNP123",
                TrangThai.NGUNG_HOAT_DONG, "500000", startOfTodayMs - 10_000);

        // Cancelled order -> failedPayments
        persistTx("HD-CANCEL", OrderStatus.DA_HUY, false, null, ptVnpay, "ONLINE", null,
                TrangThai.DANG_HOAT_DONG, "250000", startOfTodayMs + 4_000);

        // Refunded order -> refundAmount (phiHoanHang = 150000)
        persistTx("HD-REFUND", OrderStatus.HOAN_DON, true, new BigDecimal("150000"), ptVnpay, "ONLINE", "VNP999",
                TrangThai.NGUNG_HOAT_DONG, "300000", startOfTodayMs + 5_000);

        entityManager.flush();
        entityManager.clear();

        List<Object[]> rows = repository.aggregatePaymentStatistics(startOfTodayMs);
        assertEquals(1, rows.size());
        Object[] row = rows.get(0);

        assertMoneyEquals("1100000", row[0]); // totalRevenue: 600k + 500k
        assertMoneyEquals("600000", row[1]);  // todayRevenue: 600k
        assertEquals(2L, ((Number) row[2]).longValue()); // successfulPayments: 2
        assertEquals(1L, ((Number) row[3]).longValue()); // failedPayments: 1
        assertMoneyEquals("150000", row[4]);  // refundAmount: 150k
    }

    private void persistTx(
            String orderCode,
            OrderStatus status,
            boolean daHoanPhi,
            BigDecimal phiHoanHang,
            PhuongThucThanhToan pt,
            String loaiGiaoDich,
            String maNgoai,
            TrangThai txStatus,
            String amount,
            long ngayTao
    ) {
        HoaDon hd = HoaDon.builder()
                .maHoaDon(orderCode)
                .trangThai(status)
                .daHoanPhi(daHoanPhi)
                .phiHoanHang(phiHoanHang)
                .build();
        hd.setNgayTao(ngayTao);
        entityManager.persist(hd);

        GiaoDichThanhToan gd = GiaoDichThanhToan.builder()
                .hoaDon(hd)
                .phuongThucThanhToan(pt)
                .maGiaoDichThanhToan("GD-" + orderCode)
                .loaiGiaoDich(loaiGiaoDich)
                .maGiaoDichNgoai(maNgoai)
                .soTien(new BigDecimal(amount))
                .build();
        gd.setTrangThai(txStatus);
        gd.setNgayTao(ngayTao);
        entityManager.persist(gd);
        entityManager.flush();

        // Override @CreatedDate AuditingEntityListener timestamp deterministically for today vs yesterday assertions
        entityManager.createNativeQuery("UPDATE giao_dich_thanh_toan SET ngay_tao = :ngayTao WHERE ma_giao_dich_thanh_toan = :ma")
                .setParameter("ngayTao", ngayTao)
                .setParameter("ma", "GD-" + orderCode)
                .executeUpdate();
    }

    private void assertMoneyEquals(String expected, Object actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(actual.toString())));
    }
}
