/**
 * Formatting utilities for AeroStride Mobile
 */

import { getOrderStatusLabel, ORDER_STATUS_COLORS } from '@/constants/appConstants';
import { getActiveLocale, translate, type Locale } from '@/i18n';

/**
 * Format number as Vietnamese currency (VND)
 * @example formatCurrency(1500000) => "1.500.000₫"
 */
export function toNumber(
  value: number | string | undefined | null,
  fallback = 0,
): number {
  if (value == null || value === "") return fallback;
  const parsed = typeof value === "number" ? value : Number(value);
  return Number.isFinite(parsed) ? parsed : fallback;
}

export function formatCurrency(
  amount: number | string | undefined | null,
): string {
  const value = toNumber(amount, Number.NaN);
  if (!Number.isFinite(value)) return "0₫";
  return value.toLocaleString("vi-VN") + "₫";
}

/**
 * Format price range
 * @example formatPriceRange(100000, 500000) => "100.000₫ - 500.000₫"
 */
export function formatPriceRange(
  min: number | string | undefined | null,
  max: number | string | undefined | null,
  locale: Locale = getActiveLocale(),
): string {
  if (min == null && max == null) return translate(locale, 'format.contactPrice');
  const minValue = min == null ? null : toNumber(min, Number.NaN);
  const maxValue = max == null ? null : toNumber(max, Number.NaN);
  if (minValue === maxValue || maxValue == null)
    return formatCurrency(minValue);
  if (min == null) return formatCurrency(max);
  return `${formatCurrency(minValue)} - ${formatCurrency(maxValue)}`;
}

/**
 * Format timestamp (epoch ms) to localized date string
 * @example formatDate(1717680000000) => "06/06/2024"
 */
export function formatDate(
  timestamp: number | undefined | null,
  locale: Locale = getActiveLocale(),
): string {
  if (!timestamp) return "";
  const date = new Date(timestamp);
  return date.toLocaleDateString(locale === 'en' ? 'en-US' : 'vi-VN', {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

/**
 * Format timestamp to full date time
 * @example formatDateTime(1717680000000) => "06/06/2024 14:00"
 */
export function formatDateTime(
  timestamp: number | undefined | null,
  locale: Locale = getActiveLocale(),
): string {
  if (!timestamp) return "";
  const date = new Date(timestamp);
  return date.toLocaleDateString(locale === 'en' ? 'en-US' : 'vi-VN', {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

/**
 * Truncate text with ellipsis
 */
export function truncateText(text: string, maxLength: number): string {
  if (!text || text.length <= maxLength) return text || "";
  return text.substring(0, maxLength).trim() + "...";
}

/**
 * Map order status to display text (matches BE CustomerOrderResponse)
 */
export function mapOrderStatus(
  status: string,
  locale: Locale = getActiveLocale(),
): string {
  return getOrderStatusLabel(status, locale);
}

/**
 * Get status color for order badges
 */
export function getOrderStatusColor(status: string): string {
  return ORDER_STATUS_COLORS[status] || "#6B7280";
}

export function formatVoucherValue(
  voucher: {
    loaiPhieu?: string | null;
    phanTramGiamGia?: number | string | null;
    soTienGiam?: number | string | null;
    giamToiDa?: number | string | null;
  },
  locale: Locale = getActiveLocale(),
): string {
  if (voucher.loaiPhieu === "PHAN_TRAM" && voucher.phanTramGiamGia) {
    const cap = toNumber(voucher.giamToiDa, 0);
    return cap > 0
      ? translate(locale, 'format.discountPercentMax', {
          percent: voucher.phanTramGiamGia,
          max: formatCurrency(cap),
        })
      : translate(locale, 'format.discountPercent', {
          percent: voucher.phanTramGiamGia,
        });
  }
  return translate(locale, 'format.discountAmount', {
    amount: formatCurrency(voucher.soTienGiam),
  });
}

export function calculateVoucherDiscount(
  voucher: {
    loaiPhieu?: string | null;
    phanTramGiamGia?: number | string | null;
    soTienGiam?: number | string | null;
    donHangToiThieu?: number | string | null;
    giamToiDa?: number | string | null;
  } | null,
  subtotal: number,
): number {
  if (!voucher) return 0;

  const minimum = toNumber(voucher.donHangToiThieu, 0);
  if (minimum > 0 && subtotal < minimum) return 0;

  if (voucher.loaiPhieu === "PHAN_TRAM") {
    const percent = toNumber(voucher.phanTramGiamGia, 0);
    const cap = toNumber(voucher.giamToiDa, 0);
    const discount = Math.floor((subtotal * percent) / 100);
    return cap > 0 ? Math.min(discount, cap) : discount;
  }

  return Math.min(toNumber(voucher.soTienGiam, 0), subtotal);
}
