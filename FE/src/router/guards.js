import { dichVuXacThuc } from '@/services/auth/dichVuXacThuc';
import { PATH } from './routePaths';
import { APP_ROLES, isRoleAdmin, isRoleStaff, isRoleCustomer } from '@/constants/appConstants';

export function requireAuth(to, from, next) {
    if (dichVuXacThuc.daDangNhap()) {
        const user = dichVuXacThuc.layUserHienTai();
        const isAdmin = isRoleAdmin(user?.role);
        const isStaff = isRoleStaff(user?.role);
        const isCustomer = isRoleCustomer(user?.role);

        // Nếu là khách hàng cố tình truy cập vào vùng quản trị (admin)
        if (to.path.startsWith('/admin') && isCustomer) {
            next('/'); // Chuyển hướng về trang chủ của khách hàng
        } else if (!to.path.startsWith('/admin') && (isAdmin || isStaff)) {
            // Nếu là admin hoặc nhân viên mà cố tình truy cập các trang cá nhân/đơn hàng riêng biệt của khách hàng
            const customerOnlyPaths = [PATH.ORDERS, PATH.PROFILE, PATH.CHECKOUT, PATH.FAVORITES, '/thanh-toan'];
            if (customerOnlyPaths.some((p) => to.path === p || to.path.startsWith(p + '/'))) {
                next(isStaff ? PATH.BAN_HANG : PATH.DASHBOARD); // Chuyển hướng về trang quản trị phù hợp vai trò
            } else {
                next();
            }
        } else if (to.path.startsWith('/admin') && isStaff) {
            // Chặn nhân viên truy cập các trang chỉ dành cho admin
            const adminOnlyPaths = [
                PATH.THONG_KE,
                PATH.NHAN_VIEN,
                PATH.PHIEU_GIAM_GIA,
                PATH.DOT_GIAM_GIA,
                PATH.THUOC_TINH,
                PATH.SAN_PHAM,
                PATH.LICH_SU_KHO,
                PATH.THANH_TOAN,
                PATH.QUAN_LY_FILE,
                PATH.BAN_GIAO_CA,
                PATH.LICH_SU_GIAO_CA,
                PATH.LICH_CA_LAM,
                PATH.LICH_SU_HOAT_DONG,
                '/admin/cham-cong'
            ];
            if (adminOnlyPaths.some((p) => to.path === p || to.path.startsWith(p + '/'))) {
                next(PATH.BAN_HANG); // Chuyển hướng về trang bán hàng
            } else {
                next();
            }
        } else {
            next();
        }
    } else {
        // Chỉ bắt đăng nhập nếu cố tình truy cập vào vùng quản trị (admin)
        if (to.path.startsWith('/admin')) {
            // Tránh vòng lặp vô hạn khi đang truy cập trang đăng nhập admin
            if (to.path === PATH.ADMIN_LOGIN || to.path === PATH.ADMIN_REGISTER) {
                next();
            } else {
                next(PATH.ADMIN_LOGIN);
            }
        } else if (to.meta?.requiresCustomerAuth) {
            const allowGuestTracking = Boolean(to.meta?.allowGuestOrderTracking && to.query?.code && to.query?.phone);
            if (allowGuestTracking) {
                next();
            } else {
                next(PATH.LOGIN);
            }
        } else {
            // Các trang công khai (Landing, Shoes, Detail...) luôn cho phép vào mà không cần login
            next();
        }
    }
}

export function requireGuest(to, from, next) {
    const user = dichVuXacThuc.layUserHienTai();
    if (!dichVuXacThuc.daDangNhap() || !user) {
        next();
    } else {
        if (isRoleCustomer(user.role)) {
            next('/'); // Đã đăng nhập với tư cách khách hàng thì đưa về trang chủ
        } else if (isRoleAdmin(user.role) || isRoleStaff(user.role)) {
            next(isRoleStaff(user.role) ? PATH.BAN_HANG : PATH.DASHBOARD); // Đã đăng nhập với tư cách admin/staff thì đưa về trang phù hợp
        } else {
            next('/');
        }
    }
}

export function requireRole(role) {
    return (to, from, next) => {
        if (dichVuXacThuc.daDangNhap() && dichVuXacThuc.coVaiTro(role)) {
            next();
        } else {
            if (to.path.startsWith('/admin')) {
                next(PATH.ADMIN_LOGIN);
            } else {
                next(PATH.LOGIN);
            }
        }
    };
}
