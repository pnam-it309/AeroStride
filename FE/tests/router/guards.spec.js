import { describe, it, expect, vi, beforeEach } from 'vitest';

const authMocks = vi.hoisted(() => ({
    daDangNhap: vi.fn(),
    layUserHienTai: vi.fn()
}));

vi.mock('@/services/auth/dichVuXacThuc', () => ({
    dichVuXacThuc: authMocks
}));

import { requireAuth } from '@/router/guards';
import { PATH } from '@/router/routePaths';
import MainRoutes from '@/router/MainRoutes';
import { router } from '@/router/index';

describe('Router RBAC & File Manager protection', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('mounts QuanLyFile inside /admin path', () => {
        const fileRoute = MainRoutes.children.find((r) => r.name === 'QuanLyFile');
        expect(fileRoute?.path).toBe('/admin/quan-ly-file');
    });

    it('redirects unauthenticated user on /admin/quan-ly-file to admin login', () => {
        authMocks.daDangNhap.mockReturnValue(false);
        const next = vi.fn();
        requireAuth({ path: '/admin/quan-ly-file' }, {}, next);
        expect(next).toHaveBeenCalledWith(PATH.ADMIN_LOGIN);
    });

    it('blocks STAFF from admin-only routes including /admin/thanh-toan, /admin/lich-su-kho, /admin/quan-ly-file, /admin/giao-ca, /admin/ban-giao-ca', () => {
        authMocks.daDangNhap.mockReturnValue(true);
        authMocks.layUserHienTai.mockReturnValue({ role: 'STAFF' });

        for (const restricted of [
            '/admin/thong-ke',
            '/admin/thanh-toan',
            '/admin/lich-su-kho',
            '/admin/quan-ly-file',
            '/admin/giao-ca',
            PATH.BAN_GIAO_CA
        ]) {
            const next = vi.fn();
            requireAuth({ path: restricted }, {}, next);
            expect(next).toHaveBeenCalledWith(PATH.BAN_HANG);
        }

        const allowSales = vi.fn();
        requireAuth({ path: '/admin/ban-hang' }, {}, allowSales);
        expect(allowSales).toHaveBeenCalledWith();
    });

    it('allows ADMIN on /admin/quan-ly-file and redirects CUSTOMER back to storefront', () => {
        authMocks.daDangNhap.mockReturnValue(true);

        authMocks.layUserHienTai.mockReturnValue({ role: 'ADMIN' });
        const adminNext = vi.fn();
        requireAuth({ path: '/admin/quan-ly-file' }, {}, adminNext);
        expect(adminNext).toHaveBeenCalledWith();

        authMocks.layUserHienTai.mockReturnValue({ role: 'CUSTOMER' });
        const custNext = vi.fn();
        requireAuth({ path: '/admin/quan-ly-file' }, {}, custNext);
        expect(custNext).toHaveBeenCalledWith('/');
    });

    it('blocks ADMIN and STAFF from customer-facing pages and redirects to role home', () => {
        authMocks.daDangNhap.mockReturnValue(true);

        for (const [role, expectedTarget] of [
            ['ADMIN', PATH.DASHBOARD],
            ['STAFF', PATH.BAN_HANG]
        ]) {
            authMocks.layUserHienTai.mockReturnValue({ role });
            for (const customerPath of ['/my-orders', '/my-orders/hd-1', '/profile', '/checkout', '/favorites']) {
                const next = vi.fn();
                requireAuth({ path: customerPath }, {}, next);
                expect(next).toHaveBeenCalledWith(expectedTarget);
            }
        }
    });

    it('requires customer auth on /favorites and /my-orders/:id unless guest tracking query params are provided', () => {
        authMocks.daDangNhap.mockReturnValue(false);
        authMocks.layUserHienTai.mockReturnValue(null);

        const favNext = vi.fn();
        requireAuth({ path: '/favorites', meta: { requiresCustomerAuth: true }, query: {} }, {}, favNext);
        expect(favNext).toHaveBeenCalledWith(PATH.LOGIN);

        const detailNoQueryNext = vi.fn();
        requireAuth(
            { path: '/my-orders/hd-1', meta: { requiresCustomerAuth: true, allowGuestOrderTracking: true }, query: {} },
            {},
            detailNoQueryNext
        );
        expect(detailNoQueryNext).toHaveBeenCalledWith(PATH.LOGIN);

        const detailMissingPhoneNext = vi.fn();
        requireAuth(
            {
                path: '/my-orders/hd-1',
                meta: { requiresCustomerAuth: true, allowGuestOrderTracking: true },
                query: { code: 'HD001' }
            },
            {},
            detailMissingPhoneNext
        );
        expect(detailMissingPhoneNext).toHaveBeenCalledWith(PATH.LOGIN);

        const guestTrackingNext = vi.fn();
        requireAuth(
            {
                path: '/my-orders/hd-1',
                meta: { requiresCustomerAuth: true, allowGuestOrderTracking: true },
                query: { code: 'HD001', phone: '0901234567' }
            },
            {},
            guestTrackingNext
        );
        expect(guestTrackingNext).toHaveBeenCalledWith();
    });

    it('configures requiresCustomerAuth on OrderDetail and FavoritesPage routes in router/index.js', () => {
        const routes = router.getRoutes();
        const orderDetailRoute = routes.find((r) => r.name === 'OrderDetail');
        const favoritesRoute = routes.find((r) => r.name === 'FavoritesPage');

        expect(orderDetailRoute?.meta?.requiresCustomerAuth).toBe(true);
        expect(orderDetailRoute?.meta?.allowGuestOrderTracking).toBe(true);
        expect(favoritesRoute?.meta?.requiresCustomerAuth).toBe(true);
    });
});
