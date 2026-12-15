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
            const customerOnlyPaths = ['/my-orders', '/profile', '/thanh-toan'];
            if (customerOnlyPaths.some((p) => to.path.startsWith(p))) {
                next(PATH.DASHBOARD); // Chuyển hướng về trang dashboard quản trị
            } else {
                next();
            }
        } else if (to.path.startsWith('/admin') && isStaff) {
            // Chặn nhân viên truy cập các trang chỉ dành cho admin
            const adminOnlyPaths = [
                '/admin/thong-ke',
                '/admin/nhan-vien',
                '/admin/phieu-giam-gia',
                '/admin/dot-giam-gia',
                '/admin/thuoc-tinh',
                '/admin/san-pham',
                '/admin/lich-su-kho',
                '/admin/thanh-toan',
                '/admin/quan-ly-file',
                '/admin/giao-ca',
                '/admin/lich-ca-lam',
                '/admin/lich-su-hoat-dong',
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
