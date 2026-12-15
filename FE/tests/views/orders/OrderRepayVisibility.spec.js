import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import i18n, { setLocale, t } from '@/i18n';
import vuetify from '@/plugins/vuetify';
import OrderDetailPage from '@/views/pages/orders/OrderDetailPage.vue';
import MyOrdersPage from '@/views/pages/orders/MyOrdersPage.vue';

const mockRoute = vi.hoisted(() => ({
    params: { id: 'hd-1' },
    query: {}
}));

const mockRouter = vi.hoisted(() => ({
    push: vi.fn(),
    replace: vi.fn()
}));

const orderServiceMocks = vi.hoisted(() => ({
    layChiTietDonHang: vi.fn(),
    layDonHangCuaToi: vi.fn(),
    layThongKeDonHang: vi.fn().mockResolvedValue({}),
    taoUrlThanhToanLai: vi.fn(),
    huyDonHang: vi.fn(),
    capNhatThongTinNhanHang: vi.fn(),
    capNhatSanPham: vi.fn()
}));

const authMocks = vi.hoisted(() => ({
    daDangNhap: vi.fn(() => true),
    layUserHienTai: vi.fn(() => ({ username: 'khach', role: 'CUSTOMER' }))
}));

const toastMocks = vi.hoisted(() => ({
    success: vi.fn(),
    error: vi.fn(),
    warning: vi.fn(),
    info: vi.fn()
}));

vi.mock('vue-router', () => ({
    useRoute: () => mockRoute,
    useRouter: () => mockRouter
}));

vi.mock('@/services/public/dichVuDatHang', () => ({
    dichVuDatHang: orderServiceMocks
}));

vi.mock('@/services/auth/dichVuXacThuc', () => ({
    dichVuXacThuc: authMocks
}));

vi.mock('@/stores/toastStore', () => ({
    useToastStore: () => toastMocks
}));

vi.mock('@/stores/cartStore', () => ({
    useCartStore: () => ({ addItem: vi.fn() })
}));

vi.mock('@/services/apiService', () => ({
    default: {
        get: vi.fn().mockResolvedValue({ data: { data: [] } }),
        post: vi.fn().mockResolvedValue({ data: { data: {} } })
    }
}));

const globalMountOptions = {
    stubs: {
        MainHeader: true,
        MainFooter: true,
        CustomerChat: true,
        StorePageHeader: true,
        SafeProductImage: true,
        ReviewModal: true,
        RouterLink: true
    }
};

function makeOrder(overrides = {}) {
    return {
        id: 'hd-1',
        maHoaDon: 'HD20260001',
        trangThai: 'CHO_XAC_NHAN',
        ngayTao: '2026-12-15T10:00:00',
        tongTien: 1200000,
        tongTienSauGiam: 1200000,
        phiVanChuyen: 30000,
        daThanhToan: false,
        laTienMat: false,
        phuongThucThanhToan: 'VNPAY',
        choPhepThanhToanLai: undefined,
        tenNguoiNhan: 'Nguyễn Văn A',
        soDienThoaiNguoiNhan: '0901234567',
        diaChiNguoiNhan: '21A Lê Đức Thọ',
        items: [
            {
                idChiTietSanPham: 'ctsp-1',
                tenSanPham: 'AeroStride Runner',
                size: '42',
                mauSac: 'Đen',
                soLuong: 1,
                donGia: 1170000
            }
        ],
        ...overrides
    };
}

