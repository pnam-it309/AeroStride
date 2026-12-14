/**
 * Intelligent Route and Component Preloader
 * Proactively preloads chunk files during browser idle time or on hover
 * to eliminate first-load lag when switching screens.
 */

import { PATH } from '@/router/routePaths';

const routeModuleMap = {
    [PATH.DASHBOARD]: () => import('@/views/modules/ThongKe.vue'),
    [PATH.BAN_HANG]: () => import('@/views/modules/banhang/BanHang.vue'),
    [PATH.SAN_PHAM]: () => import('@/views/modules/san-pham/SanPham.vue'),
    [PATH.BIEN_THE_SAN_PHAM]: () => import('@/views/modules/bien-the-san-pham/BienTheSanPham.vue'),
    [PATH.HOA_DON]: () => import('@/views/modules/hoa-don/HoaDon.vue'),
    [PATH.KHACH_HANG]: () => import('@/views/modules/khachhang/KhachHang.vue'),
    [PATH.NHAN_VIEN]: () => import('@/views/modules/nhanvien/NhanVien.vue'),
    [PATH.DOT_GIAM_GIA]: () => import('@/views/modules/dot-giam-gia/DotGiamGia.vue'),
    [PATH.PHIEU_GIAM_GIA]: () => import('@/views/modules/phieu-giam-gia/PhieuGiamGia.vue'),
    [PATH.THUOC_TINH]: () => import('@/views/modules/thuoctinh/ThuocTinh.vue'),
    [PATH.LICH_LAM_VIEC]: () => import('@/views/modules/lich-lam-viec/LichLamViec.vue'),
    [PATH.LICH_SU_HOAT_DONG]: () => import('@/views/modules/lich-lam-viec/LichSuHoatDong.vue'),
    [PATH.BAN_GIAO_CA]: () => import('@/views/modules/lich-lam-viec/BanGiaoCa.vue'),
    [PATH.QUAN_LY_CHAT]: () => import('@/views/chat/ChatManagement.vue')
};

const preloadedRoutes = new Set();

/**
 * Preload a specific route by path
 */
export const preloadRoute = (path) => {
    if (!path || preloadedRoutes.has(path)) return;
    const loader = routeModuleMap[path];
    if (loader) {
        preloadedRoutes.add(path);
        loader().catch(() => {
            // Non-blocking catch
            preloadedRoutes.delete(path);
        });
    }
};

/**
 * Preload all major application routes during browser idle time
 */
export const initRoutePreloader = () => {
    const preloadAll = () => {
        const paths = Object.keys(routeModuleMap);
        let index = 0;

        const loadNext = () => {
            if (index >= paths.length) return;
            const path = paths[index++];
            preloadRoute(path);
            // Slight delay between chunks to keep network/UI silky smooth
            if (typeof window !== 'undefined' && 'requestIdleCallback' in window) {
                window.requestIdleCallback(loadNext, { timeout: 2000 });
            } else {
                setTimeout(loadNext, 120);
            }
        };

        if (typeof window !== 'undefined' && 'requestIdleCallback' in window) {
            window.requestIdleCallback(loadNext, { timeout: 2000 });
        } else {
            setTimeout(loadNext, 500);
        }
    };

    if (typeof window !== 'undefined') {
        if (document.readyState === 'complete') {
            preloadAll();
        } else {
            window.addEventListener('load', preloadAll, { once: true });
        }
    }
};
