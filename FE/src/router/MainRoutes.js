import { PATH } from './routePaths';

const MainRoutes = {
    path: '/',
    meta: {
        requiresAuth: true
    },
    component: () => import('@/layouts/full/FullLayout.vue'),
    children: [
        {
            name: 'Thống kê',
            path: PATH.THONG_KE,
            component: () => import('@/views/modules/ThongKe.vue')
        },
        {
            name: 'BanHang',
            path: PATH.BAN_HANG,
            component: () => import('@/views/modules/banhang/BanHang.vue')
        },
        {
            name: 'HoSoCaNhan',
            path: PATH.HO_SO,
            component: () => import('@/views/modules/hoso/HoSoCaNhan.vue')
        },
        {
            name: 'SanPham',
            path: PATH.SAN_PHAM,
            component: () => import('@/views/modules/san-pham/SanPham.vue')
        },
        {
            name: 'BienTheSanPham',
            path: PATH.BIEN_THE_SAN_PHAM,
            component: () => import('@/views/modules/bien-the-san-pham/BienTheSanPham.vue')
        },
        {
            name: 'SanPhamForm',
            path: `${PATH.SAN_PHAM_FORM}/:id?`,
            component: () => import('@/views/modules/san-pham/SanPhamForm.vue')
        },
        {
            name: 'KhachHang',
            path: PATH.KHACH_HANG,
            component: () => import('@/views/modules/khachhang/KhachHang.vue')
        },
        {
            name: 'KhachHangForm',
            path: `${PATH.KHACH_HANG_FORM}/:id?`,
            component: () => import('@/views/modules/khachhang/KhachHangForm.vue')
        },
        {
            name: 'KhachHangDetail',
            path: `${PATH.KHACH_HANG_DETAIL}/:id`,
            component: () => import('@/views/modules/khachhang/KhachHangForm.vue')
        },
        {
            name: 'HoaDon',
            path: PATH.HOA_DON,
            component: () => import('@/views/modules/hoa-don/HoaDon.vue')
        },
        {
            name: 'HoaDonChiTiet',
            path: `${PATH.HOA_DON_CHI_TIET}/:id`,
            component: () => import('@/views/modules/hoa-don/HoaDonChiTiet.vue')
        },
        {
            name: 'NhanVien',
            path: PATH.NHAN_VIEN,
            component: () => import('@/views/modules/nhanvien/NhanVien.vue')
        },
        {
            name: 'NhanVienForm',
            path: `${PATH.NHAN_VIEN_FORM}/:id?`,
            component: () => import('@/views/modules/nhanvien/NhanVienForm.vue')
        },
        {
            name: 'NhanVienDetail',
            path: `${PATH.NHAN_VIEN_DETAIL}/:id`,
            component: () => import('@/views/modules/nhanvien/NhanVienForm.vue')
        },
        {
            name: 'DotGiamGia',
            path: PATH.DOT_GIAM_GIA,
            component: () => import('@/views/modules/dot-giam-gia/DotGiamGia.vue')
        },
        {
            name: 'DotGiamGiaForm',
            path: `${PATH.DOT_GIAM_GIA_FORM}/:id?`,
            component: () => import('@/views/modules/dot-giam-gia/DotGiamGiaForm.vue')
        },
        {
            name: 'DotGiamGiaDetail',
            path: `${PATH.DOT_GIAM_GIA_DETAIL}/:id`,
            component: () => import('@/views/modules/dot-giam-gia/DotGiamGiaForm.vue')
        },
        {
            name: 'PhieuGiamGia',
            path: PATH.PHIEU_GIAM_GIA,
            component: () => import('@/views/modules/phieu-giam-gia/PhieuGiamGia.vue')
        },
        {
            name: 'PhieuGiamGiaForm',
            path: `${PATH.PHIEU_GIAM_GIA_FORM}/:id?`,
            component: () => import('@/views/modules/phieu-giam-gia/PhieuGiamGiaForm.vue')
        },
        {
            name: 'PhieuGiamGiaDetail',
            path: `${PATH.PHIEU_GIAM_GIA_DETAIL}/:id`,
            component: () => import('@/views/modules/phieu-giam-gia/PhieuGiamGiaForm.vue')
        },
        {
            name: 'ThuocTinh',
            path: `${PATH.THUOC_TINH}/:tab?`,
            component: () => import('@/views/modules/thuoctinh/ThuocTinh.vue')
        },
        {
            name: 'ThanhToan',
            path: PATH.THANH_TOAN,
            component: () => import('@/views/modules/ThanhToan.vue')
        },
        {
            name: 'QuanLyLienHe',
            path: PATH.LIEN_HE,
            component: () => import('@/views/modules/lien-he/QuanLyLienHe.vue')
        },
        {
            name: 'QuanLyDoiTra',
            path: PATH.DOI_TRA,
            component: () => import('@/views/modules/doi-tra/QuanLyDoiTra.vue')
        },
        {
            name: 'QuanLyKho',
            path: PATH.LICH_SU_KHO,
            component: () => import('@/views/modules/kho/QuanLyKho.vue')
        },
        {
            name: 'QuanLyNoiDung',
            path: PATH.CMS_NOI_DUNG,
            component: () => import('@/views/modules/cms/QuanLyNoiDung.vue')
        },
        {
            name: 'DanhGia',
            path: PATH.DANH_GIA,
            component: () => import('@/views/modules/danh-gia/DanhGia.vue')
        },
        {
            name: 'QuanLyFile',
            path: PATH.QUAN_LY_FILE,
            component: () => import('@/views/modules/QuanLyFile.vue')
        },
        {
            path: '/quan-ly-file',
            redirect: PATH.QUAN_LY_FILE
        },

        {
            name: 'QuanLyChat',
            path: PATH.QUAN_LY_CHAT,
            component: () => import('@/views/chat/ChatManagement.vue')
        },
        {
            name: 'LichLamViec',
            path: PATH.LICH_LAM_VIEC,
            component: () => import('@/views/modules/lich-lam-viec/LichLamViec.vue')
        },
        {
            name: 'LichCaLam',
            path: PATH.LICH_CA_LAM,
            component: () => import('@/views/modules/lich-lam-viec/LichCaLam.vue')
        },
        {
            name: 'LichSuHoatDong',
            path: PATH.LICH_SU_HOAT_DONG,
            component: () => import('@/views/modules/lich-lam-viec/LichSuHoatDong.vue')
        },
        {
            name: 'BanGiaoCa',
            path: PATH.BAN_GIAO_CA,
            component: () => import('@/views/modules/lich-lam-viec/BanGiaoCa.vue')
        },
        {
            path: PATH.LICH_SU_GIAO_CA,
            redirect: PATH.LICH_SU_HOAT_DONG
        }
    ]
};

export default MainRoutes;