describe('COD vs VNPay repay button visibility', () => {
    beforeEach(() => {
        vi.clearAllMocks();
        setActivePinia(createPinia());
        global.ResizeObserver = class {
            observe() {}
            unobserve() {}
            disconnect() {}
        };
        mockRoute.params = { id: 'hd-1' };
        mockRoute.query = {};
        setLocale('vi');
    });

    it('hides VNPay repay button on OrderDetailPage for COD order even when unpaid and CHO_XAC_NHAN', async () => {
        orderServiceMocks.layChiTietDonHang.mockResolvedValue(
            makeOrder({
                laTienMat: true,
                phuongThucThanhToan: 'COD',
                choPhepThanhToanLai: false,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            })
        );

        const wrapper = mount(OrderDetailPage, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                ...globalMountOptions
            }
        });
        await flushPromises();

        expect(wrapper.text()).not.toContain('Thanh toán lại');
        expect(wrapper.text()).not.toContain('Pay again');
        expect(wrapper.text()).not.toContain('Pay again via VNPay');
    });

    it('hides VNPay repay button on OrderDetailPage when COD laTienMat=true even if choPhepThanhToanLai is omitted', async () => {
        orderServiceMocks.layChiTietDonHang.mockResolvedValue(
            makeOrder({
                laTienMat: true,
                phuongThucThanhToan: 'TIEN_MAT',
                choPhepThanhToanLai: undefined,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            })
        );

        const wrapper = mount(OrderDetailPage, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                ...globalMountOptions
            }
        });
        await flushPromises();

        expect(wrapper.text()).not.toContain('Thanh toán lại');
        expect(wrapper.text()).not.toContain('Pay again');
    });

    it('shows VNPay repay button on OrderDetailPage for unpaid VNPay order at CHO_XAC_NHAN', async () => {
        orderServiceMocks.layChiTietDonHang.mockResolvedValue(
            makeOrder({
                laTienMat: false,
                phuongThucThanhToan: 'VNPAY',
                choPhepThanhToanLai: true,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            })
        );

        const wrapper = mount(OrderDetailPage, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                ...globalMountOptions
            }
        });
        await flushPromises();

        expect(wrapper.text()).toContain('Thanh toán lại bằng VNPay');
    });

    it('hides VNPay repay button for COD orders and shows it only for unpaid VNPay orders on MyOrdersPage', async () => {
        orderServiceMocks.layDonHangCuaToi.mockResolvedValue([
            makeOrder({
                id: 'hd-cod',
                maHoaDon: 'HDCOD001',
                laTienMat: true,
                phuongThucThanhToan: 'COD',
                choPhepThanhToanLai: false,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            }),
            makeOrder({
                id: 'hd-vnpay',
                maHoaDon: 'HDVNPAY002',
                laTienMat: false,
                phuongThucThanhToan: 'VNPAY',
                choPhepThanhToanLai: true,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            })
        ]);

        const wrapper = mount(MyOrdersPage, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                ...globalMountOptions
            }
        });
        await flushPromises();

        const rows = wrapper.findAll('.order-row');
        expect(rows.length).toBe(2);

        const codRow = rows.find((r) => r.text().includes('HDCOD001'));
        const vnpayRow = rows.find((r) => r.text().includes('HDVNPAY002'));
        expect(codRow).toBeTruthy();
        expect(vnpayRow).toBeTruthy();
        expect(codRow.text()).not.toContain('Thanh toán lại');
        expect(vnpayRow.text()).toContain('Thanh toán lại');
    });

    it('hides repay button for cash/COD substring payment methods and renders pure English when locale is en', async () => {
        setLocale('en');
        orderServiceMocks.layChiTietDonHang.mockResolvedValue(
            makeOrder({
                laTienMat: false,
                phuongThucThanhToan: 'Thanh toán tiền mặt (COD)',
                choPhepThanhToanLai: undefined,
                daThanhToan: false,
                trangThai: 'CHO_XAC_NHAN'
            })
        );

        const wrapper = mount(OrderDetailPage, {
            global: {
                plugins: [createPinia(), i18n, vuetify],
                ...globalMountOptions
            }
        });
        await flushPromises();

        const text = wrapper.text();
        expect(text).not.toContain('Pay via VNPay');
        expect(text).not.toContain('Thanh toán lại');
        expect(text).toContain('Ordered Items');
        expect(text).toContain('Pending Confirmation');
        expect(text).toContain('Cash on Delivery');
        expect(text).not.toContain('Sản phẩm đã đặt');
        expect(text).not.toContain('Chờ xác nhận');
        expect(text).not.toContain('Chi tiết thanh toán');
    });
});
