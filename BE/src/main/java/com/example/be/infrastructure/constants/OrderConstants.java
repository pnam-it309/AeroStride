package com.example.be.infrastructure.constants;

import java.math.BigDecimal;

/**
 * Hằng số cho phân loại đơn hàng, phương thức nhận hàng và chính sách vận chuyển.
 */
public final class OrderConstants {

    private OrderConstants() {
        // Prevent instantiation
    }

    // Shipping policy (Single Source of Truth across Checkout, Order recalculation, and ShippingConfig API)
    public static final BigDecimal FREE_SHIP_THRESHOLD = new BigDecimal("500000");
    public static final BigDecimal DEFAULT_SHIPPING_FEE = new BigDecimal("30000");
    public static final BigDecimal EXTRA_SHIPPING_FEE_PER_KM = new BigDecimal("5000");
    public static final BigDecimal MAX_SHIPPING_FEE = new BigDecimal("200000");

    // Legacy loai_don values
    public static final String LOAI_DON_TAI_QUAY = "TAI_QUAY";
    public static final String LOAI_DON_GIAO_HANG = "GIAO_HANG";
    public static final String LOAI_DON_ONLINE = "ONLINE";
    public static final String LOAI_DON_OFFLINE = "OFFLINE";

    // Text descriptions
    public static final String DESC_SHIP_AT_STORE = "Xác nhận đơn giao hàng tại quầy";
    public static final String DESC_PAY_AT_STORE = "Thanh toán tại quầy thành công";
    public static final String DESC_ONLINE_ORDER = "Khách hàng đặt hàng trực tuyến";
    public static final String DESC_VNPAY_PAID = "Thanh toán thành công qua VNPay";
}
