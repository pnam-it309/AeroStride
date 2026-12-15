import { describe, it, expect, vi, beforeEach } from 'vitest';

const apiMocks = vi.hoisted(() => ({
    get: vi.fn(),
    post: vi.fn()
}));

vi.mock('@/services/apiService', () => ({
    default: apiMocks
}));

import { dichVuThanhToan } from '@/services/sales/dichVuThanhToan';
import viLocale from '@/i18n/locales/vi';
import enLocale from '@/i18n/locales/en';

function flattenKeys(obj, prefix = '') {
    return Object.entries(obj).flatMap(([key, val]) => {
        const next = prefix ? `${prefix}.${key}` : key;
        return val && typeof val === 'object' ? flattenKeys(val, next) : [next];
    });
}

describe('dichVuThanhToan real API wiring & i18n parity', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('fetches payment methods, transactions, and statistics from real BE endpoints without dead mock/refund methods', async () => {
        apiMocks.get.mockResolvedValueOnce({ data: { data: [{ id: '1', name: 'VNPay' }] } });
        const methods = await dichVuThanhToan.layPhuongThucThanhToan();
        expect(apiMocks.get).toHaveBeenCalledWith('/payment/methods');
        expect(methods).toHaveLength(1);

        apiMocks.get.mockResolvedValueOnce({ data: { data: { content: [{ id: 'gd-1' }], totalElements: 1 } } });
        const tx = await dichVuThanhToan.layGiaoDichThanhToan({ page: 0, size: 10 });
        expect(apiMocks.get).toHaveBeenCalledWith('/payment/transactions', { params: { page: 0, size: 10 } });
        expect(tx.totalElements).toBe(1);

        apiMocks.get.mockResolvedValueOnce({ data: { data: { totalRevenue: 1500000 } } });
        const stats = await dichVuThanhToan.layThongKeThanhToan();
        expect(apiMocks.get).toHaveBeenCalledWith('/payment/statistics');
        expect(stats.totalRevenue).toBe(1500000);

        expect(dichVuThanhToan.xuLyThanhToan).toBeUndefined();
        expect(dichVuThanhToan.hoanTien).toBeUndefined();
    });

    it('maintains identical translation keys across vi and en FE locales', () => {
        const viKeys = flattenKeys(viLocale).sort();
        const enKeys = flattenKeys(enLocale).sort();
        expect(viKeys).toEqual(enKeys);
    });
});
