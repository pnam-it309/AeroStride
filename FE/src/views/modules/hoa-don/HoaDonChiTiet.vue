<script setup>
import { PATH } from '@/router/routePaths';
import { ref, computed, onMounted, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { dichVuHoaDon } from '@/services/admin/dichVuHoaDon';
import { useNotifications } from '@/services/notificationService';
import { useHoaDonPrinter } from '@/composables/useHoaDonPrinter';
import {
    ChevronLeftIcon,
    PrinterIcon,
    PencilIcon,
    CalendarIcon,
    PackageIcon,
    UserIcon,
    MapPinIcon,
    CreditCardIcon,
    TruckIcon,
    CircleCheckIcon,
    CircleXIcon,
    CheckIcon,
    TrashIcon,
    PlusIcon,
    LayoutListIcon,
    LayoutGridIcon,
    AlertCircleIcon
} from 'vue-tabler-icons';
import { AdminConfirm, AdminBreadcrumbs, AdminTable, AdminPagination, AdminFilter } from '@/components/common';
import SafeProductImage from '../san-pham/components/SafeProductImage.vue';
import { formatCurrency, formatDate, formatDateTime } from '@/utils/formatters';
import { getOrderStatusMeta, getOrderStatusOrdinal } from '@/utils/orderStatus';
import { ORDER_STATUS, ORDER_STATUS_ORDINALS } from '@/constants/hoaDonConstants';

const route = useRoute();
const router = useRouter();
const { addNotification } = useNotifications();
const { printHoaDonById } = useHoaDonPrinter();

const loaded = ref(false);
const loading = ref(false);
const updatingStatus = ref(false);
const statusDialogOpen = ref(false);
const showHistoryModal = ref(false);
const selectedStatus = ref('');
const pendingStatus = ref('');

const editOrderDialogOpen = ref(false);
const activeTab = ref(0);
const editForm = ref({
    trangThai: '',
    tenNguoiNhan: '',
    soDienThoaiNguoiNhan: '',
    diaChiNguoiNhan: '',
    ghiChu: '',
    ghiChuTrangThai: ''
});

const order = ref({
    id: '',
    maHoaDon: '',
    tenKhachHang: '',
    emailKhachHang: '',
    soDienThoaiKhachHang: '',
    soDienThoaiNguoiNhan: '',
    trangThai: ORDER_STATUS.CHO_XAC_NHAN,
    ngayTao: '',
    tongTien: 0,
    tongTienSauGiam: 0,
    phiVanChuyen: 0,
    orderType: 'IN_STORE',
    deliveryMethod: 'TAKEAWAY',
    loaiDon: 'OFFLINE',
    diaChiNguoiNhan: '',
    ghiChu: '',
    listsHoaDonChiTiet: [],
    listsLichSuHoaDon: [],
    listsGiaoDichThanhToan: [],
    maPhieuGiamGia: null,
    tenPhieuGiamGia: null
});

// Product table logic
const productSearch = ref('');
const productColorFilter = ref(null);
const productSizeFilter = ref(null);

const maxOrderPrice = computed(() => {
    const items = order.value?.listsHoaDonChiTiet || [];
    if (!items.length) return 20000000; // fallback default
    const max = Math.max(...items.map((p) => Number(p.donGia) || 0));
    return max > 0 ? max : 20000000;
});

const priceRange = ref([0, 20000000]);

watch(
    maxOrderPrice,
    (newMax) => {
        priceRange.value = [0, newMax];
    },
    { immediate: true }
);

const productPagination = ref({
    page: 1,
    size: 10
});

const availableColors = computed(() => {
    const items = order.value?.listsHoaDonChiTiet || [];
    const colors = items.map((p) => p.mauSac).filter((c) => c && c !== '—');
    return ['Tất cả', ...new Set(colors)];
});

const availableSizes = computed(() => {
    const items = order.value?.listsHoaDonChiTiet || [];
    const sizes = items.map((p) => p.kichThuoc).filter((s) => s && s !== '—');
    return ['Tất cả', ...new Set(sizes)];
});

const filteredProducts = computed(() => {
    let items = order.value.listsHoaDonChiTiet || [];
    if (productSearch.value) {
        const s = productSearch.value.toLowerCase();
        items = items.filter(
            (p) =>
                (p.chiTietSanPham?.sanPham?.ten || '').toLowerCase().includes(s) ||
                (p.chiTietSanPham?.maChiTietSanPham || '').toLowerCase().includes(s) ||
                (p.tenSanPham || '').toLowerCase().includes(s) ||
                (p.maChiTietSanPham || p.maSanPham || '').toLowerCase().includes(s)
        );
    }
    if (priceRange.value) {
        items = items.filter((p) => p.donGia >= priceRange.value[0] && p.donGia <= priceRange.value[1]);
    }
    if (productColorFilter.value && productColorFilter.value !== 'Tất cả') {
        items = items.filter((p) => p.mauSac === productColorFilter.value);
    }
    if (productSizeFilter.value && productSizeFilter.value !== 'Tất cả') {
        items = items.filter((p) => p.kichThuoc === productSizeFilter.value);
    }
    return items;
});

const paginatedProducts = computed(() => {
    const start = (productPagination.value.page - 1) * productPagination.value.size;
    const end = start + productPagination.value.size;
    return filteredProducts.value.slice(start, end);
});

const productTotalPages = computed(() => {
    return Math.ceil(filteredProducts.value.length / productPagination.value.size) || 1;
});

// Confirmation Logic
const confirmDialog = ref({
    show: false,
    title: '',
    message: '',
    color: 'primary',
    showInput: false,
    inputLabel: 'Ghi chú',
    inputRequired: false,
    action: null,
    loading: false
});

// --- Xác nhận hoàn phí (đơn trả trước bị hủy) ---
const confirmHoanPhi = () => {
    confirmDialog.value = {
        show: true,
        title: 'Xác nhận hoàn phí',
        message: `Xác nhận đã hoàn trả tiền cho khách hàng của đơn #${order.value.maHoaDon}?`,
        color: 'primary',
        showInput: false,
        inputLabel: '',
        inputRequired: false,
        action: async () => {
            confirmDialog.value.loading = true;
            try {
                await dichVuHoaDon.xacNhanHoanPhi(order.value.id);
                addNotification({ title: 'Thành công', subtitle: 'Đã xác nhận hoàn phí cho khách hàng', color: 'success' });
                await loadOrderDetail();
                confirmDialog.value.show = false;
            } catch (error) {
                addNotification({ title: 'Lỗi', subtitle: error?.response?.data?.message || 'Xác nhận hoàn phí thất bại', color: 'error' });
            } finally {
                confirmDialog.value.loading = false;
            }
        }
    };
};

// --- Đổi giá sản phẩm: phát hiện & áp giá mới ---
const isPriceChanged = (item) => item.giaHienTai != null && Number(item.giaHienTai) !== Number(item.donGia);

const applyNewPrice = (item) => {
    confirmDialog.value = {
        show: true,
        title: 'Áp dụng giá mới',
        message: `Cập nhật đơn giá "${item.tenSanPham}" từ ${formatCurrency(item.donGia)} thành ${formatCurrency(item.giaHienTai)}?`,
        color: 'warning',
        showInput: false,
        inputLabel: '',
        inputRequired: false,
        action: async () => {
            confirmDialog.value.loading = true;
            try {
                await dichVuHoaDon.capNhatSanPhamHoaDon(order.value.id, {
                    idChiTietSanPham: item.idCtsp,
                    soLuong: item.soLuong
                });
                addNotification({ title: 'Thành công', subtitle: 'Đã áp dụng giá mới cho sản phẩm', color: 'success' });
                await loadOrderDetail();
                confirmDialog.value.show = false;
            } catch (error) {
                addNotification({ title: 'Lỗi', subtitle: error?.response?.data?.message || 'Cập nhật giá thất bại', color: 'error' });
            } finally {
                confirmDialog.value.loading = false;
            }
        }
    };
};

// Configuration logic moved up

const productColumns = [
    { key: 'hinhAnh', text: 'Hình ảnh' },
    { key: 'tenSanPham', text: 'Tên sản phẩm' },
    { key: 'maBienThe', text: 'Mã biến thể' },
    { key: 'mauSac', text: 'Màu sắc' },
    { key: 'kichThuoc', text: 'Kích thước' },
    { key: 'soLuong', text: 'Số lượng' },
    { key: 'donGia', text: 'Đơn giá' },
    { key: 'thanhTien', text: 'Thành tiền' }
];

const getStatusInfo = (s) => {
    const meta = getOrderStatusMeta(s);
    if (meta) return meta;
    return { text: '—', color: 'grey', icon: 'mdi-minus-circle-outline', chipClass: 'status-chip-unknown' };
};

const loadOrderDetail = async () => {
    loading.value = true;
    try {
        const data = await dichVuHoaDon.layChiTietHoaDon(route.params.id);
        order.value = data;
        loaded.value = true;
    } catch (error) {
        addNotification({ title: 'Lỗi', subtitle: 'Không thể tải thông tin hóa đơn', color: 'error' });
    } finally {
        loading.value = false;
    }
};

// --- Tạo link / QR thanh toán lại VNPay (cho đơn online chờ xác nhận chưa thanh toán) ---
const showRepayDialog = ref(false);
const repayUrl = ref('');
const repayQrUrl = ref('');
const repayLoading = ref(false);
const copySuccess = ref(false);

const canTaoLinkThanhToanLai = computed(() => {
    if (!order.value) return false;
    const currentStatus = order.value.trangThai;
    const isChoXacNhan =
        currentStatus === ORDER_STATUS.CHO_XAC_NHAN ||
        currentStatus === ORDER_STATUS_ORDINALS.CHO_XAC_NHAN ||
        String(currentStatus) === '0';
    if (!isChoXacNhan) return false;

    const isPaid = order.value.listsGiaoDichThanhToan?.some(
        (gd) => (gd.trangThai === 1 || gd.trangThai === '1' || gd.trangThai === 'NGUNG_HOAT_DONG') && gd.maGiaoDichNgoai
    );
    return !isPaid;
});

const computedNgayThanhToan = computed(() => {
    if (!order.value) return null;
    if (order.value.ngayThanhToan) return order.value.ngayThanhToan;
    const paidTxn = order.value.listsGiaoDichThanhToan?.find(
        (gd) => (gd.trangThai === 1 || gd.trangThai === '1' || gd.trangThai === 'NGUNG_HOAT_DONG') && gd.maGiaoDichNgoai
    );
    if (paidTxn) {
        return paidTxn.ngayCapNhat || paidTxn.ngayTao || order.value.ngayCapNhat || order.value.ngayTao;
    }
    const currentStatus = order.value.trangThai;
    if (currentStatus === ORDER_STATUS.HOAN_THANH || currentStatus === ORDER_STATUS_ORDINALS.HOAN_THANH || String(currentStatus) === '4') {
        return order.value.ngayCapNhat || order.value.ngayTao;
    }
    return null;
});

const handleTaoLinkThanhToanLai = async () => {
    repayLoading.value = true;
    try {
        const returnUrl = `${window.location.origin}/my-orders/${order.value.id}`;
        const url = await dichVuHoaDon.taoUrlThanhToanLai(order.value.id, returnUrl);
        if (url) {
            repayUrl.value = url;
            repayQrUrl.value = `https://api.qrserver.com/v1/create-qr-code/?size=250x250&data=${encodeURIComponent(url)}`;
            showRepayDialog.value = true;
            addNotification({ title: 'Thành công', subtitle: 'Tạo link thanh toán VNPay thành công', color: 'success' });
        }
    } catch (error) {
        addNotification({
            title: 'Lỗi',
            subtitle: error?.response?.data?.message || 'Không thể tạo link thanh toán VNPay',
            color: 'error'
        });
    } finally {
        repayLoading.value = false;
    }
};

const copyRepayUrl = async () => {
    if (repayUrl.value) {
        try {
            await navigator.clipboard.writeText(repayUrl.value);
            copySuccess.value = true;
            addNotification({ title: 'Đã sao chép', subtitle: 'Đã copy link thanh toán vào bộ nhớ tạm', color: 'success' });
            setTimeout(() => {
                copySuccess.value = false;
            }, 2000);
        } catch (e) {
            console.error(e);
        }
    }
};

const getStatusLabel = (s) => getStatusInfo(s).text;
const getStatusTone = (s) => getStatusInfo(s).color;

const getOrderStatus = () => getOrderStatusOrdinal(order.value?.trangThai);

const customerAvatar = computed(() => (order.value.tenKhachHang || 'K').charAt(0));
const customerAvatarUrl = computed(() => {
    return order.value.khachHang?.anhDaiDien || 'https://upload.wikimedia.org/wikipedia/commons/7/7c/Profile_avatar_placeholder_large.png';
});

const previousStatus = computed(() => {
    const logs = Array.isArray(order.value?.listsLichSuHoaDon) ? order.value.listsLichSuHoaDon : [];
    if (logs.length === 0) return null;

    const latest = logs.reduce((acc, cur) => {
        const a = Number(acc?.ngayTao ?? -Infinity);
        const b = Number(cur?.ngayTao ?? -Infinity);
        return b > a ? cur : acc;
    }, logs[0]);

    const prev = getOrderStatusOrdinal(latest?.trangThaiCu);
    const curr = getOrderStatus();
    if (prev === null || curr === null) return null;
    if (prev === curr) return null;
    return prev;
});

const previousStatusMeta = computed(() => (previousStatus.value === null ? null : getOrderStatusMeta(previousStatus.value)));

const getStatusTimestampMap = computed(() => {
    const map = {};
    const logs = Array.isArray(order.value?.listsLichSuHoaDon) ? order.value.listsLichSuHoaDon : [];
    for (const log of logs) {
        const ord = getOrderStatusOrdinal(log?.trangThaiMoi);
        if (ord === null) continue;
        if (!map[ord]) map[ord] = log?.ngayTao ?? null;
    }
    if (!map[0]) map[0] = order.value?.ngayTao ?? null;
    return map;
});

// --- UI Logic Computed ---
const orderStatusLabel = computed(() => getStatusLabel(order.value.trangThai));
const orderStatusTone = computed(() => getStatusTone(order.value.trangThai));
const canUpdateStatus = computed(() => order.value && getOrderStatus() !== null && getOrderStatus() < ORDER_STATUS_ORDINALS.HOAN_THANH);
const isDelivering = computed(() => getOrderStatus() === ORDER_STATUS_ORDINALS.DANG_GIAO);
const canEditOrder = computed(() => {
    if (!order.value) return false;
    const meta = getOrderStatusMeta(order.value.trangThai);
    const key = meta?.key;
    if (!key) return false;
    return (
        key === ORDER_STATUS.CHO_XAC_NHAN ||
        key === ORDER_STATUS.XAC_NHAN ||
        key === ORDER_STATUS.CHO_GIAO ||
        key === ORDER_STATUS.DANG_GIAO ||
        key === ORDER_STATUS.GIAO_THAT_BAI ||
        key === ORDER_STATUS.KHACH_KHONG_NHAN
    );
});

const canHoanPhi = computed(() => {
    if (order.value.daHoanPhi) return false;
    if (order.value.canHoanPhi != null) return Boolean(order.value.canHoanPhi);
    const isCancelled = order.value.trangThai === ORDER_STATUS.DA_HUY || getOrderStatus() === ORDER_STATUS_ORDINALS.DA_HUY;
    const isOnline = order.value.orderType === 'ONLINE' || String(order.value.loaiDon || '').toUpperCase() === 'ONLINE';
    const hasRefundSurplus = order.value.tienHoanTraTruoc != null && Number(order.value.tienHoanTraTruoc) > 0;
    return (isCancelled && isOnline) || hasRefundSurplus;
});

const customerName = computed(() => order.value.tenKhachHang || order.value.tenNguoiNhan || 'Khách vãng lai');
const orderTypeLabel = computed(() => {
    const isOnline = order.value.orderType === 'ONLINE' || String(order.value.loaiDon || '').toUpperCase() === 'ONLINE';
    if (isOnline) return 'Trực tuyến';
    const isShipping = order.value.deliveryMethod === 'SHIPPING' || String(order.value.loaiDon || '').toUpperCase() === 'GIAO_HANG';
    if (isShipping) return 'Giao hàng';
    return 'Cửa hàng';
});
const deliveryMethodLabel = computed(() => {
    const shipping = order.value.deliveryMethod
        ? order.value.deliveryMethod === 'SHIPPING'
        : ['ONLINE', 'GIAO_HANG'].includes(String(order.value.loaiDon || '').toUpperCase());
    return shipping ? 'Giao hàng tận nơi' : 'Nhận tại quầy';
});

const isCounterOrder = computed(() => {
    const dm = String(order.value.deliveryMethod || '').toUpperCase();
    if (dm) return dm !== 'SHIPPING';
    const loai = String(order.value.loaiDon || '').toUpperCase();
    return !['ONLINE', 'GIAO_HANG'].includes(loai);
});

/**
 * Dịch tên người thực hiện sang tiếng Việt thân thiện:
 * - "GUEST"  → "Khách vãng lai"
 * - "SYSTEM" → "Hệ thống"
 * - "ADMIN"  → "Quản trị viên"
 * - email (chứa @) → lấy phần trước @ để hiển thị gọn hơn
 */
const formatNguoi = (value, isOnline = false) => {
    if (!value || value === 'SYSTEM' || value === 'anonymousUser') {
        return 'Hệ thống';
    }
    const v = value.trim().toUpperCase();
    if (v === 'GUEST') return 'Khách vãng lai';
    if (v === 'ADMIN') return 'Quản trị viên';
    if (value.includes('@')) return value.split('@')[0];
    return value;
};

const formatNguoiXacNhanThanhToan = (pay, ord = {}) => {
    if (!pay) return 'Hệ thống';
    const isOnline = ord.orderType === 'ONLINE' || String(ord.loaiDon || '').toUpperCase() === 'ONLINE';
    const rawPerson = pay.nguoiXacNhan || (!isOnline ? ord.tenNhanVien : '');

    if (rawPerson && rawPerson !== 'SYSTEM' && rawPerson !== 'anonymousUser' && rawPerson !== 'GUEST' && rawPerson !== 'Người hệ thống') {
        if (rawPerson.includes('@')) return rawPerson.split('@')[0];
        return rawPerson;
    }

    const methodUpper = String(pay.tenPhuongThuc || pay.ghiChu || '').toUpperCase();
    if (isOnline) {
        if (methodUpper.includes('VNPAY')) {
            return 'Cổng VNPay (Tự động)';
        }
        if (methodUpper.includes('COD') || methodUpper.includes('TIEN_MAT') || methodUpper.includes('TIỀN MẶT')) {
            return 'Đơn vị vận chuyển (Thu hộ)';
        }
        return 'Hệ thống (Tự động)';
    }

    return ord.tenNhanVien || 'Thu ngân tại quầy';
};

const displayAddress = computed(() => {
    let addr = order.value.diaChiNguoiNhan;
    // Bỏ qua nếu là địa chỉ rác kiểu "Mua tại quầy"
    if (addr && addr !== 'Mua tại quầy' && addr !== 'Khách nhận tại quầy') {
        return addr;
    }
    // Nếu là TAI_QUAY hoặc chưa có địa chỉ, lấy địa chỉ từ customer
    const item = order.value.khachHang;
    if (!item) return '';

    if (typeof item.diaChi === 'string' && item.diaChi) return item.diaChi;
    if (typeof item.diaChiDayDu === 'string' && item.diaChiDayDu) return item.diaChiDayDu;

    const lists = item.listsDiaChi || item.listDiaChi || item.diaChis;
    const defaultAddress = Array.isArray(lists) ? lists.find((d) => d.laMacDinh || d.laDiaChiMacDinh) || lists[0] : null;

    if (defaultAddress && defaultAddress.diaChiChiTiet) {
        const fromDefault = [defaultAddress.diaChiChiTiet, defaultAddress.phuongXa, defaultAddress.thanhPho, defaultAddress.tinh]
            .filter(Boolean)
            .join(', ');
        if (fromDefault) return fromDefault;
    }

    if (item.diaChiChiTiet) {
        const fromRoot = [item.diaChiChiTiet, item.phuongXa, item.thanhPho, item.tinh].filter(Boolean).join(', ');
        if (fromRoot) return fromRoot;
    }

    const composed = [
        defaultAddress?.phuongXa || item.phuongXa,
        defaultAddress?.thanhPho || item.thanhPho,
        defaultAddress?.tinh || item.tinh
    ]
        .filter(Boolean)
        .join(', ');

    return composed || '';
});

const orderDiscountAmount = computed(() => {
    const total = order.value.tongTien || 0;
    const final = order.value.tongTienSauGiam || total;
    const shipping = order.value.phiVanChuyen || 0;
    // tongTienSauGiam đã gồm phí ship, nên dòng giảm giá chỉ so tiền hàng sau giảm với tongTien.
    const productTotalAfterDiscount = Math.max(0, final - shipping);
    return Math.max(0, total - productTotalAfterDiscount);
});

const orderTotalAmount = computed(() => order.value.tongTienSauGiam || order.value.tongTien || 0);

// Tổng tiền theo GIÁ GỐC (trước đợt giảm giá) — giaGoc hoặc giaHienTai đóng vai trò giá gốc
const originalTotalAmount = computed(() => {
    const items = order.value?.listsHoaDonChiTiet || [];
    return items.reduce((sum, it) => sum + Number(it.giaGoc || it.giaHienTai || it.donGia || 0) * Number(it.soLuong || 0), 0);
});

// Số tiền đã giảm từ ĐỢT GIẢM GIÁ = chênh lệch giá gốc và giá đã chốt (donGia đã là giá sau đợt).
const campaignDiscountAmount = computed(() => {
    const items = order.value?.listsHoaDonChiTiet || [];
    const directDiscountSum = items.reduce((sum, it) => {
        const orig = Number(it.giaGoc || it.giaHienTai || 0);
        const actual = Number(it.donGia || 0);
        if (orig > actual) {
            return sum + (orig - actual) * Number(it.soLuong || 0);
        }
        return sum;
    }, 0);
    if (directDiscountSum > 0) return directDiscountSum;
    return Math.max(0, originalTotalAmount.value - Number(order.value?.tongTien || 0));
});

const campaignDiscountPercent = computed(() => {
    if (originalTotalAmount.value === 0) return 0;
    return Math.round((campaignDiscountAmount.value / originalTotalAmount.value) * 100);
});

const initialHistoryLog = computed(() => {
    let performer;
    if (order.value.orderType === 'ONLINE') {
        // Đặt online: người tạo là khách hàng
        performer = order.value.tenKhachHang || 'Khách hàng';
    } else {
        // Tại quầy: người tạo là nhân viên
        performer = order.value.tenNhanVien || order.value.maNhanVien || null;
    }
    return {
        trangThaiMoi: ORDER_STATUS.CHO_XAC_NHAN, // Trạng thái mặc định khi tạo đơn
        ghiChu: order.value.ghiChu || 'Khởi tạo đơn hàng',
        nguoiThucHien: performer || order.value.nguoiTao || 'Hệ thống',
        ngayTao: order.value.ngayTao
    };
});

const sortedHistoryLogs = computed(() => {
    const logs = Array.isArray(order.value?.listsLichSuHoaDon) ? [...order.value.listsLichSuHoaDon] : [];
    logs.sort((a, b) => new Date(b.ngayTao || 0) - new Date(a.ngayTao || 0));
    return logs;
});

const allHistoryLogs = computed(() => {
    const logs = Array.isArray(order.value?.listsLichSuHoaDon) ? [...order.value.listsLichSuHoaDon] : [];
    logs.sort((a, b) => new Date(b.ngayTao || 0) - new Date(a.ngayTao || 0));

    const hasInitial = logs.some(
        (l) =>
            l.trangThaiMoi === ORDER_STATUS.CHO_XAC_NHAN ||
            l.trangThaiMoi === ORDER_STATUS_ORDINALS.CHO_XAC_NHAN ||
            l.trangThaiMoi === String(ORDER_STATUS_ORDINALS.CHO_XAC_NHAN)
    );
    if (!hasInitial && initialHistoryLog.value) {
        logs.push(initialHistoryLog.value);
    }
    return logs;
});

const allowedStatuses = computed(() => {
    const meta = getOrderStatusMeta(order.value?.trangThai);
    const currentKey = meta?.key || null;
    const allItems = [
        { title: 'Chờ xác nhận', value: ORDER_STATUS.CHO_XAC_NHAN },
        { title: 'Đã xác nhận', value: ORDER_STATUS.XAC_NHAN },
        { title: 'Chờ giao hàng', value: ORDER_STATUS.CHO_GIAO },
        { title: 'Đang giao hàng', value: ORDER_STATUS.DANG_GIAO },
        { title: 'Hoàn thành', value: ORDER_STATUS.HOAN_THANH },
        { title: 'Đã hủy', value: ORDER_STATUS.DA_HUY },
        { title: 'Hoàn đơn', value: ORDER_STATUS.HOAN_DON }
    ];

    if (!currentKey) return allItems;

    return allItems.filter((item) => {
        if (item.value === currentKey) return false;

        switch (currentKey) {
            case ORDER_STATUS.CHO_XAC_NHAN:
                return item.value === ORDER_STATUS.XAC_NHAN || item.value === ORDER_STATUS.DA_HUY;
            case ORDER_STATUS.XAC_NHAN:
                return item.value === ORDER_STATUS.CHO_GIAO || item.value === ORDER_STATUS.DA_HUY;
            case ORDER_STATUS.CHO_GIAO:
                return item.value === ORDER_STATUS.DANG_GIAO || item.value === ORDER_STATUS.DA_HUY;
            case ORDER_STATUS.DANG_GIAO:
                return item.value === ORDER_STATUS.HOAN_THANH || item.value === ORDER_STATUS.DA_HUY;
            case ORDER_STATUS.GIAO_THAT_BAI:
            case ORDER_STATUS.KHACH_KHONG_NHAN:
                return (
                    item.value === ORDER_STATUS.DANG_GIAO || item.value === ORDER_STATUS.HOAN_THANH || item.value === ORDER_STATUS.HOAN_DON
                );
            case ORDER_STATUS.DA_HUY:
                return item.value === ORDER_STATUS.CHO_XAC_NHAN;
            case ORDER_STATUS.HOAN_THANH:
                return item.value === ORDER_STATUS.HOAN_DON;
            default:
                return false;
        }
    });
});

// --- Navigation ---
const goBack = () => {
    if (route.query.from === 'khachhang') {
        router.push({ path: PATH.KHACH_HANG, query: { view: 'invoices', khId: route.query.khId } });
    } else {
        router.push(PATH.HOA_DON);
    }
};

const goToList = () => {
    if (route.query.from === 'khachhang') {
        router.push({ path: PATH.KHACH_HANG, query: { view: 'invoices', khId: route.query.khId } });
    } else {
        router.push(PATH.HOA_DON);
    }
};

// --- Payment Helpers ---
const getPaymentItemClass = (tenPhuongThuc) => {
    const name = String(tenPhuongThuc || '').toLowerCase();
    if (name.includes('tiền mặt') || name.includes('tien mat') || name.includes('cash')) {
        return 'bg-success-light';
    }
    if (name.includes('momo') || name.includes('zalopay') || name.includes('vi') || name.includes('ví')) {
        return 'bg-warning-light';
    }
    return 'bg-primary-light';
};

const getPaymentMethodIcon = (tenPhuongThuc) => {
    const name = String(tenPhuongThuc || '').toLowerCase();
    if (name.includes('tiền mặt') || name.includes('tien mat') || name.includes('cash')) {
        return 'mdi-cash-multiple';
    }
    if (name.includes('vnpay') || name.includes('qr')) {
        return 'mdi-qrcode-scan';
    }
    if (name.includes('momo') || name.includes('zalopay') || name.includes('vi') || name.includes('ví')) {
        return 'mdi-wallet-outline';
    }
    return 'mdi-bank-outline';
};

const getPaymentMethodColor = (tenPhuongThuc) => {
    const name = String(tenPhuongThuc || '').toLowerCase();
    if (name.includes('tiền mặt') || name.includes('tien mat') || name.includes('cash')) {
        return 'success';
    }
    if (name.includes('vnpay')) {
        return 'primary';
    }
    if (name.includes('momo') || name.includes('zalopay') || name.includes('vi') || name.includes('ví')) {
        return 'purple';
    }
    return 'info';
};

const formatPaymentMethodName = (pay) => {
    if (!pay) return 'Chưa xác định';
    const name = typeof pay === 'string' ? pay : pay.tenPhuongThuc || '';
    const note = typeof pay === 'object' ? pay.ghiChu || '' : '';
    const upperName = String(name || '')
        .toUpperCase()
        .trim();
    const upperNote = String(note || '')
        .toUpperCase()
        .trim();

    if (upperName === 'TIEN_MAT' || upperName.includes('TIỀN MẶT') || upperName.includes('TIEN MAT') || upperName === 'CASH') {
        return 'Tiền mặt';
    }
    if (upperName === 'COD' || upperName.includes('COD') || upperNote.includes('COD')) {
        return 'Thanh toán khi nhận hàng (COD)';
    }
    if (upperName === 'VNPAY' || upperName.includes('VNPAY') || upperNote.includes('VNPAY')) {
        return 'VNPay';
    }
    if (
        upperName === 'CHUYEN_KHOAN' ||
        upperName.includes('CHUYỂN KHOẢN') ||
        upperName.includes('CHUYEN KHOAN') ||
        upperName === 'ONLINE'
    ) {
        return 'Chuyển khoản';
    }
    if (name && name.trim()) {
        return name.trim();
    }
    if (upperNote.includes('VNPAY')) return 'VNPay';
    if (upperNote.includes('TIỀN MẶT') || upperNote.includes('TIEN MAT')) return 'Tiền mặt';
    return 'Chuyển khoản';
};

const getPaymentStatusColor = (pay) => {
    const status = pay.trangThai;
    if (status === 1 || status === 'NGUNG_HOAT_DONG') {
        return 'success';
    }
    if (status === 0 || status === 'DANG_HOAT_DONG') {
        const note = String(pay.ghiChu || '').toLowerCase();
        if (note.includes('chờ') || note.includes('cho') || note.includes('pending')) {
            return 'warning';
        }
        return 'success';
    }
    return 'success';
};

const getPaymentStatusText = (pay) => {
    const status = pay.trangThai;
    if (status === 1 || status === 'NGUNG_HOAT_DONG') {
        return 'Thành công';
    }
    if (status === 0 || status === 'DANG_HOAT_DONG') {
        const note = String(pay.ghiChu || '').toLowerCase();
        if (note.includes('chờ') || note.includes('cho') || note.includes('pending')) {
            return 'Chờ thanh toán';
        }
        return 'Thành công';
    }
    return 'Thành công';
};

const STEP_CONFIG = {
    [ORDER_STATUS_ORDINALS.CHO_XAC_NHAN]: {
        key: ORDER_STATUS_ORDINALS.CHO_XAC_NHAN,
        label: 'Chờ xác nhận',
        icon: CalendarIcon,
        note: 'Đơn hàng mới tạo'
    },
    [ORDER_STATUS_ORDINALS.XAC_NHAN]: {
        key: ORDER_STATUS_ORDINALS.XAC_NHAN,
        label: 'Đã xác nhận',
        icon: CircleCheckIcon,
        note: 'Đơn hàng đã được xác nhận'
    },
    [ORDER_STATUS_ORDINALS.CHO_GIAO]: {
        key: ORDER_STATUS_ORDINALS.CHO_GIAO,
        label: 'Chờ giao',
        icon: PackageIcon,
        note: 'Đơn hàng chờ giao'
    },
    [ORDER_STATUS_ORDINALS.DANG_GIAO]: {
        key: ORDER_STATUS_ORDINALS.DANG_GIAO,
        label: 'Đang giao',
        icon: TruckIcon,
        note: 'Đơn hàng đang được giao'
    },
    [ORDER_STATUS_ORDINALS.HOAN_THANH]: {
        key: ORDER_STATUS_ORDINALS.HOAN_THANH,
        label: 'Hoàn thành',
        icon: CheckIcon,
        note: 'Đơn hàng đã hoàn thành'
    },
    [ORDER_STATUS_ORDINALS.DA_HUY]: {
        key: ORDER_STATUS_ORDINALS.DA_HUY,
        label: 'Đã hủy',
        icon: CircleXIcon,
        note: 'Đơn hàng bị hủy',
        isException: true
    },
    [ORDER_STATUS_ORDINALS.GIAO_THAT_BAI]: {
        key: ORDER_STATUS_ORDINALS.GIAO_THAT_BAI,
        label: 'Giao thất bại',
        icon: AlertCircleIcon,
        note: 'Giao hàng không thành công',
        isException: true
    },
    [ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN]: {
        key: ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN,
        label: 'Khách không nhận',
        icon: CircleXIcon,
        note: 'Khách từ chối nhận hàng',
        isException: true
    },
    [ORDER_STATUS_ORDINALS.HOAN_DON]: {
        key: ORDER_STATUS_ORDINALS.HOAN_DON,
        label: 'Hoàn đơn',
        icon: CircleXIcon,
        note: 'Đơn hàng hoàn về kho',
        isException: true
    }
};

const timelineSteps = computed(() => {
    const currentStatus = getOrderStatus();
    if (currentStatus === null) return [];

    // Đơn mua tại quầy: chỉ hiện Chờ xác nhận -> Hoàn thành (hoặc Đã hủy)
    if (isCounterOrder.value) {
        if (currentStatus === ORDER_STATUS_ORDINALS.DA_HUY) {
            return [
                {
                    key: ORDER_STATUS_ORDINALS.CHO_XAC_NHAN,
                    label: 'Chờ xác nhận',
                    icon: CalendarIcon,
                    state: 'done',
                    tone: getStatusTone(ORDER_STATUS_ORDINALS.CHO_XAC_NHAN),
                    uniqueKey: '0-0',
                    isException: false
                },
                {
                    key: ORDER_STATUS_ORDINALS.DA_HUY,
                    label: 'Đã hủy',
                    icon: CircleXIcon,
                    state: 'active',
                    tone: getStatusTone(ORDER_STATUS_ORDINALS.DA_HUY),
                    uniqueKey: '5-1',
                    isException: true
                }
            ];
        }
        return [
            {
                key: ORDER_STATUS_ORDINALS.CHO_XAC_NHAN,
                label: 'Chờ xác nhận',
                icon: CalendarIcon,
                state: currentStatus === ORDER_STATUS_ORDINALS.CHO_XAC_NHAN ? 'active' : 'done',
                tone: getStatusTone(ORDER_STATUS_ORDINALS.CHO_XAC_NHAN),
                uniqueKey: '0-0',
                isException: false
            },
            {
                key: ORDER_STATUS_ORDINALS.HOAN_THANH,
                label: 'Hoàn thành',
                icon: CheckIcon,
                state: currentStatus === ORDER_STATUS_ORDINALS.HOAN_THANH ? 'active' : 'pending',
                tone: getStatusTone(ORDER_STATUS_ORDINALS.HOAN_THANH),
                uniqueKey: '4-1',
                isException: false
            }
        ];
    }

    // Luồng giao hàng chuẩn
    const standardOrder = [
        ORDER_STATUS_ORDINALS.CHO_XAC_NHAN,
        ORDER_STATUS_ORDINALS.XAC_NHAN,
        ORDER_STATUS_ORDINALS.CHO_GIAO,
        ORDER_STATUS_ORDINALS.DANG_GIAO,
        ORDER_STATUS_ORDINALS.HOAN_THANH
    ];

    // Lấy danh sách lịch sử sắp xếp từ cũ đến mới
    const rawLogs = Array.isArray(order.value?.listsLichSuHoaDon)
        ? [...order.value.listsLichSuHoaDon].sort((a, b) => new Date(a.ngayTao || 0) - new Date(b.ngayTao || 0))
        : [];

    // Xây dựng danh sách các mốc trạng thái (milestones)
    const milestones = [{ key: ORDER_STATUS_ORDINALS.CHO_XAC_NHAN, timestamp: order.value?.ngayTao }];

    for (const log of rawLogs) {
        const ord = getOrderStatusOrdinal(log?.trangThaiMoi);
        if (ord === null) continue;

        const lastKey = milestones[milestones.length - 1].key;
        if (ord === lastKey) continue;

        // Nếu chuyển tiếp trong luồng chuẩn và có bước bị nhảy qua -> bổ sung bước chuẩn trung gian
        if (standardOrder.includes(lastKey) && standardOrder.includes(ord) && ord > lastKey) {
            const startIdx = standardOrder.indexOf(lastKey);
            const endIdx = standardOrder.indexOf(ord);
            for (let i = startIdx + 1; i < endIdx; i++) {
                const intermediateKey = standardOrder[i];
                if (!milestones.some((m) => m.key === intermediateKey)) {
                    milestones.push({ key: intermediateKey, timestamp: log.ngayTao });
                }
            }
        }

        milestones.push({
            key: ord,
            timestamp: log?.ngayTao ?? Date.now(),
            isException: ord >= ORDER_STATUS_ORDINALS.DA_HUY
        });
    }

    // Đảm bảo trạng thái hiện tại nằm ở cuối chuỗi mốc nếu chưa có
    const lastMilestoneKey = milestones[milestones.length - 1]?.key;
    if (currentStatus !== lastMilestoneKey) {
        if (standardOrder.includes(lastMilestoneKey) && standardOrder.includes(currentStatus) && currentStatus > lastMilestoneKey) {
            const startIdx = standardOrder.indexOf(lastMilestoneKey);
            const endIdx = standardOrder.indexOf(currentStatus);
            for (let i = startIdx + 1; i < endIdx; i++) {
                const intermediateKey = standardOrder[i];
                if (!milestones.some((m) => m.key === intermediateKey)) {
                    milestones.push({ key: intermediateKey, timestamp: Date.now() });
                }
            }
        }
        milestones.push({
            key: currentStatus,
            timestamp: Date.now(),
            isException: currentStatus >= ORDER_STATUS_ORDINALS.DA_HUY
        });
    }

    // Map các milestones thành steps hoàn chỉnh
    let hadDeliveryException = false;

    return milestones.map((m, index) => {
        const isLast = index === milestones.length - 1;
        const config = STEP_CONFIG[m.key] || {
            key: m.key,
            label: getStatusLabel(m.key),
            icon: CircleCheckIcon,
            note: ''
        };

        let label = config.label;

        // Nếu trước đó đã từng có Giao thất bại hoặc Khách không nhận và hiện tại lại là Đang giao
        if (m.key === ORDER_STATUS_ORDINALS.DANG_GIAO && hadDeliveryException) {
            label = 'Giao lại';
        }

        if (m.key === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI || m.key === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN) {
            hadDeliveryException = true;
        }

        const isException = m.isException || (m.key >= ORDER_STATUS_ORDINALS.DA_HUY && m.key <= ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN);

        return {
            key: m.key,
            uniqueKey: `${m.key}-${index}`,
            label,
            icon: config.icon,
            note: config.note,
            timestamp: m.timestamp || null,
            state: isLast ? 'active' : 'done',
            tone: getStatusTone(m.key),
            isException
        };
    });
});

const openStatusDialog = () => {
    selectedStatus.value = order.value.trangThai;
    statusDialogOpen.value = true;
};

const requestStatusUpdate = (status) => {
    let targetStatus = status;
    if (!targetStatus) {
        if (selectedStatus.value === order.value.trangThai) return;
        targetStatus = selectedStatus.value;
    }

    let suggestions = [];
    if (targetOrdinal === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI) {
        suggestions = [
            'Ship làm mất hàng (Bên vận chuyển làm mất)',
            'Nhân viên cửa hàng đi ship làm mất (Xử lý nội bộ)',
            'Không liên lạc được với khách hàng',
            'Khách hẹn giao lại sau'
        ];
    } else if (targetOrdinal === ORDER_STATUS_ORDINALS.DANG_GIAO) {
        suggestions = ['Lấy hàng thay thế giao lại cho khách', 'Giao lại lần 2 theo lịch hẹn khách', 'Điều phối đơn vị vận chuyển mới'];
    } else if (targetOrdinal === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN) {
        suggestions = ['Khách đổi ý không muốn mua nữa', 'Khách không đủ tiền nhận hàng', 'Hàng không đúng mẫu yêu cầu'];
    }

    confirmDialog.value = {
        show: true,
        title:
            targetOrdinal === ORDER_STATUS_ORDINALS.DANG_GIAO &&
            (getOrderStatusOrdinal(order.value.trangThai) === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI ||
                getOrderStatusOrdinal(order.value.trangThai) === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN)
                ? 'Giao lại đơn hàng'
                : 'Cập nhật trạng thái',
        message:
            targetOrdinal === ORDER_STATUS_ORDINALS.DANG_GIAO &&
            (getOrderStatusOrdinal(order.value.trangThai) === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI ||
                getOrderStatusOrdinal(order.value.trangThai) === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN)
                ? `Xác nhận lấy hàng thay thế để giao lại đơn hàng #${order.value.maHoaDon || ''}? Hệ thống sẽ kiểm tra và trừ tồn kho hàng thay thế.`
                : `Xác nhận chuyển đơn hàng sang trạng thái [${getStatusLabel(targetStatus)}]?`,
        color: 'primary',
        showInput: true,
        inputLabel: 'Ghi chú cập nhật',
        suggestions,
        inputRequired:
            targetOrdinal === ORDER_STATUS_ORDINALS.DA_HUY ||
            targetOrdinal === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI ||
            targetOrdinal === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN, // Yêu cầu ghi chú khi hủy đơn hoặc giao không thành công
        action: async (note) => {
            confirmDialog.value.loading = true;
            try {
                const updated = await dichVuHoaDon.capNhatTrangThaiHoaDon(order.value.id, targetOrdinal, note);
                if (updated) {
                    order.value = updated;
                } else {
                    await loadOrderDetail();
                }
                confirmDialog.value.show = false;
                statusDialogOpen.value = false;
                addNotification({ title: 'Thành công', subtitle: 'Đã cập nhật trạng thái đơn hàng', color: 'success' });
            } catch (error) {
                addNotification({ title: 'Lỗi', subtitle: error.response?.data?.message || 'Cập nhật thất bại', color: 'error' });
            } finally {
                confirmDialog.value.loading = false;
            }
        }
    };
};

const handleReorder = () => {
    confirmDialog.value = {
        show: true,
        title: 'Đặt lại đơn hàng',
        message: `Bạn có chắc chắn muốn đặt lại đơn hàng #${order.value.ma || ''}? Đơn hàng sẽ được chuyển về trạng thái [Chờ xác nhận].`,
        color: 'success',
        showInput: true,
        inputLabel: 'Ghi chú đặt lại',
        inputRequired: false,
        action: async (note) => {
            confirmDialog.value.loading = true;
            try {
                const updated = await dichVuHoaDon.capNhatTrangThaiHoaDon(
                    order.value.id,
                    ORDER_STATUS_ORDINALS.CHO_XAC_NHAN,
                    note || 'Đặt lại đơn hàng đã hủy'
                );
                if (updated) {
                    order.value = updated;
                } else {
                    await loadOrderDetail();
                }
                confirmDialog.value.show = false;
                addNotification({ title: 'Thành công', subtitle: 'Đã đặt lại đơn hàng về Chờ xác nhận', color: 'success' });
            } catch (error) {
                addNotification({ title: 'Lỗi', subtitle: error.response?.data?.message || 'Đặt lại đơn hàng thất bại', color: 'error' });
            } finally {
                confirmDialog.value.loading = false;
            }
        }
    };
};

const openEditModal = () => {
    if (!canEditOrder.value) {
        return;
    }
    activeTab.value = 0;
    editForm.value = {
        trangThai: allowedStatuses.value.length > 0 ? allowedStatuses.value[0].value : null,
        tenNguoiNhan: order.value.tenNguoiNhan || '',
        soDienThoaiNguoiNhan: order.value.soDienThoaiNguoiNhan || '',
        diaChiNguoiNhan: order.value.diaChiNguoiNhan || '',
        ghiChu: order.value.ghiChu || '',
        ghiChuTrangThai: ''
    };
    editOrderDialogOpen.value = true;
};

const submitEditOrder = async () => {
    loading.value = true;
    try {
        let hasUpdated = false;

        // 1. Update Info (Recipient details, note) only if in CHO_XAC_NHAN, not yet edited, and actually changed
        const currentMeta = getOrderStatusMeta(order.value.trangThai);
        const currentKey = currentMeta?.key;
        const canEditInfo = currentKey === ORDER_STATUS.CHO_XAC_NHAN && !order.value.daSuaThongTin;
        const infoChanged =
            (editForm.value.tenNguoiNhan || '') !== (order.value.tenNguoiNhan || '') ||
            (editForm.value.soDienThoaiNguoiNhan || '') !== (order.value.soDienThoaiNguoiNhan || '') ||
            (editForm.value.diaChiNguoiNhan || '') !== (order.value.diaChiNguoiNhan || '') ||
            (editForm.value.ghiChu || '') !== (order.value.ghiChu || '');

        if (canEditInfo && infoChanged) {
            const updatedInfo = await dichVuHoaDon.capNhatThongTinHoaDon(order.value.id, {
                tenNguoiNhan: editForm.value.tenNguoiNhan,
                soDienThoaiNguoiNhan: editForm.value.soDienThoaiNguoiNhan,
                diaChiNguoiNhan: editForm.value.diaChiNguoiNhan,
                ghiChu: editForm.value.ghiChu
            });
            if (updatedInfo) {
                order.value = updatedInfo;
            }
            hasUpdated = true;
        }

        // 2. Update Status if changed
        const currentOrdinal = getOrderStatusOrdinal(editForm.value.trangThai);
        const targetOrdinal = getOrderStatusOrdinal(editForm.value.trangThai);
        const currentOrderOrdinal = getOrderStatusOrdinal(order.value.trangThai);
        if (targetOrdinal !== null && targetOrdinal !== currentOrderOrdinal) {
            const updatedStatus = await dichVuHoaDon.capNhatTrangThaiHoaDon(
                order.value.id,
                targetOrdinal,
                editForm.value.ghiChuTrangThai || 'Cập nhật trạng thái từ modal chỉnh sửa'
            );
            if (updatedStatus) {
                order.value = updatedStatus;
            }
            hasUpdated = true;
        }

        if (hasUpdated) {
            editOrderDialogOpen.value = false;
            addNotification({ title: 'Thành công', subtitle: 'Đã cập nhật đơn hàng thành công', color: 'success' });
        } else {
            editOrderDialogOpen.value = false;
        }
    } catch (error) {
        console.error(error);
        addNotification({ title: 'Lỗi', subtitle: error.response?.data?.message || 'Cập nhật đơn hàng thất bại', color: 'error' });
    } finally {
        loading.value = false;
    }
};

// --- Timeline Helpers ---
const getStepIcon = (step) => step.icon;

const printInvoice = async () => {
    // Dung helper chung de mau in o Quan ly hoa don va Ban hang luon di cung mot API/HTML.
    await printHoaDonById(order.value.id);
};

onMounted(() => {
    void loadOrderDetail();
});
</script>

<template>
    <v-container fluid class="pa-6 animate-fade-in screen-scroll bg-slate-50">
        <!-- Breadcrumbs -->
        <AdminBreadcrumbs
            :items="[
                { title: 'Quản lý bán hàng', disabled: false, href: '#' },
                { title: 'Hóa đơn', disabled: false, to: PATH.HOA_DON },
                { title: `Chi tiết #${order?.maHoaDon || '...'}`, disabled: true }
            ]"
        />

        <!-- Header -->
        <v-card elevation="0" class="premium-card-detail mb-6 pa-6 bg-white">
            <div class="header-section">
                <div class="header-left d-flex align-center">
                    <v-btn
                        icon
                        variant="flat"
                        color="white"
                        class="mr-3 border elevation-1 rounded-lg"
                        size="36"
                        style="height: 36px !important; width: 36px !important; min-height: 36px !important"
                        @click="goBack"
                    >
                        <v-icon size="18" color="slate-700">mdi-arrow-left</v-icon>
                    </v-btn>
                    <div class="d-flex align-center flex-wrap ga-3">
                        <div v-if="loaded" class="text-body-2 text-slate-800 d-flex align-center">
                            Mã hóa đơn: <span class="ml-1">#{{ order.maHoaDon }}</span>
                        </div>
                        |
                        <v-chip
                            v-if="showStatusChip"
                            variant="flat"
                            :class="['px-4 status-chip', getOrderStatusMeta(order.trangThai)?.chipClass]"
                        >
                            {{ orderStatusLabel }}
                        </v-chip>
                    </div>
                </div>
                <div class="header-right d-flex align-center">
                    <div v-if="loaded" class="text-body-2 text-slate-700 d-flex align-center">
                        <v-icon color="primary" class="mr-2" size="20">mdi-account-tie-outline</v-icon>
                        <span>Nhân viên hỗ trợ:</span>
                        <span class="font-weight-bold ml-1 text-slate-900">
                            {{
                                order.maNhanVien || order.tenNhanVien
                                    ? `${order.tenNhanVien || ''} (${order.maNhanVien || ''})`.trim()
                                    : order.orderType === 'ONLINE' && order.trangThai === 0
                                      ? 'Chưa tiếp nhận'
                                      : 'Chưa gán'
                            }}
                        </span>
                    </div>
                </div>
            </div>
        </v-card>

        <v-card elevation="0" class="premium-card-detail mb-6 overflow-hidden premium-timeline bg-white">
            <div class="card-title pa-4 border-b d-flex align-center justify-space-between bg-slate-50">
                <div class="d-flex align-center">
                    <CalendarIcon size="20" class="mr-3 text-primary" />
                    <span class="text-slate-800 font-weight-bold">Trạng thái hóa đơn</span>
                </div>
                <v-btn variant="outlined" color="primary" class="rounded-lg px-4" height="36" @click="showHistoryModal = true">
                    <v-icon size="18" class="mr-1">mdi-history</v-icon>
                    Lịch sử thao tác
                </v-btn>
            </div>
            <div class="timeline-wrap pa-6">
                <transition-group name="timeline-anim">
                    <div
                        v-for="(step, index) in timelineSteps"
                        :key="step.uniqueKey || step.key + '-' + index"
                        class="timeline-step"
                        :class="[
                            step.state,
                            step.isException ? 'step-exception step-exception-' + step.key : '',
                            step.state === 'active' ? 'text-' + step.tone : 'text-slate-400'
                        ]"
                    >
                        <div class="node-section">
                            <div class="node" :class="[step.state, step.isException ? 'node-exception node-exception-' + step.key : '']">
                                <component :is="getStepIcon(step)" size="22" />
                            </div>
                        </div>
                        <div class="timeline-info text-center">
                            <div class="text-body-2 mb-1 font-weight-medium">{{ step.label }}</div>
                        </div>
                    </div>
                </transition-group>
            </div>
        </v-card>

        <!-- Main Layout: 2 Columns (6-6) -->
        <v-row v-if="loaded" class="gx-4 mb-4" style="align-items: stretch">
            <!-- LEFT COLUMN (6/12): Tổng thanh toán, Lịch sử thanh toán, Thao tác đơn hàng -->
            <v-col cols="12" lg="6" class="d-flex flex-column ga-4">
                <!-- 0. Invoice Info -->
                <v-card elevation="0" class="premium-card mb-0 bg-white flex-grow-0">
                    <div class="card-title pa-4 border-b d-flex align-center justify-space-between bg-slate-50">
                        <div class="d-flex align-center">
                            <v-icon size="20" class="mr-3 text-primary">mdi-information-outline</v-icon>
                            <span class="text-slate-800">Thông tin hóa đơn</span>
                        </div>
                        <v-chip size="small" variant="tonal" color="primary" class="font-weight-bold">
                            #{{ order.maHoaDon || order.ma || 'HĐ' }}
                        </v-chip>
                    </div>
                    <v-card-text class="pa-4">
                        <v-row align="center" class="mb-2">
                            <v-col cols="12" sm="4" class="text-body-2 text-slate-500 font-weight-medium">
                                <v-icon size="16" class="mr-1 text-slate-400">mdi-calendar-clock</v-icon> Thời gian tạo
                            </v-col>
                            <v-col cols="12" sm="8">
                                <div
                                    class="text-body-2 text-slate-700 pa-2 bg-slate-50 rounded-lg d-flex justify-space-between align-center border font-weight-medium"
                                    style="border-color: #f1f5f9 !important"
                                >
                                    <span>{{ order.ngayTao ? formatDateTime(order.ngayTao) : 'Chưa có thông tin' }}</span>
                                    <v-icon size="16" class="text-primary">mdi-clock-outline</v-icon>
                                </div>
                            </v-col>
                        </v-row>

                        <v-row align="center" class="mb-2">
                            <v-col cols="12" sm="4" class="text-body-2 text-slate-500 font-weight-medium">
                                <v-icon size="16" class="mr-1 text-slate-400">mdi-cash-check</v-icon> Thời gian thanh toán
                            </v-col>
                            <v-col cols="12" sm="8">
                                <div
                                    class="text-body-2 pa-2 rounded-lg d-flex justify-space-between align-center border font-weight-medium"
                                    :class="
                                        computedNgayThanhToan
                                            ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                            : 'bg-slate-50 text-slate-500 border-slate-200'
                                    "
                                >
                                    <span>{{ computedNgayThanhToan ? formatDateTime(computedNgayThanhToan) : 'Chưa thanh toán' }}</span>
                                    <v-icon size="16" :class="computedNgayThanhToan ? 'text-emerald-600' : 'text-slate-400'">
                                        {{ computedNgayThanhToan ? 'mdi-check-circle-outline' : 'mdi-clock-alert-outline' }}
                                    </v-icon>
                                </div>
                            </v-col>
                        </v-row>

                        <v-row v-if="order.ngayCapNhat || order.ngaySua" align="center">
                            <v-col cols="12" sm="4" class="text-body-2 text-slate-500 font-weight-medium">
                                <v-icon size="16" class="mr-1 text-slate-400">mdi-update</v-icon> Cập nhật lần cuối
                            </v-col>
                            <v-col cols="12" sm="8">
                                <div
                                    class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg d-flex justify-space-between align-center border"
                                    style="border-color: #f1f5f9 !important"
                                >
                                    <span>{{ formatDateTime(order.ngayCapNhat || order.ngaySua) }}</span>
                                    <v-icon size="16" class="text-slate-400">mdi-history</v-icon>
                                </div>
                            </v-col>
                        </v-row>
                    </v-card-text>
                </v-card>

                <!-- 1. Customer Info -->
                <v-card elevation="0" class="premium-card mb-0 bg-white flex-grow-0">
                    <div class="card-title pa-4 border-b d-flex align-center justify-space-between bg-slate-50">
                        <div class="d-flex align-center">
                            <UserIcon size="20" class="mr-3 text-primary" />
                            <span class="text-slate-800">Thông tin khách hàng</span>
                        </div>
                    </div>
                    <v-card-text class="pa-4">
                        <v-row align="start" class="ga-1 customer-info-row">
                            <!-- Image Column -->
                            <v-col cols="auto">
                                <v-avatar size="150" class="rounded-xl elevation-4 border-md border-primary-subtle bg-white">
                                    <v-img :src="customerAvatarUrl" cover></v-img>
                                </v-avatar>
                            </v-col>

                            <!-- Unified Grid Info Column -->
                            <v-col cols="12" sm="" class="flex-grow-1 ps-sm-6 py-0 d-flex align-center">
                                <v-row class="w-100 h-100 py-1" dense>
                                    <!-- Left Info: Profile & Notes -->
                                    <v-col cols="12" md="6" class="py-0">
                                        <div class="d-flex flex-column h-100 justify-center ga-3">
                                            <div class="info-item mb-3">
                                                <div class="text-body-2 text-slate-500 mb-1">Họ và tên</div>
                                                <div class="text-body-2 text-slate-900 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-account-outline</v-icon>
                                                    <span>{{ customerName }}</span>
                                                </div>
                                            </div>
                                            <div class="info-item mb-3">
                                                <div class="text-body-2 text-slate-500 mb-1">Mã khách hàng</div>
                                                <div class="text-body-2 text-slate-800 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-card-account-details-outline</v-icon>
                                                    <span>{{ order.maKhachHang || 'Khách vãng lai' }}</span>
                                                </div>
                                            </div>
                                            <div class="info-item">
                                                <div class="text-body-2 text-slate-500 mb-1">Ghi chú khách hàng</div>
                                                <div class="text-body-2 text-slate-600 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-note-text-outline</v-icon>
                                                    <span>{{ order.khachHang?.ghiChu || 'Không có ghi chú đặc biệt' }}</span>
                                                </div>
                                            </div>
                                        </div>
                                    </v-col>
                                    <v-col cols="12" md="6" class="py-0 ps-md-4">
                                        <div class="d-flex flex-column h-100 justify-center ga-3">
                                            <div class="info-item mb-3">
                                                <div class="text-body-2 text-slate-500 mb-1">Số điện thoại</div>
                                                <div class="text-body-2 text-slate-800 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-phone-check</v-icon>
                                                    <span>{{ order.soDienThoaiKhachHang || order.soDienThoaiNguoiNhan || 'Chưa có' }}</span>
                                                </div>
                                            </div>
                                            <div class="info-item mb-3">
                                                <div class="text-body-2 text-slate-500 mb-1">Email</div>
                                                <div class="text-body-2 text-slate-800 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-email-check</v-icon>
                                                    <span>{{
                                                        order.emailKhachHang ||
                                                        order.emailNguoiNhan ||
                                                        order.khachHang?.email ||
                                                        'Không có email'
                                                    }}</span>
                                                </div>
                                            </div>
                                            <div class="info-item">
                                                <div class="text-body-2 text-slate-500 mb-1">Ngày đăng ký</div>
                                                <div class="text-body-2 text-slate-600 d-flex align-center">
                                                    <v-icon color="primary" class="mr-2" size="18">mdi-calendar-range</v-icon>
                                                    <span>{{ formatDate(order.ngayTaoKhachHang) }}</span>
                                                </div>
                                            </div>
                                        </div>
                                    </v-col>
                                </v-row>
                            </v-col>
                        </v-row>
                    </v-card-text>
                </v-card>

                <!-- 2. Shipping Info -->
                <v-card elevation="0" class="premium-card mb-0 bg-white flex-grow-1">
                    <div class="card-title pa-3 border-b d-flex align-center justify-space-between bg-slate-50">
                        <div class="d-flex align-center">
                            <TruckIcon size="20" class="mr-3 text-primary" />
                            <span class="text-slate-800">Thông tin nhận hàng</span>
                        </div>
                    </div>
                    <v-card-text class="pa-3">
                        <div class="info-group mb-4">
                            <v-row dense align="center" class="mb-2">
                                <v-col cols="4" class="text-body-2 text-slate-500 font-weight-medium"> Tên người nhận </v-col>
                                <v-col cols="8">
                                    <div
                                        class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg border"
                                        style="border-color: #f1f5f9 !important"
                                    >
                                        {{ order.tenNguoiNhan || customerName || 'Khách vãng lai' }}
                                    </div>
                                </v-col>
                            </v-row>
                            <v-row dense align="center" class="mb-2">
                                <v-col cols="4" class="text-body-2 text-slate-500 font-weight-medium d-flex align-center">
                                    Số điện thoại
                                </v-col>
                                <v-col cols="8">
                                    <div
                                        class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg border"
                                        style="border-color: #f1f5f9 !important"
                                    >
                                        {{ order.soDienThoaiNguoiNhan || order.soDienThoaiKhachHang || 'Chưa có SĐT' }}
                                    </div>
                                </v-col>
                            </v-row>
                            <v-row dense align="center">
                                <v-col cols="4" class="text-body-2 text-slate-500 font-weight-medium d-flex align-center">
                                    Địa chỉ nhận hàng
                                </v-col>
                                <v-col cols="8">
                                    <div
                                        class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg border"
                                        style="border-color: #f1f5f9 !important"
                                    >
                                        <template v-if="displayAddress">{{ displayAddress }}</template>
                                        <template v-else><em class="text-slate-400">Chưa có địa chỉ</em></template>
                                    </div>
                                </v-col>
                            </v-row>
                        </div>

                        <v-divider class="mb-3 border-opacity-10"></v-divider>

                        <!-- Order Type -->
                        <div class="info-group mb-3">
                            <v-row dense align="center">
                                <v-col cols="4" class="text-body-2 text-slate-500 font-weight-medium"> Kênh bán </v-col>
                                <v-col cols="8">
                                    <v-chip
                                        variant="flat"
                                        class="px-3"
                                        style="background-color: #eff6ff !important; color: #1e40af !important; font-weight: 500"
                                    >
                                        {{ orderTypeLabel }}
                                    </v-chip>
                                </v-col>
                            </v-row>
                            <v-row dense align="center" class="mt-2">
                                <v-col cols="4" class="text-body-2 text-slate-500 font-weight-medium"> Phương thức nhận </v-col>
                                <v-col cols="8">
                                    {{ deliveryMethodLabel }}
                                </v-col>
                            </v-row>
                        </div>

                        <v-divider class="mb-3 border-opacity-10"></v-divider>

                        <!-- Ghi chú -->
                        <div class="info-group">
                            <div class="text-body-2 text-slate-500 mb-2 font-weight-medium">Ghi chú vận chuyển</div>
                            <div
                                class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg border"
                                style="border-color: #f1f5f9 !important; min-height: 44px"
                            >
                                {{ order.ghiChu || 'Không có ghi chú' }}
                            </div>
                        </div>
                    </v-card-text>
                </v-card>
            </v-col>

            <!-- RIGHT COLUMN (6/12): Thông tin khách hàng, Thông tin vận chuyển -->

            <v-col cols="12" lg="6" class="d-flex flex-column ga-4">
                <!-- 1. Order Summary -->
                <v-card elevation="0" class="premium-card mb-0 bg-white flex-grow-0">
                    <div class="card-title pa-3 border-b d-flex align-center bg-slate-50">
                        <CreditCardIcon size="20" class="mr-3 text-primary" />
                        <span class="text-slate-800">Tổng thanh toán</span>
                    </div>
                    <div class="summary-section pa-3 pt-6 d-flex align-center">
                        <div class="summary-grid w-100">
                            <div class="summary-row mb-5">
                                <span class="text-slate-500">Tổng tiền hàng:</span>
                                <span class="text-body-2 text-primary" style="font-weight: 700 !important">{{
                                    formatCurrency(order.tongTien)
                                }}</span>
                            </div>
                            <div v-if="campaignDiscountAmount > 0" class="summary-row mb-3">
                                <span class="text-slate-500">Đợt giảm giá:</span>
                                <div class="text-right d-flex align-center justify-end ga-1.5">
                                    <v-chip size="x-small" color="error" variant="flat" class="font-weight-bold"
                                        >-{{ campaignDiscountPercent }}%</v-chip
                                    >
                                    <span class="text-body-2 font-weight-bold text-error"
                                        >-{{ formatCurrency(campaignDiscountAmount) }}</span
                                    >
                                </div>
                            </div>
                            <div class="summary-row mb-3">
                                <span class="text-slate-500">Phiếu giảm giá:</span>
                                <div class="text-right d-flex align-center justify-end">
                                    <template
                                        v-if="order.maPhieuGiamGia || order.phieuGiamGia?.ma || order.phieuGiamGiaCaNhan?.phieuGiamGia?.ma"
                                    >
                                        <span class="text-body-2 font-weight-bold text-slate-800">{{
                                            order.maPhieuGiamGia || order.phieuGiamGia?.ma || order.phieuGiamGiaCaNhan?.phieuGiamGia?.ma
                                        }}</span>
                                        <span
                                            v-if="
                                                order.tenPhieuGiamGia ||
                                                order.phieuGiamGia?.ten ||
                                                order.phieuGiamGiaCaNhan?.phieuGiamGia?.ten
                                            "
                                            class="text-caption text-slate-500 ms-1 font-weight-normal"
                                        >
                                            ({{
                                                order.tenPhieuGiamGia ||
                                                order.phieuGiamGia?.ten ||
                                                order.phieuGiamGiaCaNhan?.phieuGiamGia?.ten
                                            }})
                                        </span>
                                    </template>
                                    <template v-else-if="orderDiscountAmount > 0">
                                        <v-chip size="x-small" color="error" variant="flat">Đợt giảm giá</v-chip>
                                    </template>
                                    <template v-else>
                                        <span class="text-body-2 text-slate-500 d-flex align-center">
                                            <v-icon size="14" class="mr-1">mdi-minus-circle-outline</v-icon>
                                            Chưa áp dụng
                                        </span>
                                    </template>
                                </div>
                            </div>
                            <div v-if="orderDiscountAmount > 0" class="summary-row mb-5 discount-amount-row">
                                <span class="font-weight-medium">Giảm giá:</span>
                                <span class="text-body-2 font-weight-bold discount-amount-value"
                                    >- {{ formatCurrency(Math.abs(orderDiscountAmount)) }}</span
                                >
                            </div>
                            <div class="summary-row mb-4">
                                <span class="text-slate-500 d-flex align-center">
                                    <span>Phí vận chuyển:</span>
                                    <svg
                                        width="45"
                                        height="15"
                                        viewBox="0 0 45 15"
                                        fill="none"
                                        xmlns="http://www.w3.org/2000/svg"
                                        style="display: inline-block; vertical-align: middle; margin-left: 6px"
                                    >
                                        <!-- Left Chevron (Deep Blue/Teal) -->
                                        <path d="M1 2.5 L7 2.5 L4.5 6.5 L7 6.5 L3.5 10.5 L1 10.5 L3.5 6.5 L1 6.5 Z" fill="#0C2A46" />
                                        <!-- Right Chevron (Orange) -->
                                        <path d="M5.5 2.5 L11.5 2.5 L9 6.5 L11.5 6.5 L8 10.5 L5.5 10.5 L8 6.5 L5.5 6.5 Z" fill="#FA6400" />
                                        <!-- GHN Text (Italic Orange) -->
                                        <text
                                            x="13.5"
                                            y="11"
                                            fill="#FA6400"
                                            font-family="'Inter', sans-serif"
                                            font-weight="900"
                                            font-style="italic"
                                            font-size="10.5"
                                            letter-spacing="-0.5px"
                                        >
                                            GHN
                                        </text>
                                    </svg>
                                </span>
                                <span class="text-body-2 text-slate-800">{{ formatCurrency(order.phiVanChuyen || 0) }}</span>
                            </div>
                            <div v-if="order.phiHoanHang > 0" class="summary-row mb-4">
                                <span class="text-slate-500 d-flex align-center">
                                    <span>Phí hoàn hàng:</span>
                                    <svg
                                        width="45"
                                        height="15"
                                        viewBox="0 0 45 15"
                                        fill="none"
                                        xmlns="http://www.w3.org/2000/svg"
                                        style="display: inline-block; vertical-align: middle; margin-left: 6px"
                                    >
                                        <!-- Left Chevron (Deep Blue/Teal) -->
                                        <path d="M1 2.5 L7 2.5 L4.5 6.5 L7 6.5 L3.5 10.5 L1 10.5 L3.5 6.5 L1 6.5 Z" fill="#0C2A46" />
                                        <!-- Right Chevron (Orange) -->
                                        <path d="M5.5 2.5 L11.5 2.5 L9 6.5 L11.5 6.5 L8 10.5 L5.5 10.5 L8 6.5 L5.5 6.5 Z" fill="#FA6400" />
                                        <!-- GHN Text (Italic Orange) -->
                                        <text
                                            x="13.5"
                                            y="11"
                                            fill="#FA6400"
                                            font-family="'Inter', sans-serif"
                                            font-weight="900"
                                            font-style="italic"
                                            font-size="10.5"
                                            letter-spacing="-0.5px"
                                        >
                                            GHN
                                        </text>
                                    </svg>
                                </span>
                                <span class="text-body-2 text-slate-800">{{ formatCurrency(order.phiHoanHang || 0) }}</span>
                            </div>
                            <v-divider class="my-5 border-opacity-25"></v-divider>
                            <div class="summary-row pb-2">
                                <span class="text-body-2 text-slate-800">Tổng cộng:</span>
                                <span class="text-body-2 text-primary" style="font-weight: 700 !important">{{
                                    formatCurrency(orderTotalAmount)
                                }}</span>
                            </div>
                        </div>
                    </div>
                </v-card>

                <!-- 2. Payment History -->
                <v-card elevation="0" class="premium-card mb-0 bg-white flex-grow-1">
                    <div class="card-title pa-4 border-b d-flex align-center bg-slate-50">
                        <CreditCardIcon size="20" class="mr-3 text-primary" />
                        <span class="text-slate-800">Lịch sử thanh toán</span>
                    </div>
                    <v-card-text class="pa-3">
                        <template v-if="order.listsGiaoDichThanhToan?.length">
                            <div v-for="pay in [order.listsGiaoDichThanhToan[0]]" :key="pay.id">
                                <div class="info-group mb-3">
                                    <div class="d-flex justify-space-between align-start w-100">
                                        <div>
                                            <div class="text-body-2 text-slate-500 mb-2">Phương thức thanh toán</div>
                                            <v-chip
                                                variant="tonal"
                                                :color="getPaymentMethodColor(pay.tenPhuongThuc || pay.ghiChu)"
                                                class="px-3 py-1 font-weight-bold"
                                            >
                                                <v-icon start size="16">{{ getPaymentMethodIcon(pay.tenPhuongThuc || pay.ghiChu) }}</v-icon>
                                                {{ formatPaymentMethodName(pay) }}
                                            </v-chip>
                                        </div>
                                        <div class="text-right">
                                            <div class="text-body-2 text-slate-500 mb-2">Tổng tiền</div>
                                            <div class="text-primary" style="font-weight: 700 !important; font-size: 1.1rem">
                                                {{ formatCurrency(pay.soTien) }}
                                            </div>
                                        </div>
                                    </div>
                                </div>
                                <v-divider class="mb-4 border-opacity-10"></v-divider>
                                <div class="info-group mb-3">
                                    <div class="d-flex justify-space-between align-start w-100">
                                        <div>
                                            <div class="text-body-2 text-slate-500 mb-2">Xác nhận giao dịch</div>
                                            <div class="text-body-2 text-slate-700 d-flex align-center mb-2 mt-1">
                                                <v-icon color="primary" class="mr-2" size="18">mdi-clock-outline</v-icon>
                                                <span
                                                    ><span class="font-weight-medium">Thời gian:</span> {{ formatDate(pay.ngayTao) }}</span
                                                >
                                            </div>
                                            <div class="text-body-2 text-slate-700 d-flex align-center">
                                                <v-icon color="primary" class="mr-2" size="18">mdi-account-check-outline</v-icon>
                                                <span
                                                    ><span class="font-weight-medium">Người xác nhận:</span>
                                                    {{ formatNguoiXacNhanThanhToan(pay, order) }}</span
                                                >
                                            </div>
                                        </div>
                                        <div class="text-right d-flex flex-column align-end">
                                            <div class="text-body-2 text-slate-500 mb-2">Trạng thái</div>
                                            <v-chip
                                                :color="getPaymentStatusColor(pay)"
                                                size="small"
                                                variant="tonal"
                                                class="px-3 rounded-lg font-weight-bold mb-2"
                                            >
                                                {{ getPaymentStatusText(pay) }}
                                            </v-chip>
                                        </div>
                                    </div>
                                </div>
                                <v-divider class="mb-3 border-opacity-10"></v-divider>
                                <div class="info-group">
                                    <div class="text-body-2 text-slate-500 mb-2">Ghi chú thanh toán</div>
                                    <div class="text-body-2 text-slate-600 pa-2 bg-slate-50 rounded-lg">
                                        {{ pay.ghiChu || 'Không có ghi chú' }}
                                    </div>
                                </div>
                            </div>
                        </template>
                        <div v-else class="text-center py-8 text-slate-400">Chưa có lịch sử giao dịch</div>
                    </v-card-text>
                </v-card>

                <!-- 3. Action Buttons Card -->
                <v-card
                    elevation="0"
                    class="premium-card mb-0 pa-4 bg-white d-flex flex-column justify-center ga-3 flex-grow-0"
                    style="border: 1px dashed rgba(30, 37, 124, 0.3) !important; background: rgba(30, 37, 124, 0.02) !important"
                >
                    <v-btn
                        v-if="canTaoLinkThanhToanLai"
                        variant="flat"
                        class="rounded-lg px-6"
                        height="44"
                        style="background-color: #1e257c !important; color: #ffffff !important"
                        :loading="repayLoading"
                        @click="handleTaoLinkThanhToanLai"
                    >
                        <template v-slot:prepend>
                            <v-icon size="18" class="mr-1" color="#ffffff">mdi-qrcode-scan</v-icon>
                        </template>
                        <span class="text-white font-weight-bold">Tạo QR / Link VNPay</span>
                    </v-btn>

                    <v-btn v-if="canHoanPhi" variant="flat" color="deep-purple" class="rounded-lg px-6" height="44" @click="confirmHoanPhi">
                        <template v-slot:prepend>
                            <v-icon size="18" class="mr-1">mdi-cash-refund</v-icon>
                        </template>
                        Xác nhận hoàn phí
                    </v-btn>
                    <div v-else-if="order.daHoanPhi" class="d-flex align-center justify-center ga-2 py-1">
                        <v-icon size="18" color="success">mdi-check-decagram</v-icon>
                        <span class="text-success font-weight-bold">Đã hoàn phí cho khách</span>
                    </div>

                    <!-- 2 Nút thao tác nhanh trực tiếp: Giao thất bại & Khách không nhận (Chỉ hiển thị khi Đang giao hàng) -->
                    <template v-if="isDelivering">
                        <v-btn
                            color="#f59e0b"
                            variant="flat"
                            class="rounded-lg px-6"
                            height="44"
                            style="background-color: #f59e0b !important; color: #ffffff !important"
                            @click="requestStatusUpdate(ORDER_STATUS.GIAO_THAT_BAI)"
                        >
                            <template v-slot:prepend>
                                <v-icon size="18" class="mr-1" color="#ffffff">mdi-truck-alert-outline</v-icon>
                            </template>
                            <span class="text-white font-weight-bold" style="color: #ffffff !important">Giao thất bại</span>
                        </v-btn>
                        <v-btn
                            color="#ef4444"
                            variant="flat"
                            class="rounded-lg px-6"
                            height="44"
                            style="background-color: #ef4444 !important; color: #ffffff !important"
                            @click="requestStatusUpdate(ORDER_STATUS.KHACH_KHONG_NHAN)"
                        >
                            <template v-slot:prepend>
                                <v-icon size="18" class="mr-1" color="#ffffff">mdi-account-cancel-outline</v-icon>
                            </template>
                            <span class="text-white font-weight-bold" style="color: #ffffff !important">Khách không nhận</span>
                        </v-btn>
                    </template>

                    <!-- Nút Giao lại đơn hàng khi Giao thất bại hoặc Khách không nhận -->
                    <template
                        v-if="
                            order.trangThai === ORDER_STATUS.GIAO_THAT_BAI ||
                            order.trangThai === ORDER_STATUS_ORDINALS.GIAO_THAT_BAI ||
                            String(order.trangThai) === '7' ||
                            order.trangThai === ORDER_STATUS.KHACH_KHONG_NHAN ||
                            order.trangThai === ORDER_STATUS_ORDINALS.KHACH_KHONG_NHAN ||
                            String(order.trangThai) === '8'
                        "
                    >
                        <v-btn
                            variant="flat"
                            class="rounded-lg px-6"
                            height="44"
                            style="background-color: #1e257c !important; color: #ffffff !important"
                            @click="requestStatusUpdate(ORDER_STATUS.DANG_GIAO)"
                        >
                            <template v-slot:prepend>
                                <v-icon size="18" class="mr-1" color="#ffffff">mdi-truck-fast-outline</v-icon>
                            </template>
                            <span class="text-white font-weight-bold">Giao lại đơn hàng</span>
                        </v-btn>
                    </template>
                    <!-- Nút Đặt lại đơn hàng khi đơn đã bị hủy -->
                    <v-btn
                        v-if="order.trangThai === ORDER_STATUS.DA_HUY"
                        color="success"
                        variant="flat"
                        class="rounded-lg px-6"
                        height="44"
                        @click="handleReorder"
                    >
                        <template v-slot:prepend>
                            <v-icon size="18" class="mr-1">mdi-refresh</v-icon>
                        </template>
                        Đặt lại đơn hàng
                    </v-btn>

                    <v-btn variant="flat" color="primary" class="rounded-lg px-6" height="44" @click="printInvoice">
                        <template v-slot:prepend>
                            <PrinterIcon size="18" class="mr-1" />
                        </template>
                        In hóa đơn
                    </v-btn>
                    <v-btn v-if="canEditOrder" color="primary" variant="flat" class="rounded-lg px-6" height="44" @click="openEditModal">
                        <template v-slot:prepend>
                            <PencilIcon size="18" class="mr-2" />
                        </template>
                        Chỉnh sửa đơn hàng
                    </v-btn>
                </v-card>
            </v-col>
        </v-row>

        <v-card v-if="loaded" elevation="0" class="premium-card-detail mt-8 bg-white overflow-hidden">
            <div class="card-title pa-4 border-b d-flex align-center justify-space-between bg-slate-50">
                <div class="d-flex align-center">
                    <LayoutGridIcon size="20" class="mr-3 text-primary" />
                    <span class="text-slate-800">Sản phẩm đã đặt</span>
                </div>
            </div>

            <AdminFilter
                title="Tìm kiếm sản phẩm"
                class="px-4 pt-4 border-b-0"
                @refresh="
                    () => {
                        productSearch = '';
                        priceRange = [0, maxOrderPrice];
                        productColorFilter = null;
                        productSizeFilter = null;
                        productPagination.page = 1;
                    }
                "
            >
                <v-col cols="12" md="4" class="pr-2">
                    <div class="text-caption font-weight-medium text-slate-700 mb-1" style="height: 20px">Từ khóa</div>
                    <v-text-field
                        v-model="productSearch"
                        placeholder="Tìm tên, mã..."
                        variant="outlined"
                        density="compact"
                        hide-details
                        prepend-inner-icon="mdi-magnify"
                        class="compact-input"
                        @input="productPagination.page = 1"
                    ></v-text-field>
                </v-col>
                <v-col cols="12" md="3" class="px-2">
                    <div class="text-caption font-weight-medium text-slate-700 mb-1" style="height: 20px">Màu sắc</div>
                    <v-select
                        v-model="productColorFilter"
                        :items="availableColors"
                        placeholder="Tất cả"
                        variant="outlined"
                        density="compact"
                        hide-details
                        class="compact-input"
                        :menu-props="{ contentClass: 'product-select-menu' }"
                        @update:modelValue="productPagination.page = 1"
                    ></v-select>
                </v-col>
                <v-col cols="12" md="3" class="px-2">
                    <div class="text-caption font-weight-medium text-slate-700 mb-1" style="height: 20px">Kích thước</div>
                    <v-select
                        v-model="productSizeFilter"
                        :items="availableSizes"
                        placeholder="Tất cả"
                        variant="outlined"
                        density="compact"
                        hide-details
                        class="compact-input"
                        :menu-props="{ contentClass: 'product-select-menu' }"
                        @update:modelValue="productPagination.page = 1"
                    ></v-select>
                </v-col>
                <template #after>
                    <div class="mt-4 px-2">
                        <div class="d-flex align-center justify-space-between mb-1" style="height: 20px">
                            <div class="d-flex align-center ga-2">
                                <v-icon size="15" color="#3b82f6" class="mr-2">mdi-cash-multiple</v-icon>
                                <span class="text-caption font-weight-medium text-slate-700">Khoảng giá</span>
                            </div>
                            <span class="text-caption font-weight-medium text-slate-700">
                                {{ formatCurrency(priceRange[0]) }} – {{ formatCurrency(priceRange[1]) }}
                            </span>
                        </div>
                        <v-range-slider
                            v-model="priceRange"
                            :min="0"
                            :max="maxOrderPrice"
                            :step="10000"
                            hide-details
                            color="primary"
                            track-color="#e2e8f0"
                            track-size="2"
                            thumb-size="14"
                            class="blue-range-slider"
                            @update:modelValue="productPagination.page = 1"
                        />
                    </div>
                </template>
            </AdminFilter>

            <AdminTable
                :headers="productColumns"
                :items="paginatedProducts"
                :showAddButton="false"
                hideToolbar
                class="all-center-table full-width-admin-table"
            >
                <template #row="{ item }">
                    <tr class="hover-row" :class="{ 'price-changed-cell': isPriceChanged(item) }">
                        <td class="py-4">
                            <v-avatar size="52" class="rounded-lg border bg-slate-50 elevation-1 overflow-hidden">
                                <SafeProductImage :src="item.hinhAnh" :alt="item.tenSanPham" :iconSize="26" />
                            </v-avatar>
                        </td>
                        <td class="py-4">
                            <div class="text-slate-900 text-body-2">{{ item.tenSanPham || 'N/A' }}</div>
                        </td>
                        <td class="py-4">
                            <div class="text-primary">#{{ item.maChiTietSanPham || item.maSanPham || 'N/A' }}</div>
                        </td>
                        <td class="py-4">
                            <span class="text-slate-600">
                                {{ item.mauSac || '—' }}
                            </span>
                        </td>
                        <td class="py-4">
                            <span class="text-slate-600">
                                {{ item.kichThuoc || '—' }}
                            </span>
                        </td>
                        <td class="py-4">
                            <span class="text-body-2 text-slate-800">{{ item.soLuong }}</span>
                        </td>
                        <td class="py-4 text-slate-700">
                            <template v-if="isPriceChanged(item)">
                                <span class="text-decoration-line-through text-slate-400 mr-1">{{ formatCurrency(item.donGia) }}</span>
                                <span class="text-warning font-weight-bold">{{ formatCurrency(item.giaHienTai) }}</span>
                            </template>
                            <template v-else-if="item.phanTramGiam && item.phanTramGiam > 0">
                                <div class="d-flex flex-column align-center">
                                    <div class="d-flex align-center justify-center ga-1">
                                        <span class="text-decoration-line-through text-slate-400 text-caption">{{
                                            formatCurrency(item.giaGoc)
                                        }}</span>
                                        <v-chip
                                            size="x-small"
                                            color="error"
                                            variant="flat"
                                            class="font-weight-bold px-1"
                                            style="height: 16px; font-size: 10px"
                                            >-{{ item.phanTramGiam }}%</v-chip
                                        >
                                    </div>
                                    <span class="font-weight-medium text-slate-900">{{ formatCurrency(item.donGia) }}</span>
                                    <span
                                        v-if="item.tenDotGiamGia"
                                        class="text-caption text-primary font-weight-medium"
                                        style="font-size: 11px"
                                        >{{ item.tenDotGiamGia }}</span
                                    >
                                </div>
                            </template>
                            <template v-else>{{ formatCurrency(item.donGia) }}</template>
                        </td>
                        <td class="py-4 text-primary text-body-2">
                            <span>{{ formatCurrency(Number(item.soLuong) * Number(item.donGia)) }}</span>
                        </td>
                    </tr>
                </template>
                <template #pagination>
                    <AdminPagination
                        v-model="productPagination.page"
                        :page-size="productPagination.size"
                        @update:pageSize="productPagination.size = $event"
                        @update:page-size="productPagination.size = $event"
                        :total-pages="productTotalPages"
                        :total-elements="filteredProducts.length"
                        :current-size="paginatedProducts.length"
                    />
                </template>
            </AdminTable>
        </v-card>

        <div v-else-if="loading" class="d-flex flex-column align-center justify-center py-16">
            <v-progress-circular indeterminate color="primary" size="64"></v-progress-circular>
            <div class="mt-4 text-slate-500">Đang tải thông tin hóa đơn...</div>
        </div>

        <!-- History Modal (Lịch sử biến động đơn hàng) -->
        <v-dialog v-model="showHistoryModal" max-width="850">
            <v-card class="rounded-xl overflow-hidden shadow-2xl border-0 bg-white d-flex flex-column">
                <!-- Header gradient màu xanh thương hiệu AeroStride -->
                <div class="history-dialog-header px-6 py-5 d-flex align-center justify-space-between">
                    <div class="d-flex align-center ga-3">
                        <div class="history-header-icon-wrap">
                            <v-icon size="24" color="#ffffff">mdi-history</v-icon>
                        </div>
                        <div>
                            <h3 class="history-modal-title mb-0">Lịch sử biến động đơn hàng</h3>
                            <div class="history-modal-subtitle mt-1">
                                <span>Mã đơn:</span> <span class="history-order-badge">#{{ order.maHoaDon }}</span>
                                <span class="mx-2 opacity-60">•</span>
                                <span>{{ allHistoryLogs.length }} lượt ghi nhận</span>
                            </div>
                        </div>
                    </div>
                    <v-btn icon variant="text" size="small" class="history-close-btn rounded-circle" @click="showHistoryModal = false">
                        <v-icon size="20" color="#ffffff">mdi-close</v-icon>
                    </v-btn>
                </div>

                <v-card-text class="pa-6 bg-slate-50 history-modal-body">
                    <div v-if="allHistoryLogs.length === 0" class="text-center py-12 text-slate-400">
                        <v-icon size="48" color="slate-300" class="mb-2">mdi-text-box-remove-outline</v-icon>
                        <div class="text-body-1 font-weight-medium">Chưa có dữ liệu lịch sử cho đơn hàng này</div>
                    </div>

                    <div v-else class="history-scroll-container">
                        <v-timeline side="end" density="comfortable" line-color="slate-300" class="enhanced-history-timeline">
                            <v-timeline-item
                                v-for="(log, idx) in allHistoryLogs"
                                :key="log.id || idx"
                                :dot-color="getStatusTone(log.trangThaiMoi)"
                                fill-dot
                                size="small"
                                class="history-timeline-node"
                                :style="{ '--delay-idx': idx }"
                            >
                                <template #icon>
                                    <v-icon size="14" color="white">{{ getStatusInfo(log.trangThaiMoi).icon || 'mdi-circle' }}</v-icon>
                                </template>

                                <div class="history-item-card pa-4 rounded-xl border bg-white shadow-2xs hover-lift">
                                    <!-- Card Header: Status Chip & Timestamp -->
                                    <div class="d-flex align-center justify-space-between flex-wrap ga-2 mb-2">
                                        <div class="d-flex align-center ga-2">
                                            <v-chip
                                                size="small"
                                                variant="flat"
                                                :class="['font-weight-bold px-3 shadow-2xs', getStatusInfo(log.trangThaiMoi).chipClass]"
                                            >
                                                <v-icon size="14" class="mr-1">{{
                                                    getStatusInfo(log.trangThaiMoi).icon || 'mdi-information-outline'
                                                }}</v-icon>
                                                {{ getStatusInfo(log.trangThaiMoi).text }}
                                            </v-chip>
                                            <v-chip
                                                v-if="idx === 0"
                                                size="x-small"
                                                color="primary"
                                                variant="flat"
                                                class="font-weight-bold rounded-pill pulse-badge"
                                            >
                                                Mới nhất
                                            </v-chip>
                                        </div>

                                        <div
                                            class="d-flex align-center text-caption text-slate-500 font-weight-medium bg-slate-100 px-3 py-1 rounded-pill"
                                        >
                                            <v-icon size="14" color="slate-400" class="mr-1">mdi-clock-outline</v-icon>
                                            {{ formatDate(log.ngayTao) }}
                                        </div>
                                    </div>

                                    <!-- Card Body: Description Note -->
                                    <div
                                        class="history-note-box pa-3 rounded-lg bg-slate-50 border-l-4 my-2"
                                        :style="{ borderLeftColor: getStatusTone(log.trangThaiMoi) }"
                                    >
                                        <div class="text-body-2 text-slate-700 font-weight-medium">
                                            {{ log.ghiChu || 'Cập nhật trạng thái hệ thống' }}
                                        </div>
                                    </div>

                                    <!-- Card Footer: Performer & Optional status transition -->
                                    <div class="d-flex align-center justify-space-between text-caption text-slate-500 pt-1 flex-wrap ga-2">
                                        <div class="d-flex align-center ga-2">
                                            <v-avatar size="22" color="slate-200">
                                                <v-icon size="14" color="slate-600">mdi-account</v-icon>
                                            </v-avatar>
                                            <span
                                                >Thực hiện bởi:
                                                <strong class="text-slate-700 font-weight-bold">{{
                                                    formatNguoi(log.nguoiThucHien, order.orderType === 'ONLINE')
                                                }}</strong></span
                                            >
                                        </div>

                                        <div
                                            v-if="log.trangThaiCu"
                                            class="d-flex align-center ga-1 text-slate-400 bg-slate-100 px-2 py-1 rounded"
                                        >
                                            <span>{{ getStatusInfo(log.trangThaiCu).text }}</span>
                                            <v-icon size="12">mdi-arrow-right</v-icon>
                                            <span class="font-weight-bold text-slate-700">{{ getStatusInfo(log.trangThaiMoi).text }}</span>
                                        </div>
                                    </div>
                                </div>
                            </v-timeline-item>
                        </v-timeline>
                    </div>
                </v-card-text>
            </v-card>
        </v-dialog>

        <!-- Confirmation Dialog -->
        <AdminConfirm
            v-model:show="confirmDialog.show"
            :title="confirmDialog.title"
            :message="confirmDialog.message"
            :color="confirmDialog.color"
            :loading="confirmDialog.loading"
            :show-input="confirmDialog.showInput"
            :input-label="confirmDialog.inputLabel"
            :input-required="confirmDialog.inputRequired"
            :suggestions="confirmDialog.suggestions"
            @confirm="(note) => confirmDialog.action(note)"
        />

        <!-- Edit Order Dialog -->
        <v-dialog v-model="editOrderDialogOpen" max-width="650px" persistent>
            <v-card class="rounded-xl overflow-hidden elevation-12">
                <v-card-title class="pa-5 bg-slate-50 border-b d-flex justify-space-between align-center">
                    <span class="text-h6 font-weight-bold text-slate-800">Chỉnh sửa đơn hàng</span>
                    <v-btn icon variant="text" color="slate-400" @click="editOrderDialogOpen = false">
                        <v-icon>mdi-close</v-icon>
                    </v-btn>
                </v-card-title>

                <!-- Beautiful Tabs -->
                <v-tabs v-model="activeTab" color="primary" border-b grow density="comfortable">
                    <v-tab :value="0" class="text-none font-weight-bold">
                        <v-icon start size="18" class="mr-2">mdi-list-status</v-icon>
                        Trạng thái đơn
                    </v-tab>
                    <v-tab :value="1" class="text-none font-weight-bold">
                        <v-icon start size="18" class="mr-2">mdi-truck-delivery-outline</v-icon>
                        Thông tin giao nhận
                    </v-tab>
                </v-tabs>

                <v-card-text class="pa-6">
                    <v-window v-model="activeTab">
                        <!-- TAB 1: Status selection & update note -->
                        <v-window-item :value="0">
                            <v-row class="ga-3" dense>
                                <!-- Order Status Selection -->
                                <v-col cols="12" class="mb-2">
                                    <span class="text-body-2 text-slate-600 font-weight-bold d-block mb-2">Trạng thái mới chuyển tới</span>
                                    <v-select
                                        v-model="editForm.trangThai"
                                        :items="allowedStatuses"
                                        item-title="title"
                                        item-value="value"
                                        placeholder="Chọn trạng thái mới"
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                    ></v-select>
                                </v-col>

                                <!-- Status Update Note (Visible if status changed) -->
                                <v-col
                                    cols="12"
                                    v-if="
                                        editForm.trangThai &&
                                        getOrderStatusOrdinal(editForm.trangThai) !== getOrderStatusOrdinal(order.trangThai)
                                    "
                                    class="mb-2"
                                >
                                    <span class="text-body-2 text-warning font-weight-bold d-block mb-2">Mô tả cập nhật trạng thái</span>
                                    <v-text-field
                                        v-model="editForm.ghiChuTrangThai"
                                        placeholder="Nhập mô tả thay đổi trạng thái..."
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                    ></v-text-field>
                                </v-col>
                            </v-row>
                        </v-window-item>

                        <!-- TAB 2: Shipping/Delivery Information -->
                        <v-window-item :value="1">
                            <v-row class="ga-3" dense>
                                <v-col cols="12" v-if="order.daSuaThongTin">
                                    <v-alert
                                        type="warning"
                                        variant="tonal"
                                        density="compact"
                                        class="rounded-lg font-weight-medium text-caption"
                                    >
                                        Thông tin giao nhận của đơn hàng này đã được chỉnh sửa 1 lần (quy định tối đa 1 lần).
                                    </v-alert>
                                </v-col>
                                <!-- Recipient Name Field -->
                                <v-col cols="12" class="mb-2">
                                    <span class="text-body-2 text-slate-600 font-weight-bold d-block mb-2">Tên người nhận</span>
                                    <v-text-field
                                        v-model="editForm.tenNguoiNhan"
                                        placeholder="Nhập tên người nhận..."
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                        :disabled="order.daSuaThongTin"
                                        prepend-inner-icon="mdi-account"
                                    ></v-text-field>
                                </v-col>
                                <!-- Phone Field -->
                                <v-col cols="12" class="mb-2">
                                    <span class="text-body-2 text-slate-600 font-weight-bold d-block mb-2">Số điện thoại nhận hàng</span>
                                    <v-text-field
                                        v-model="editForm.soDienThoaiNguoiNhan"
                                        placeholder="Nhập số điện thoại..."
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                        :disabled="order.daSuaThongTin"
                                        prepend-inner-icon="mdi-phone"
                                    ></v-text-field>
                                </v-col>

                                <!-- Address Field -->
                                <v-col cols="12" class="mb-2">
                                    <span class="text-body-2 text-slate-600 font-weight-bold d-block mb-2">Địa chỉ giao hàng</span>
                                    <v-textarea
                                        v-model="editForm.diaChiNguoiNhan"
                                        placeholder="Nhập địa chỉ giao hàng chi tiết..."
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                        :disabled="order.daSuaThongTin"
                                        rows="3"
                                        prepend-inner-icon="mdi-map-marker"
                                    ></v-textarea>
                                </v-col>

                                <!-- Notes Field -->
                                <v-col cols="12" class="mb-2">
                                    <span class="text-body-2 text-slate-600 font-weight-bold d-block mb-2">Ghi chú đơn hàng</span>
                                    <v-textarea
                                        v-model="editForm.ghiChu"
                                        placeholder="Ghi chú cho shipper hoặc cửa hàng..."
                                        variant="outlined"
                                        rounded="lg"
                                        density="comfortable"
                                        hide-details
                                        rows="2"
                                        prepend-inner-icon="mdi-note-text"
                                    ></v-textarea>
                                </v-col>
                            </v-row>
                        </v-window-item>
                    </v-window>
                </v-card-text>

                <v-card-actions class="pa-5 bg-slate-50 border-t d-flex justify-end ga-3">
                    <v-btn variant="outlined" color="slate-500" class="rounded-lg px-4" height="40" @click="editOrderDialogOpen = false">
                        Hủy
                    </v-btn>
                    <v-btn variant="flat" color="primary" class="rounded-lg px-6" height="40" :loading="loading" @click="submitEditOrder">
                        Lưu thay đổi
                    </v-btn>
                </v-card-actions>
            </v-card>
        </v-dialog>

        <!-- Modal Tạo QR / Link thanh toán VNPay -->
        <v-dialog v-model="showRepayDialog" max-width="480">
            <v-card class="rounded-xl overflow-hidden">
                <div class="pa-4 d-flex align-center justify-space-between text-white" style="background: #1e257c">
                    <div class="d-flex align-center">
                        <v-icon class="mr-2" color="white">mdi-credit-card-sync-outline</v-icon>
                        <span class="font-weight-bold text-subtitle-1">Thanh toán lại qua VNPay</span>
                    </div>
                    <v-btn icon="mdi-close" variant="text" size="small" color="white" @click="showRepayDialog = false"></v-btn>
                </div>
                <v-card-text class="pa-6 text-center">
                    <div class="mb-3 text-subtitle-2 text-slate-600">
                        Đơn hàng: <strong class="text-slate-800">#{{ order.maHoaDon }}</strong> — Số tiền:
                        <strong class="text-primary">{{ formatCurrency(orderTotalAmount) }}</strong>
                    </div>
                    <div v-if="repayQrUrl" class="d-flex justify-center my-4 pa-3 bg-slate-50 rounded-xl border">
                        <img :src="repayQrUrl" alt="QR VNPay" style="width: 220px; height: 220px; object-fit: contain" />
                    </div>
                    <p class="text-caption text-slate-500 mb-4">
                        Khách hàng có thể quét mã QR bằng App Ngân hàng / VNPay hoặc truy cập đường link bên dưới.
                    </p>
                    <v-text-field :model-value="repayUrl" readonly density="compact" variant="outlined" class="mb-3" hide-details>
                        <template v-slot:append-inner>
                            <v-btn size="small" variant="text" color="primary" class="font-weight-bold" @click="copyRepayUrl">
                                <v-icon start size="16">{{ copySuccess ? 'mdi-check' : 'mdi-content-copy' }}</v-icon>
                                {{ copySuccess ? 'Đã chép' : 'Sao chép' }}
                            </v-btn>
                        </template>
                    </v-text-field>
                    <div class="d-flex ga-2 mt-4">
                        <v-btn variant="outlined" class="flex-grow-1 font-weight-bold" @click="showRepayDialog = false"> Đóng </v-btn>
                        <v-btn color="primary" variant="flat" class="flex-grow-1 font-weight-bold" :href="repayUrl" target="_blank">
                            <v-icon start size="16">mdi-open-in-new</v-icon>
                            Mở cổng thanh toán
                        </v-btn>
                    </div>
                </v-card-text>
            </v-card>
        </v-dialog>
    </v-container>
