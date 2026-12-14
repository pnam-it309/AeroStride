import axios from 'axios';
import { useUIStore } from '@/stores/ui';
import { API_AUTH, API_DEFAULTS } from '@/constants/apiPaths';
import { getLocale, t } from '@/i18n';
import { logStructuredError, parseApiError } from '@/utils/errorUtils';

let requestSequence = 0;

const generateRequestId = () => {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
        return crypto.randomUUID();
    }
    requestSequence += 1;
    return `req-${Date.now()}-${requestSequence}`;
};

let API_BASE_URL = import.meta.env.VITE_API_URL || API_DEFAULTS.PREFIX;

// Remove trailing slash if present
if (API_BASE_URL && API_BASE_URL.endsWith('/')) {
    API_BASE_URL = API_BASE_URL.slice(0, -1);
}

const api = axios.create({
    baseURL: API_BASE_URL,
    timeout: 15000,
    headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json'
    }
});

// Request interceptor: Phân loại Loader
api.interceptors.request.use(
    (config) => {
        try {
            const uiStore = useUIStore();
            const method = (config.method || 'get').toLowerCase();
            const url = config.url || '';

            // Không hiển thị thanh bar trên đỉnh cho:
            // 1. Chat, POS, GHN, sinh mã code
            // 2. Các truy vấn GET dữ liệu bảng/tìm kiếm/lọc/phân trang/counts (vì AdminTable đã có skeleton & fetching bar cục bộ)
            const isSilentUrl =
                url.includes('/chat') || url.includes('/admin/ban-hang') || url.includes('/ghn') || url.includes('/common/code/generate');

            const isTableOrQueryGet =
                method === 'get' &&
                (url.includes('/phan-trang') ||
                    url.includes('/search') ||
                    url.includes('/counts') ||
                    url.includes('/form-options') ||
                    url.includes('/max-price') ||
                    url.includes('/options') ||
                    url.includes('/thuoc-tinh') ||
                    url.includes('/variants') ||
                    url.includes('/thong-ke') ||
                    url.includes('/dia-chi') ||
                    url.includes('/hien-thi') ||
                    url.includes('/san-pham') ||
                    url.includes('/hoa-don') ||
                    url.includes('/khach-hang') ||
                    url.includes('/nhan-vien') ||
                    url.includes('/dot-giam-gia') ||
                    url.includes('/phieu-giam-gia'));

            if (config.silent || isSilentUrl || isTableOrQueryGet) {
                // Không kích hoạt progress bar toàn cục
            } else if (config.bigOp) {
                uiStore.showLoading(config.loadingMessage || t('common.processing'));
            } else {
                uiStore.startProgress();
            }
        } catch (e) {
            if (import.meta.env.DEV) {
                console.warn('LoaderStore not ready');
            }
        }

        const token = sessionStorage.getItem('accessToken');
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
        }
        config.headers['Accept-Language'] = getLocale();
        if (!config.headers['X-Request-Id']) {
            config.headers['X-Request-Id'] = generateRequestId();
        }
        return config;
    },
    (error) => {
        try {
            const uiStore = useUIStore();
            uiStore.stopProgress();
            uiStore.hideLoading();
        } catch (e) {}
        return Promise.reject(error);
    }
);

let activeRefreshPromise = null;

const refreshAccessToken = async () => {
    if (activeRefreshPromise) {
        return activeRefreshPromise;
    }
    const refreshToken = sessionStorage.getItem('refreshToken');
    if (!refreshToken) {
        throw new Error('Missing refresh token');
    }
    activeRefreshPromise = axios
        .post(`${API_BASE_URL}${API_AUTH.REFRESH}`, { refreshToken }, { timeout: 15000 })
        .then((res) => {
            const payload = res?.data?.data;
            if (!payload?.accessToken) {
                throw new Error('Invalid refresh response');
            }
            sessionStorage.setItem('accessToken', payload.accessToken);
            if (payload.refreshToken) {
                sessionStorage.setItem('refreshToken', payload.refreshToken);
            }
            return payload.accessToken;
        })
        .finally(() => {
            activeRefreshPromise = null;
        });
    return activeRefreshPromise;
};

const clearSessionAndRedirectOnUnauthorized = () => {
    sessionStorage.clear();
    const currentPath = window.location.pathname;
    const isAdminPath = currentPath.startsWith('/admin') && currentPath !== '/admin/login';
    const isCustomerAuthPath = ['/profile', '/my-orders', '/favorites'].some((path) => currentPath.startsWith(path));

    if (isAdminPath) {
        window.location.href = '/admin/login';
    } else if (isCustomerAuthPath) {
        window.location.href = '/user/login';
    }
};

// Response interceptor: Tắt Loader và Xử lý lỗi tập trung
api.interceptors.response.use(
    (response) => {
        try {
            const uiStore = useUIStore();
            const isChat = response.config?.url && response.config.url.includes('/chat');
            if (!response.config?.silent && !isChat) {
                uiStore.stopProgress();
                uiStore.hideLoading();
            }
        } catch (e) {}
        return response;
    },
    async (error) => {
        try {
            const uiStore = useUIStore();
            const isChat = error.config?.url && error.config.url.includes('/chat');
            if (!error.config?.silent && !isChat) {
                uiStore.stopProgress();
                uiStore.hideLoading();
            }
        } catch (e) {}

        // Ghi log có cấu trúc 1 lần duy nhất (kèm traceId, code, status, redaction dữ liệu nhạy cảm)
        logStructuredError('API Service', error);
        if (error && typeof error === 'object') {
            error._loggedByInterceptor = true;
        }

        // Gắn thông tin lỗi chuẩn hóa & đã i18n vào object error
        const parsedError = parseApiError(error);
        error.userMessage = parsedError.message;
        error.errorCode = parsedError.code;
        error.traceId = parsedError.traceId;
        error.fieldErrors = parsedError.fieldErrors;

        if (error.response) {
            const status = error.response.status;
            const originalRequest = error.config || {};
            const requestUrl = originalRequest.url || '';
            const isAuthEndpoint =
                requestUrl.includes('/auth/login') ||
                requestUrl.includes('/auth/social-login') ||
                requestUrl.includes('/auth/register') ||
                requestUrl.includes('/auth/refresh');

            if (status === 401 && !isAuthEndpoint && !originalRequest._retry) {
                originalRequest._retry = true;
                try {
                    const newAccessToken = await refreshAccessToken();
                    originalRequest.headers = originalRequest.headers || {};
                    originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
                    return api(originalRequest);
                } catch {
                    clearSessionAndRedirectOnUnauthorized();
                }
            } else if (status === 401 && !isAuthEndpoint) {
                clearSessionAndRedirectOnUnauthorized();
            }
        }

        return Promise.reject(error);
    }
);

export default api;
