/**
 * Axios API Client for AeroStride Mobile
 * Mirrors FE/src/services/apiService.js patterns
 */

import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { API_CONFIG, API_PATHS } from '@/config/api';
import { getActiveLocale, translate } from '@/i18n';
import { storage } from '@/utils/storage';

const apiClient = axios.create({
  baseURL: API_CONFIG.BASE_URL,
  timeout: API_CONFIG.TIMEOUT,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor - attach JWT token
apiClient.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    const token = await storage.getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error: AxiosError) => {
    return Promise.reject(error);
  }
);

let activeMobileRefreshPromise: Promise<string> | null = null;

const refreshMobileAccessToken = async (): Promise<string> => {
  if (activeMobileRefreshPromise) {
    return activeMobileRefreshPromise;
  }
  activeMobileRefreshPromise = (async () => {
    const refreshToken = await storage.getRefreshToken();
    if (!refreshToken) {
      throw new Error('Missing refresh token');
    }
    const response = await axios.post(
      `${API_CONFIG.BASE_URL}${API_PATHS.AUTH.REFRESH}`,
      { refreshToken }
    );
    const { accessToken, refreshToken: newRefreshToken } = response.data.data;
    await storage.setAccessToken(accessToken);
    if (newRefreshToken) {
      await storage.setRefreshToken(newRefreshToken);
    }
    return accessToken as string;
  })().finally(() => {
    activeMobileRefreshPromise = null;
  });
  return activeMobileRefreshPromise;
};

// Response interceptor - handle 401 and errors
apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    if (error.response?.status === 401 && !originalRequest._retry) {
      const url = originalRequest.url || '';
      const isAuthRequest =
        url.includes('/auth/login') ||
        url.includes('/auth/social-login') ||
        url.includes('/auth/register') ||
        url.includes('/auth/forgot-password') ||
        url.includes('/auth/verify-otp') ||
        url.includes('/auth/reset-password') ||
        url.includes('/auth/refresh');
      if (isAuthRequest) {
        return Promise.reject(error);
      }

      originalRequest._retry = true;

      try {
        const accessToken = await refreshMobileAccessToken();
        originalRequest.headers.Authorization = `Bearer ${accessToken}`;
        return apiClient(originalRequest);
      } catch (refreshError) {
        await storage.clearAuth();
        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

// Type for BE ApiResponse<T>
export interface ApiResponse<T> {
  success: boolean;
  status: number;
  message: string;
  data: T;
  code?: string;
  error?: string;
  timestamp?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  pageNumber: number;
  pageSize: number;
  last: boolean;
  currentPage?: number;
}

export function getApiErrorMessage(error: any, fallback?: string): string {
  const locale = getActiveLocale();
  const resolvedFallback = fallback || translate(locale, 'api.genericError');
  if (!error) return resolvedFallback;
  if (typeof error === 'string') return error;
  if (error.response?.data?.message) return error.response.data.message;
  if (error.response?.data?.error) return error.response.data.error;
  if (error.message === 'Network Error') return translate(locale, 'api.networkError');
  if (error.code === 'ECONNABORTED') return translate(locale, 'api.timeoutError');
  return error.message || resolvedFallback;
}

export default apiClient;
