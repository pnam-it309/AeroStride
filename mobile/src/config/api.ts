/**
 * API Configuration for AeroStride Mobile
 * Matches BE routes: /api/v1/*
 */

import { Platform } from 'react-native';

// Android emulator uses 10.0.2.2 to access host machine's localhost.
const DEV_HOST = Platform.OS === 'android' ? '10.0.2.2' : 'localhost';
const DEV_ORIGIN = process.env.EXPO_PUBLIC_API_URL || `http://${DEV_HOST}:8080`;
const PROD_ORIGIN = process.env.EXPO_PUBLIC_API_URL || 'https://aerostride.onrender.com';

export const API_CONFIG = {
  ORIGIN: __DEV__ ? DEV_ORIGIN : PROD_ORIGIN,
  BASE_URL: __DEV__ ? `${DEV_ORIGIN}/api/v1` : `${PROD_ORIGIN}/api/v1`,
  WS_URL: __DEV__
    ? `${DEV_ORIGIN.replace(/^http/, 'ws')}/ws`
    : `${PROD_ORIGIN.replace(/^http/, 'ws')}/ws`,
  // Raw WebSocket endpoint of the SockJS `/ws-chat` endpoint, used by @stomp/stompjs
  // directly (SockJS protocol itself is not React Native friendly).
  CHAT_WS_URL: __DEV__
    ? `${DEV_ORIGIN.replace(/^http/, 'ws')}/ws-chat/websocket`
    : `${PROD_ORIGIN.replace(/^http/, 'ws')}/ws-chat/websocket`,
  TIMEOUT: 15000,
};

// API Endpoints - mirrors BE RoutesConstant.java
export const API_PATHS = {
  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register',
    SOCIAL_LOGIN: '/auth/social-login',
    LOGOUT: '/auth/logout',
    REFRESH: '/auth/refresh-token',
    FORGOT_PASSWORD: '/auth/forgot-password',
    VERIFY_OTP: '/auth/verify-otp',
    RESET_PASSWORD: '/auth/reset-password',
  },
  CHAT: {
    SEND: '/customer/chat/send',
    HISTORY: '/customer/chat/history',
    WELCOME_SUGGESTIONS: '/customer/chat/welcome-suggestions',
  },
  CUSTOMER: {
    PRODUCTS: '/customer/san-pham/hien-thi',
    PRODUCT_FILTERS: '/customer/san-pham/filters',
    PRODUCT_DETAIL: (id: string) => `/customer/san-pham/detail/${id}`,
    LANDING_PRODUCTS: '/customer/landing/products',
  },
  PROFILE: {
    ME: '/customer/profile/me',
    UPDATE: '/customer/profile/update',
    CHANGE_PASSWORD: '/customer/profile/change-password',
    ADDRESSES: '/customer/profile/addresses',
    ADDRESS_BY_ID: (id: string) => `/customer/profile/addresses/${id}`,
    ADDRESS_DEFAULT: (id: string) => `/customer/profile/addresses/${id}/default`,
  },
  ORDER: {
    CHECKOUT: '/customer/order/checkout',
    MY_ORDERS: '/customer/order/my-orders',
    TRACK: '/customer/order/track',
    DETAIL: (id: string) => `/customer/order/${id}`,
    CANCEL: (id: string) => `/customer/order/${id}/cancel`,
    UPDATE_SHIPPING: (id: string) => `/customer/order/${id}/shipping`,
    UPDATE_ITEMS: (id: string) => `/customer/order/${id}/items`,
    VOUCHERS: '/customer/order/vouchers',
    VNPAY_URL: (id: string) => `/customer/order/${id}/vnpay-url`,
  },
  DOI_TRA: {
    CREATE: '/customer/doi-tra',
    BY_ORDER: (orderId: string) => `/customer/doi-tra/order/${orderId}`,
  },
  WISHLIST: {
    LIST: '/customer/wishlist',
    ITEM: (sanPhamId: string) => `/customer/wishlist/${sanPhamId}`,
    SYNC: '/customer/wishlist/sync',
  },
  LOYALTY: {
    ME: '/customer/loyalty/me',
    REDEEM: '/customer/loyalty/redeem',
  },
  VOUCHER: {
    LIST: '/customer/phieu-giam-gia/hien-thi',
  },
  REVIEW: {
    SUBMIT: '/customer/review/submit',
    PRODUCT_REVIEWS: (id: string) => `/customer/review/product/${id}`,
    CHECK_ELIGIBILITY: '/customer/review/check-eligibility',
  },
  PAYMENT: {
    CREATE: '/payment/create',
  },
  STORAGE: {
    FILES: '/storage/files',
    UPLOAD: '/storage/upload',
  },
} as const;