</template>

<style scoped>
/* Common Layout */
.screen-scroll {
    height: 100%;
    overflow-y: auto !important;
    overflow-x: hidden;
}

.header-section {
    display: flex;
    justify-content: space-between;
    align-items: center;
}

@media (max-width: 960px) {
    .header-section {
        flex-direction: column;
        align-items: flex-start;
        gap: 20px;
    }
}

.hover-row:hover {
    background-color: #f8fafc;
    cursor: pointer;
}

/* Đổi giá: dòng cảnh báo màu vàng */
.price-warning-row td {
    background-color: #fffbeb !important;
    border-bottom: 1px solid #fde68a !important;
}

.price-changed-cell td {
    background-color: #fffdf5 !important;
}

.discount-amount-row {
    color: #b91c1c !important;
}

.discount-amount-value {
    color: #b91c1c !important;
    font-weight: 800 !important;
    letter-spacing: 0.15px;
    text-shadow: 0 0 0 #b91c1c;
}

.customer-main-col,
.customer-contact-col {
    min-height: 140px;
}

.customer-info-row {
    flex-wrap: nowrap;
}

.contact-item {
    line-height: 1.05;
}

/* Horizontal Timeline Design */
.timeline-wrap {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    position: relative;
    padding: 10px 0;
}

.timeline-step {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    position: relative;
    z-index: 1;
}

