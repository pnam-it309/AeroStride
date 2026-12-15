import api from '../apiService';
import { API_COMMON } from '@/constants/apiPaths';

export const dichVuThanhToan = {
    async layPhuongThucThanhToan() {
        const response = await api.get(`${API_COMMON.PAYMENT}/methods`);
        return response.data?.data || [];
    },

    async layGiaoDichThanhToan(params = {}) {
        const response = await api.get(`${API_COMMON.PAYMENT}/transactions`, { params });
        return response.data?.data || { content: [], totalElements: 0 };
    },

    async layThongKeThanhToan() {
        const response = await api.get(`${API_COMMON.PAYMENT}/statistics`);
        return (
            response.data?.data || {
                totalRevenue: 0,
                todayRevenue: 0,
                successfulPayments: 0,
                failedPayments: 0,
                refundAmount: 0
            }
        );
    }
};
