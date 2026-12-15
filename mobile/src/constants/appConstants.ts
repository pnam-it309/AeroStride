export const APP_ROLES = {
  ADMIN: 'ROLE_QUAN_LY',
  STAFF: 'ROLE_NHAN_VIEN',
  CUSTOMER: 'ROLE_KHACH_HANG',
} as const;

export const ORDER_STATUS = {
  CHO_XAC_NHAN: 'CHO_XAC_NHAN',
  XAC_NHAN: 'XAC_NHAN',
  CHO_GIAO: 'CHO_GIAO',
  DANG_GIAO: 'DANG_GIAO',
  HOAN_THANH: 'HOAN_THANH',
  DA_HUY: 'DA_HUY',
  HOAN_DON: 'HOAN_DON',
  GIAO_THAT_BAI: 'GIAO_THAT_BAI',
  KHACH_KHONG_NHAN: 'KHACH_KHONG_NHAN',
} as const;

export const ORDER_STATUS_LABELS: Record<string, string> = {
  [ORDER_STATUS.CHO_XAC_NHAN]: 'Chờ xác nhận',
  [ORDER_STATUS.XAC_NHAN]: 'Đã xác nhận',
  [ORDER_STATUS.CHO_GIAO]: 'Chờ giao hàng',
  [ORDER_STATUS.DANG_GIAO]: 'Đang giao hàng',
  [ORDER_STATUS.HOAN_THANH]: 'Hoàn thành',
  [ORDER_STATUS.DA_HUY]: 'Đã hủy',
  [ORDER_STATUS.HOAN_DON]: 'Hoàn đơn',
  [ORDER_STATUS.GIAO_THAT_BAI]: 'Giao thất bại',
  [ORDER_STATUS.KHACH_KHONG_NHAN]: 'Khách không nhận',
};

export const ORDER_STATUS_LABELS_EN: Record<string, string> = {
  [ORDER_STATUS.CHO_XAC_NHAN]: 'Pending confirmation',
  [ORDER_STATUS.XAC_NHAN]: 'Confirmed',
  [ORDER_STATUS.CHO_GIAO]: 'Awaiting pickup',
  [ORDER_STATUS.DANG_GIAO]: 'Delivering',
  [ORDER_STATUS.HOAN_THANH]: 'Completed',
  [ORDER_STATUS.DA_HUY]: 'Cancelled',
  [ORDER_STATUS.HOAN_DON]: 'Returned',
  [ORDER_STATUS.GIAO_THAT_BAI]: 'Delivery failed',
  [ORDER_STATUS.KHACH_KHONG_NHAN]: 'Refused by recipient',
};

export function getOrderStatusLabel(status: string, locale: 'vi' | 'en' = 'vi'): string {
  if (locale === 'en') {
    return ORDER_STATUS_LABELS_EN[status] || status;
  }
  return ORDER_STATUS_LABELS[status] || status;
}

export const ORDER_STATUS_COLORS: Record<string, string> = {
  [ORDER_STATUS.CHO_XAC_NHAN]: '#F59E0B',
  [ORDER_STATUS.XAC_NHAN]: '#3B82F6',
  [ORDER_STATUS.CHO_GIAO]: '#8B5CF6',
  [ORDER_STATUS.DANG_GIAO]: '#06B6D4',
  [ORDER_STATUS.HOAN_THANH]: '#10B981',
  [ORDER_STATUS.DA_HUY]: '#EF4444',
  [ORDER_STATUS.HOAN_DON]: '#F97316',
  [ORDER_STATUS.GIAO_THAT_BAI]: '#D97706',
  [ORDER_STATUS.KHACH_KHONG_NHAN]: '#DC2626',
};