.node-section {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
    height: 44px;
    margin-bottom: 12px;
    position: relative;
    z-index: 2;
}

/* Timeline Connecting Line */
.node-section::before,
.node-section::after {
    content: '';
    position: absolute;
    top: 50%;
    height: 3px;
    background: #e2e8f0;
    transform: translateY(-50%);
    z-index: 1;
    transition: background 0.4s ease;
}

.node-section::before {
    left: 0;
    right: 50%;
}

.node-section::after {
    left: 50%;
    right: 0;
}

.timeline-step:first-child .node-section::before,
.timeline-step:last-child .node-section::after {
    display: none;
}

/* Active/Done States for Line */
.timeline-step.done .node-section::before,
.timeline-step.done .node-section::after,
.timeline-step.active .node-section::before {
    background: #1e257c;
}

.node {
    width: 44px;
    height: 44px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #ffffff !important;
    color: #94a3b8 !important;
    z-index: 5;
    border: 2px solid #e2e8f0 !important;
    transition: all 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

.timeline-step.done .node {
    background: #1e257c !important;
    color: #ffffff !important;
    border-color: #1e257c !important;
}

.timeline-step.active .node {
    border-color: #1e257c !important;
    color: #1e257c !important;
    box-shadow: 0 0 0 4px rgba(30, 37, 124, 0.15);
    animation: timeline-pulse 2s infinite;
}

/* Exception Nodes (Giao thất bại / Khách không nhận / Đã hủy) */
.timeline-step .node.node-exception {
    transition: all 0.3s ease;
}

.timeline-step.done .node.node-exception-7,
.timeline-step.done .node-exception-7 {
    background: #d97706 !important;
    border-color: #d97706 !important;
    color: #ffffff !important;
}

.timeline-step.active .node.node-exception-7,
.timeline-step.active .node-exception-7 {
    border-color: #d97706 !important;
    color: #d97706 !important;
    box-shadow: 0 0 0 4px rgba(217, 119, 6, 0.25) !important;
}

.timeline-step.done .node.node-exception-8,
.timeline-step.done .node-exception-8,
.timeline-step.done .node.node-exception-5,
.timeline-step.done .node-exception-5 {
    background: #dc2626 !important;
    border-color: #dc2626 !important;
    color: #ffffff !important;
}

.timeline-step.active .node.node-exception-8,
.timeline-step.active .node-exception-8,
.timeline-step.active .node.node-exception-5,
.timeline-step.active .node-exception-5 {
    border-color: #dc2626 !important;
    color: #dc2626 !important;
    box-shadow: 0 0 0 4px rgba(220, 38, 38, 0.25) !important;
}

@keyframes timeline-pulse {
    0%,
    100% {
        transform: scale(1);
        box-shadow: 0 0 0 0 rgba(30, 37, 124, 0.4);
    }

    70% {
        transform: scale(1.05);
        box-shadow: 0 0 0 12px rgba(30, 37, 124, 0);
    }
}

/* Timeline Animations */
.timeline-anim-enter-active {
    transition: all 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.timeline-anim-enter-from {
    opacity: 0;
    transform: scale(0.8) translateY(20px);
}

.timeline-anim-move {
    transition: transform 0.5s ease;
}

/* Vertical History Timeline Overrides */
:deep(.custom-history-timeline .v-timeline-item__body) {
    flex: 1 1 auto !important;
    width: 100% !important;
    padding: 0 !important;
}

/* Fix timeline dot alignment */
:deep(.custom-history-timeline .v-timeline-divider) {
    padding-top: 0 !important;
    padding-bottom: 0 !important;
    align-self: center !important;
}

:deep(.custom-history-timeline .v-timeline-item) {
    margin-bottom: 4px !important;
}

:deep(.custom-history-timeline .v-timeline-item__body) {
    padding-top: 2px !important;
    padding-bottom: 2px !important;
}

/* Utilities */
.bg-success-light {
    background: #ecfdf5;
}

.bg-primary-light {
    background: #eff6ff;
}

.payment-item {
    border: 1.5px dashed #e2e8f0;
}

/* Đồng bộ kích thước chữ 13px và loại bỏ in đậm cho toàn màn hình chi tiết hóa đơn */
.screen-scroll,
.screen-scroll :deep(div:not(.v-icon)),
.screen-scroll :deep(span:not(.v-icon)),
.screen-scroll :deep(td),
.screen-scroll :deep(th),
.screen-scroll :deep(p) {
    font-size: 13px !important;
    font-weight: 400 !important;
    text-transform: none !important;
    /* Bỏ in hoa */
}

/* Khử viết hoa toàn bộ cho các phần tử con */
.screen-scroll :deep(*) {
    text-transform: none !important;
}

/* THAY ĐỔI: Đồng bộ tất cả các nút bấm (Buttons) về cỡ 13px và độ đậm 600 để rõ hành động */
.screen-scroll :deep(.v-btn),
.screen-scroll :deep(.v-btn span),
.screen-scroll :deep(.v-btn *),
.screen-scroll :deep(.v-btn__content) {
    font-size: 13px !important;
    font-weight: 600 !important;
}

/* Ngoại lệ: Giữ cỡ chữ 16px CHO DUY NHẤT CÁC TIÊU ĐỀ PHẦN */
.screen-scroll :deep(.card-title),
.screen-scroll :deep(.card-title span),
.screen-scroll :deep(h3),
.screen-scroll :deep(.v-card-title) {
    font-size: 16px !important;
    font-weight: 600 !important;
}

.summary-row {
    display: flex;
    justify-content: space-between;
}

.summary-row span:last-child {
    text-align: right;
}

.history-scroll-container {
    min-height: 200px;
    max-height: 600px;
    overflow-y: auto;
}

@media (max-width: 1264px) {
    .customer-info-row {
        flex-wrap: wrap;
    }

    .customer-main-col,
    .customer-contact-col {
        min-height: unset;
    }
}

.premium-card,
.premium-card-detail {
    border: 1px solid rgba(226, 232, 240, 0.8) !important;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.03) !important;
}

.border-x-0 {
    border-left: none !important;
    border-right: none !important;
}

/* Full-width AdminTable override */
.full-width-admin-table :deep(.admin-table-container) {
    border: none !important;
    margin-bottom: 0 !important;
}

.full-width-admin-table :deep(.native-admin-table) {
    width: 100% !important;
    table-layout: auto !important;
    /* Cho phép bảng giãn hết cỡ */
}

.all-center-table :deep(.data-cell),
.all-center-table :deep(.header-cell),
.all-center-table :deep(th),
.all-center-table :deep(td) {
    text-align: center !important;
    height: auto !important;
    padding: 16px !important;
}

/* Style input text, placeholders and selections */
:deep(.compact-input) .v-field__input,
:deep(.compact-input) input,
:deep(.compact-input) input::placeholder,
:deep(.compact-input) .v-select__selection-text {
    font-size: 13px !important;
}

/* Style select dropdown popover option list */
:global(.product-select-menu .v-list-item-title),
:global(.product-select-menu .v-list-item) {
    font-size: 13px !important;
}

/* ==========================================================================
   ENHANCED ORDER HISTORY TIMELINE STYLES & ANIMATIONS
   ========================================================================== */
.history-dialog-header {
    background: linear-gradient(135deg, #1e257c 0%, #23318c 50%, #1d4ed8 100%) !important;
    position: relative;
    box-shadow: 0 4px 20px rgba(30, 37, 124, 0.25);
    color: #ffffff !important;
}

.history-modal-title {
    color: #ffffff !important;
    font-size: 1.15rem !important;
    font-weight: 700 !important;
    line-height: 1.3 !important;
    letter-spacing: 0.2px;
}

.history-modal-subtitle {
    color: rgba(255, 255, 255, 0.9) !important;
    font-size: 0.825rem !important;
    font-weight: 500;
    display: flex;
    align-items: center;
}

.history-order-badge {
    color: #fef08a !important;
    font-weight: 700 !important;
    background: rgba(255, 255, 255, 0.18);
    padding: 2px 8px;
    border-radius: 6px;
    margin-left: 4px;
    display: inline-block;
}

.history-header-icon-wrap {
    width: 44px;
    height: 44px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.2) !important;
    backdrop-filter: blur(8px);
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px solid rgba(255, 255, 255, 0.35);
    flex-shrink: 0;
}

.history-header-icon-wrap .v-icon {
    color: #ffffff !important;
}

.history-close-btn {
    background: rgba(255, 255, 255, 0.18) !important;
    color: #ffffff !important;
    transition: all 0.25s ease;
    width: 36px !important;
    height: 36px !important;
}

.history-close-btn:hover {
    background: rgba(255, 255, 255, 0.35) !important;
    transform: rotate(90deg) scale(1.05);
}

.history-close-btn .v-icon {
    color: #ffffff !important;
}

.history-scroll-container {
    max-height: 540px;
    overflow-y: auto;
    padding-right: 6px;
}

.history-scroll-container::-webkit-scrollbar {
    width: 6px;
}

.history-scroll-container::-webkit-scrollbar-thumb {
    background: #cbd5e1;
    border-radius: 4px;
}

.history-timeline-node {
    animation: historyCardSlideIn 0.45s cubic-bezier(0.16, 1, 0.3, 1) both;
    animation-delay: calc(var(--delay-idx, 0) * 60ms);
}

@keyframes historyCardSlideIn {
    0% {
        opacity: 0;
        transform: translateY(16px) scale(0.97);
    }
    100% {
        opacity: 1;
        transform: translateY(0) scale(1);
    }
}

.history-item-card {
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    border-color: #e2e8f0 !important;
}

.history-item-card:hover {
    transform: translateY(-2px);
    box-shadow: 0 10px 25px -4px rgba(30, 37, 124, 0.12) !important;
    border-color: #cbd5e1 !important;
}

.history-note-box {
    background-color: #f8fafc;
    transition: background-color 0.2s ease;
}

.history-item-card:hover .history-note-box {
    background-color: #f1f5f9;
}

.pulse-badge {
    animation: pulseBadgeGlow 2s infinite ease-in-out;
}

@keyframes pulseBadgeGlow {
    0%,
    100% {
        box-shadow: 0 0 0 0 rgba(30, 37, 124, 0.4);
    }
    50% {
        box-shadow: 0 0 0 6px rgba(30, 37, 124, 0);
    }
}

:deep(.enhanced-history-timeline .v-timeline-item__body) {
    padding-inline-start: 16px !important;
}

:deep(.enhanced-history-timeline .v-timeline-divider__dot) {
    box-shadow: 0 0 0 4px rgba(255, 255, 255, 0.9);
}
</style>
