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

    it('blocks STAFF from admin-only routes including /admin/thanh-toan, /admin/lich-su-kho, /admin/quan-ly-file, /admin/giao-ca', () => {
        authMocks.daDangNhap.mockReturnValue(true);
        authMocks.layUserHienTai.mockReturnValue({ role: 'STAFF' });

        for (const restricted of ['/admin/thong-ke', '/admin/thanh-toan', '/admin/lich-su-kho', '/admin/quan-ly-file', '/admin/giao-ca']) {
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
});
