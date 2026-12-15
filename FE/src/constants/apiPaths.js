export const API_DEFAULTS = {
    PREFIX: '/api/v1',
    WS_PREFIX: '/ws'
};

export const API_BASE = {
    ADMIN: '/admin',
    COMMON: '/common',
    PUBLIC: '/public',
    AUTH: '/auth'
};

export const API_ADMIN = {
    DOT_GIAM_GIA: `${API_BASE.ADMIN}/dot-giam-gia`,
    HOA_DON: `${API_BASE.ADMIN}/hoa-don`,
    KHACH_HANG: `${API_BASE.ADMIN}/khach-hang`,
    NHAN_VIEN: `${API_BASE.ADMIN}/nhan-vien`,
    PHIEU_GIAM_GIA: `${API_BASE.ADMIN}/phieu-giam-gia`,
    SAN_PHAM: `${API_BASE.ADMIN}/san-pham`,
    DIA_CHI: `${API_BASE.ADMIN}/dia-chi`,
    GHN: `${API_BASE.ADMIN}/ghn`,
    THUOC_TINH: `${API_BASE.ADMIN}/thuoc-tinh`,
    BAN_HANG: `${API_BASE.ADMIN}/ban-hang`,
    THONG_KE: `${API_BASE.ADMIN}/thong-ke`,
    DANH_GIA: `${API_BASE.ADMIN}/danh-gia`
};

export const API_AUTH = {
    BASE: API_BASE.AUTH,
    LOGIN: `${API_BASE.AUTH}/login`,
    REGISTER: `${API_BASE.AUTH}/register`,
    SOCIAL_LOGIN: `${API_BASE.AUTH}/social-login`,
    LOGOUT: `${API_BASE.AUTH}/logout`,
    REFRESH: `${API_BASE.AUTH}/refresh-token`,
    ME: `${API_BASE.AUTH}/me`,
    CHANGE_PASSWORD: `${API_BASE.AUTH}/change-password`
};

export const API_PRODUCT = {
    SAN_PHAM: API_ADMIN.SAN_PHAM,
    BIEN_THE: `${API_ADMIN.SAN_PHAM}/variants`,
    ANH_BIEN_THE: `${API_ADMIN.SAN_PHAM}/variant-images`
};

export const API_COMMON = {
    PAYMENT: '/payment',
    STORAGE: '/storage',
    MEDIA: '/media',
    GHN: `${API_BASE.COMMON}/ghn`,
    CODE_GENERATE: `${API_BASE.ADMIN}/common/code/generate`
};

export const API_THUOC_TINH = {
    THUONG_HIEU: `${API_ADMIN.THUOC_TINH}/thuong-hieu`,
    MAU_SAC: `${API_ADMIN.THUOC_TINH}/mau-sac`,
    KICH_THUOC: `${API_ADMIN.THUOC_TINH}/kich-thuoc`,
    CHAT_LIEU: `${API_ADMIN.THUOC_TINH}/chat-lieu`,
    DE_GIAY: `${API_ADMIN.THUOC_TINH}/de-giay`,
    CO_GIAY: `${API_ADMIN.THUOC_TINH}/co-giay`,
    XUAT_XU: `${API_ADMIN.THUOC_TINH}/xuat-xu`,
    MUC_DICH_CHAY: `${API_ADMIN.THUOC_TINH}/muc-dich-chay`
};

export const API_CHAT = {
    CONVERSATIONS: `${API_BASE.ADMIN}/chat/conversations`,
    MESSAGES: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/messages`,
    CUSTOMER_INSIGHTS: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/customer-insights`,
    CUSTOMER_NOTE: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/customer-note`,
    ACCEPT: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/accept`,
    CLOSE: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/close`,
    READ: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}/read`,
    DELETE: (id) => `${API_BASE.ADMIN}/chat/conversations/${id}`,
    SEND: `${API_BASE.ADMIN}/chat/send`,
    SUMMARIZE: (id) => `${API_BASE.ADMIN}/chat/summarize/${id}`,
    CUSTOMER_BASE: '/customer/chat',
    CUSTOMER_SEND: '/customer/chat/send'
};

export const API_LICH_LAM_VIEC = {
    BASE: `${API_BASE.ADMIN}/lich-lam-viec`,
    SCHEDULES: `${API_BASE.ADMIN}/lich-lam-viec/schedules`,
    SHIFTS: `${API_BASE.ADMIN}/lich-lam-viec/shifts`,
    ACTIVITIES: `${API_BASE.ADMIN}/lich-lam-viec/activities`,
    ATTENDANCE: `${API_BASE.ADMIN}/lich-lam-viec/attendance`,
    AUTO_SCHEDULE: `${API_BASE.ADMIN}/lich-lam-viec/auto-schedule`
};

export const API_CUSTOMER = {
    ORDER: '/customer/order',
    CHECKOUT: '/customer/order/checkout',
    MY_ORDERS: '/customer/order/my-orders',
    VOUCHERS: '/customer/order/vouchers'
};
