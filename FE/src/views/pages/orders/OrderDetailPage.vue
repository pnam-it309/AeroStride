<script setup>
import { ref, onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';

import { dichVuDatHang } from '@/services/public/dichVuDatHang';
import { ORDER_STATUS, ORDER_STATUS_LABELS, ORDER_STATUS_COLORS, ORDER_STATUS_ICONS } from '@/constants/hoaDonConstants';
import defaultShoeImg from '@/assets/images/products/cat_running.jpg';
import SafeProductImage from '@/views/modules/san-pham/components/SafeProductImage.vue';
import { useToastStore } from '@/stores/toastStore';
import { useI18n } from '@/i18n';

const DEFAULT_SHOE_IMAGE = defaultShoeImg || new URL('/src/assets/images/products/cat_running.jpg', import.meta.url).href;

const route = useRoute();
const router = useRouter();
const toastStore = useToastStore();
const { t, locale } = useI18n();
const order = ref(null);
const loading = ref(true);
const cancelLoading = ref(false);
const showCancelDialog = ref(false);

import ReviewModal from '@/components/shared/ReviewModal.vue';
import api from '@/services/apiService';
const showReviewModal = ref(false);
const showRmaDialog = ref(false);
const rmaSubmitting = ref(false);
const rmaForm = ref({
    loaiYeuCau: 'DOI_SIZE',
    idChiTietSanPham: '',
    soLuong: 1,
    sizeMongMuon: '',
    lyDo: ''
});

const openRmaDialog = () => {
    const firstItem = order.value?.items?.[0] || order.value?.chiTietHoaDons?.[0];
    rmaForm.value = {
        loaiYeuCau: 'DOI_SIZE',
        idChiTietSanPham: firstItem?.idChiTietSanPham || '',
        soLuong: 1,
        sizeMongMuon: '',
        lyDo: ''
    };
    showRmaDialog.value = true;
};

const submitRmaRequest = async () => {
    if (rmaForm.value.loaiYeuCau === 'DOI_SIZE') {
        if (!rmaForm.value.idChiTietSanPham) {
            toastStore.warning(t('storeOrders.rmaErrSelectProduct'));
            return;
        }
        if (!rmaForm.value.sizeMongMuon || !rmaForm.value.sizeMongMuon.trim()) {
            toastStore.warning(t('storeOrders.rmaErrDesiredSize'));
            return;
        }
    }
    if (!rmaForm.value.lyDo || rmaForm.value.lyDo.trim().length < 5) {
        toastStore.warning(t('storeOrders.rmaErrReasonMin'));
        return;
    }
    rmaSubmitting.value = true;
    try {
        const res = await api.post('/customer/doi-tra', {
            idHoaDon: order.value.id,
            ...rmaForm.value
        });
        toastStore.success(res.data?.message || t('storeOrders.rmaSubmitSuccess'));
        showRmaDialog.value = false;
    } catch (error) {
        toastStore.error(error?.response?.data?.message || t('storeOrders.rmaSubmitFailed'));
    } finally {
        rmaSubmitting.value = false;
    }
};

const openReviewModal = () => {
    showReviewModal.value = true;
};

const handleReviewSuccess = () => {
    if (typeof fetchOrderDetail === 'function') {
        fetchOrderDetail();
    } else {
        window.location.reload();
    }
};

const showEditDialog = ref(false);

const editLoading = ref(false);
const editForm = ref({ tenNguoiNhan: '', soDienThoaiNguoiNhan: '', diaChiNguoiNhan: '', ghiChu: '' });

const editingItems = ref(false);
const itemsLoading = ref(false);
const editQuantities = ref({});

const statusColor = (status) => ORDER_STATUS_COLORS[status] || '#757575';
const statusIcon = (status) => ORDER_STATUS_ICONS[status] || 'mdi-help-circle-outline';
const statusLabel = (status) => {
    const key = `storeOrders.statusLabels.${status}`;
    const translated = t(key);
    return translated && translated !== key ? translated : ORDER_STATUS_LABELS[status] || status;
};

const formatPrice = (price) => {
    if (!price) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const formatDate = (timestamp) => {
    if (!timestamp) return '';
    return new Intl.DateTimeFormat(locale.value === 'en' ? 'en-US' : 'vi-VN', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    }).format(new Date(timestamp));
};

const formatDateFull = (timestamp) => {
    if (!timestamp) return '';
    return new Intl.DateTimeFormat(locale.value === 'en' ? 'en-US' : 'vi-VN', {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    }).format(new Date(timestamp));
};

const formatPaymentMethod = (method) => {
    if (!method) return t('storeOrders.methodOnline');
    const m = String(method).toUpperCase().trim();
    if (m.includes('COD') || m.includes('TIEN_MAT') || m.includes('TIỀN MẶT')) {
        return t('storeOrders.methodCod');
    }
    if (m === 'ONLINE' || m === 'TRỰC TUYẾN' || m === 'TRUC_TUYEN') {
        return t('storeOrders.methodOnline');
    }
    if (m === 'VNPAY') {
        return t('storeOrders.methodVnpay');
    }
    return locale.value === 'en' ? String(method) : String(method).replace(/online/gi, 'Trực tuyến');
};

const formatStatusNote = (note) => {
    if (!note) return '';
    return note.replace(/\bonline\b/gi, 'trực tuyến');
};

const canCancel = computed(() => {
    return order.value?.trangThai === 'CHO_XAC_NHAN';
});

// Các bước tiến trình đơn hàng (luồng bình thường, bỏ qua Đã hủy / Hoàn đơn)
const timelineSteps = computed(() => {
    if (order.value?.loaiDon === 'TAI_QUAY' || order.value?.loaiDon === 'OFFLINE') {
        return [ORDER_STATUS.CHO_XAC_NHAN, ORDER_STATUS.HOAN_THANH];
    }
    return [ORDER_STATUS.CHO_XAC_NHAN, ORDER_STATUS.XAC_NHAN, ORDER_STATUS.CHO_GIAO, ORDER_STATUS.DANG_GIAO, ORDER_STATUS.HOAN_THANH];
});

// Đơn ở trạng thái bất thường -> không hiển thị thanh ngang mà báo riêng
const isCancelled = computed(() => order.value?.trangThai === ORDER_STATUS.DA_HUY || order.value?.trangThai === ORDER_STATUS.HOAN_DON);

// Vị trí bước hiện tại trong luồng (-1 nếu không thuộc luồng bình thường)
const currentStepIndex = computed(() => timelineSteps.value.indexOf(order.value?.trangThai));

// Khử trùng lặp lịch sử trạng thái đơn hàng (nếu có từ server hoặc multiple fetches)
const uniqueOrderStatusHistories = computed(() => {
    const list = order.value?.lichSuTrangThai || [];
    const seen = new Set();
    return list.filter((item) => {
        const key = `${item.trangThai || ''}_${item.thoiGian || ''}_${(item.ghiChu || '').trim()}`;
        if (seen.has(key)) return false;
        seen.add(key);
        return true;
    });
});

const canRepayOrder = computed(() => {
    if (!order.value || order.value.laTienMat) return false;
    const payMethod = String(order.value.phuongThucThanhToan || '')
        .toUpperCase()
        .trim();
    if (payMethod.includes('COD') || payMethod.includes('TIEN_MAT') || payMethod.includes('TIỀN MẶT')) {
        return false;
    }
    if (typeof order.value.choPhepThanhToanLai === 'boolean') {
        return order.value.choPhepThanhToanLai;
    }
    const isUnpaid = !order.value.daThanhToan;
    const isChoXacNhan = order.value.trangThai === 'CHO_XAC_NHAN' || order.value.trangThai === 0 || order.value.trangThai === '0';
    return !order.value.laTienMat && isUnpaid && isChoXacNhan;
});

const isPriceChanged = (item) => item.giaHienTai != null && Number(item.giaHienTai) !== Number(item.donGia);

const repayLoading = ref(false);

const handleRepay = async () => {
    repayLoading.value = true;
    try {
        const returnUrl = `${window.location.origin}/my-orders/${route.params.id}`;
        const url = await dichVuDatHang.taoUrlThanhToanLai(route.params.id, returnUrl);
        if (url) {
            window.location.href = url;
        } else {
            toastStore.error('Không lấy được URL thanh toán. Vui lòng thử lại.');
        }
    } catch (error) {
        console.error('Error creating VNPay URL:', error);
        toastStore.error(error.response?.data?.message || 'Tạo thanh toán thất bại');
    } finally {
        repayLoading.value = false;
    }
};

const handleVnPayReturn = async () => {
    const params = route.query || {};
    if (!params.vnp_ResponseCode) return;
    try {
        // Gửi callback về backend để verify chữ ký và lưu trạng thái đã thanh toán
        const res = await dichVuDatHang.xacNhanThanhToanVnPay(params);
        if (res?.success) {
            toastStore.success('Thanh toán VNPay thành công! Đơn hàng của bạn đã được ghi nhận thanh toán.');
            await fetchOrder();
        } else {
            toastStore.warning(res?.message || 'Thanh toán VNPay chưa hoàn tất. Bạn có thể thử thanh toán lại.');
        }
    } catch (error) {
        console.error('VNPay verify error:', error);
        toastStore.error('Không xác nhận được kết quả thanh toán. Vui lòng kiểm tra lại đơn hàng.');
    } finally {
        // Dọn query params VNPay khỏi URL, giữ lại code/phone nếu có để khách vãng lai vẫn xem lại được đơn
        const preservedQuery = {};
        if (params.code) preservedQuery.code = params.code;
        if (params.phone) preservedQuery.phone = params.phone;
        router.replace({ path: `/my-orders/${route.params.id}`, query: preservedQuery });
    }
};

const fetchOrder = async () => {
    loading.value = true;
    try {
        if (route.query.code && route.query.phone) {
            order.value = await dichVuDatHang.traCuuDonHang(route.query.code, route.query.phone);
        } else {
            order.value = await dichVuDatHang.layChiTietDonHang(route.params.id);
        }
    } catch (error) {
        console.error('Error fetching order:', error);
        toastStore.error(error.response?.data?.message || 'Không thể tải chi tiết đơn hàng');
    } finally {
        loading.value = false;
    }
};

const openEditDialog = () => {
    editForm.value = {
        tenNguoiNhan: order.value.tenNguoiNhan || '',
        soDienThoaiNguoiNhan: order.value.soDienThoaiNguoiNhan || '',
        diaChiNguoiNhan: order.value.diaChiNguoiNhan || '',
        ghiChu: order.value.ghiChu || ''
    };
    showEditDialog.value = true;
};

const handleSaveShipping = async () => {
    if (!editForm.value.tenNguoiNhan?.trim() || !editForm.value.soDienThoaiNguoiNhan?.trim() || !editForm.value.diaChiNguoiNhan?.trim()) {
        toastStore.warning('Vui lòng nhập đầy đủ tên, số điện thoại và địa chỉ nhận hàng');
        return;
    }
    editLoading.value = true;
    try {
        await dichVuDatHang.capNhatThongTinNhanHang(route.params.id, editForm.value);
        showEditDialog.value = false;
        toastStore.success('Cập nhật thông tin nhận hàng thành công');
        await fetchOrder();
    } catch (error) {
        console.error('Error updating shipping info:', error);
        toastStore.error(error.response?.data?.message || 'Cập nhật thông tin thất bại');
    } finally {
        editLoading.value = false;
    }
};

const startEditItems = () => {
    const map = {};
    (order.value.items || []).forEach((it) => {
        map[it.idChiTietSanPham] = it.soLuong;
    });
    editQuantities.value = map;
    editingItems.value = true;
};

const cancelEditItems = () => {
    editingItems.value = false;
    editQuantities.value = {};
};

const changeQty = (idChiTietSanPham, delta) => {
    const current = Number.parseInt(editQuantities.value[idChiTietSanPham], 10) || 1;
    const next = current + delta;
    if (next < 1) return;
    editQuantities.value[idChiTietSanPham] = next;
};

const handleQuantityInput = (idChiTietSanPham, event) => {
    let val = event?.target?.value ?? '';
    val = val.replace(/\D/g, '');
    if (val === '') {
        editQuantities.value[idChiTietSanPham] = '';
        return;
    }
    const num = Number.parseInt(val, 10);
    editQuantities.value[idChiTietSanPham] = num > 0 ? num : 1;
};

const handleQuantityBlur = (idChiTietSanPham) => {
    const current = editQuantities.value[idChiTietSanPham];
    if (!current || Number.parseInt(current, 10) < 1) {
        editQuantities.value[idChiTietSanPham] = 1;
    } else {
        editQuantities.value[idChiTietSanPham] = Number.parseInt(current, 10);
    }
};

const handleSaveItems = async () => {
    const items = Object.entries(editQuantities.value).map(([idChiTietSanPham, soLuong]) => ({
        idChiTietSanPham,
        soLuong
    }));
    if (!items.length || items.some((i) => !i.soLuong || i.soLuong < 1)) {
        toastStore.warning('Đơn hàng phải còn ít nhất 1 sản phẩm với số lượng tối thiểu là 1');
        return;
    }
    itemsLoading.value = true;
    try {
        await dichVuDatHang.capNhatSanPham(route.params.id, items);
        editingItems.value = false;
        toastStore.success('Cập nhật sản phẩm thành công');
        await fetchOrder();
    } catch (error) {
        console.error('Error updating items:', error);
        toastStore.error(error.response?.data?.message || 'Cập nhật sản phẩm thất bại');
    } finally {
        itemsLoading.value = false;
    }
};

const handleCancel = async () => {
    cancelLoading.value = true;
    try {
        await dichVuDatHang.huyDonHang(route.params.id);
        showCancelDialog.value = false;
        toastStore.success('Đã hủy đơn hàng thành công');
        await fetchOrder();
    } catch (error) {
        console.error('Error cancelling order:', error);
        toastStore.error(error.response?.data?.message || 'Hủy đơn hàng thất bại');
    } finally {
        cancelLoading.value = false;
    }
};

import { useCartStore } from '@/stores/cartStore';
const cartStore = useCartStore();
const reorderLoading = ref(false);

const handleClientReorder = async () => {
    if (!order.value?.items?.length) return;
    reorderLoading.value = true;
    try {
        for (const item of order.value.items) {
            if (item.idChiTietSanPham) {
                await cartStore.addToCart(item.idChiTietSanPham, item.soLuong || 1);
            }
        }
        router.push('/checkout');
    } catch (e) {
        console.error('Lỗi khi đặt lại đơn hàng:', e);
        router.push('/cart');
    } finally {
        reorderLoading.value = false;
    }
};

onMounted(async () => {
    await fetchOrder();
    await handleVnPayReturn();
});
</script>

<template>
    <div class="order-detail-page sw-page min-vh-100 pb-12 bg-white">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <StorePageHeader
            :kicker="t('storeOrders.detailKicker')"
            :title="order?.maHoaDon ? t('storeOrders.detailOrderTitle', { code: order.maHoaDon }) : t('storeOrders.detailTitle')"
            :subtitle="
                order?.ngayTao ? t('storeOrders.placedAt', { time: formatDateFull(order.ngayTao) }) : t('storeOrders.detailDefaultSubtitle')
            "
            :breadcrumbs="[{ label: t('storeOrders.title'), to: '/my-orders' }, { label: order?.maHoaDon || t('storeOrders.detailTitle') }]"
        >
            <template #right>
                <div class="d-flex align-center flex-wrap ga-2">
                    <v-chip v-if="order" color="#4a7c59" variant="flat" size="default" rounded="0" class="font-weight-bold px-4 text-white">
                        <v-icon :icon="statusIcon(order.trangThai)" class="mr-2" size="18"></v-icon>
                        {{ statusLabel(order.trangThai) }}
                    </v-chip>
                    <v-btn variant="outlined" rounded="0" class="sw-btn sw-btn--outline text-none" @click="router.push('/my-orders')">
                        <v-icon class="mr-1" size="18">mdi-arrow-left</v-icon>
                        {{ t('storeOrders.backToOrders') }}
                    </v-btn>
                </div>
            </template>
        </StorePageHeader>

        <v-container class="py-8" style="max-width: 1400px">
            <div v-if="loading" class="text-center py-16">
                <v-progress-circular indeterminate color="#4a7c59" size="48" width="4"></v-progress-circular>
                <p class="text-body-2 mt-4" style="color: var(--sw-muted)">{{ t('storeOrders.loadingOrderDetail') }}</p>
            </div>

            <div v-else-if="order">
                <!-- Order Meta Sub-bar -->
                <div
                    class="order-header mb-8 pb-5 d-flex align-center justify-space-between flex-wrap ga-4"
                    style="border-bottom: 1px solid var(--sw-border)"
                >
                    <div class="d-flex align-center flex-wrap ga-6">
                        <div class="d-flex align-center">
                            <v-icon size="16" class="mr-2" color="#4a7c59">mdi-calendar-clock</v-icon>
                            <span class="text-body-2" style="color: var(--sw-ink-2)">{{ t('storeOrders.placedAt', { time: formatDateFull(order.ngayTao) }) }}</span>
                        </div>
                        <div v-if="order.ngayDuKienNhan" class="d-flex align-center">
                            <v-icon size="16" class="mr-2" color="#4a7c59">mdi-truck-fast-outline</v-icon>
                            <span class="text-body-2 font-weight-medium" style="color: var(--sw-title)"
                                >{{ t('storeOrders.estimatedDelivery', { date: formatDate(order.ngayDuKienNhan) }) }}</span
                            >
                        </div>
                    </div>
                    <div v-if="order.trangThai === 'HOAN_THANH'" class="d-flex flex-wrap ga-2">
                        <v-btn
                            color="#4a7c59"
                            variant="flat"
                            size="small"
                            rounded="0"
                            class="font-weight-bold text-none text-white"
                            @click="openReviewModal"
                        >
                            <v-icon size="16" class="mr-1">mdi-star-outline</v-icon>
                            {{ t('storeOrders.reviewProductBtn') }}
                        </v-btn>
                        <v-btn
                            color="#3a3835"
                            variant="outlined"
                            size="small"
                            rounded="0"
                            class="font-weight-bold text-none"
                            @click="openRmaDialog"
                        >
                            <v-icon size="16" class="mr-1">mdi-swap-horizontal</v-icon>
                            {{ t('storeOrders.requestRmaBtn') }}
                        </v-btn>
                    </div>
                </div>

                <!-- Horizontal Progress Stepper -->
                <div v-if="!isCancelled && currentStepIndex >= 0" class="progress-stepper section-block mb-8">
                    <div class="stepper-track">
                        <template v-for="(step, i) in timelineSteps" :key="step">
                            <div class="stepper-step" :class="{ 'is-done': i <= currentStepIndex, 'is-current': i === currentStepIndex }">
                                <div class="stepper-circle">
                                    <v-icon size="18" :color="i <= currentStepIndex ? 'white' : '#94a3b8'">{{ statusIcon(step) }}</v-icon>
                                </div>
                                <span class="stepper-label">{{ statusLabel(step) }}</span>
                            </div>
                            <div
                                v-if="i < timelineSteps.length - 1"
                                class="stepper-line"
                                :class="{ 'is-done': i < currentStepIndex }"
                            ></div>
                        </template>
                    </div>
                </div>
                <!-- Trạng thái bất thường (Hủy / Hoàn) -->
                <div
                    v-else-if="isCancelled"
                    class="cancelled-banner section-block mb-8 d-flex align-center justify-space-between flex-wrap ga-3"
                >
                    <div class="d-flex align-center">
                        <v-icon size="22" class="mr-3" color="#991b1b">{{ statusIcon(order.trangThai) }}</v-icon>
                        <span>{{ t('storeOrders.orderStatusPrefix', { status: statusLabel(order.trangThai).toLowerCase() }) }}</span>
                    </div>
                    <v-btn
                        v-if="order.trangThai === ORDER_STATUS.DA_HUY"
                        variant="flat"
                        size="small"
                        rounded="0"
                        color="#4a7c59"
                        class="text-none font-weight-bold text-white"
                        :loading="reorderLoading"
                        @click="handleClientReorder"
                    >
                        <v-icon size="16" class="mr-1">mdi-refresh</v-icon>
                        {{ t('storeOrders.reorderBtn') }}
                    </v-btn>
                </div>
                <!-- Trạng thái giao thất bại / khách không nhận -->
                <div
                    v-else-if="order.trangThai === ORDER_STATUS.GIAO_THAT_BAI || order.trangThai === ORDER_STATUS.KHACH_KHONG_NHAN"
                    class="cancelled-banner section-block mb-8 d-flex align-center justify-space-between flex-wrap ga-3"
                    style="background: #fffbeb; border: 1px solid #fde68a"
                >
                    <div class="d-flex align-center">
                        <v-icon size="22" class="mr-3" color="#d97706">{{ statusIcon(order.trangThai) }}</v-icon>
                        <span style="color: #b45309; font-weight: 600">{{ t('storeOrders.orderStatusColon', { status: statusLabel(order.trangThai) }) }}</span>
                    </div>
                    <span class="text-caption text-amber-800 font-weight-medium"
                        >{{ t('storeOrders.carrierRetryHint') }}</span
                    >
                </div>

                <v-row class="content-grid">
                    <!-- Left Column -->
                    <v-col cols="12" lg="8" md="7" class="d-flex flex-column ga-6">
                        <!-- Products -->
                        <div class="section-block pa-6">
                            <div class="d-flex align-center justify-space-between mb-6">
                                <div class="d-flex align-center">
                                    <div class="card-icon mr-4 sw-icon-box">
                                        <v-icon color="#4a7c59" size="22">mdi-package-variant</v-icon>
                                    </div>
                                    <div>
                                        <h3 class="text-subtitle-1 font-weight-bold mb-0" style="color: var(--sw-title)">
                                            {{ t('storeOrders.orderedProductsTitle') }}
                                        </h3>
                                        <p class="text-caption mb-0" style="color: var(--sw-muted)">
                                            {{ t('storeOrders.productsCountLabel', { count: order.items?.length || 0 }) }}
                                        </p>
                                    </div>
                                </div>
                                <div v-if="order.choPhepSuaSanPham">
                                    <v-btn
                                        v-if="!editingItems"
                                        variant="tonal"
                                        size="small"
                                        rounded="0"
                                        class="text-none font-weight-bold"
                                        style="color: var(--sw-accent); background: var(--sw-accent-soft)"
                                        @click="startEditItems"
                                    >
                                        <v-icon size="16" class="mr-1">mdi-pencil</v-icon>{{ t('storeOrders.editQtyBtn') }}
                                    </v-btn>
                                    <template v-else>
                                        <v-btn
                                            variant="text"
                                            size="small"
                                            rounded="0"
                                            class="text-none font-weight-bold mr-1"
                                            :disabled="itemsLoading"
                                            style="color: var(--sw-ink-2)"
                                            @click="cancelEditItems"
                                            >{{ t('storeOrders.cancelBtn') }}</v-btn
                                        >
                                        <v-btn
                                            variant="flat"
                                            size="small"
                                            rounded="0"
                                            color="#4a7c59"
                                            class="text-none font-weight-bold text-white"
                                            :loading="itemsLoading"
                                            @click="handleSaveItems"
                                        >
                                            <v-icon size="16" class="mr-1" color="white">mdi-content-save</v-icon>
                                            <span class="text-white">{{ t('storeOrders.saveBtn') }}</span>
                                        </v-btn>
                                    </template>
                                </div>
                            </div>
                            <div
                                v-for="(item, i) in order.items"
                                :key="i"
                                class="detail-product d-flex align-center ga-4 py-4"
                                :class="{ 'border-top': i > 0 }"
                            >
                                <div
                                    class="detail-thumb-wrapper overflow-hidden"
                                    style="width: 76px; height: 76px; border: 1px solid var(--sw-border); border-radius: 2px"
                                >
                                    <SafeProductImage
                                        :src="item.hinhAnh"
                                        :fallbackSrc="DEFAULT_SHOE_IMAGE"
                                        :alt="item.tenSanPham"
                                        :iconSize="32"
                                    />
                                </div>
                                <div class="flex-grow-1 min-w-0">
                                    <p class="text-body-1 font-weight-bold mb-1 text-truncate" style="color: var(--sw-title)">
                                        {{ item.tenSanPham }}
                                    </p>
                                    <div class="d-flex align-center flex-wrap ga-2">
                                        <v-chip
                                            size="x-small"
                                            variant="tonal"
                                            rounded="0"
                                            class="font-weight-medium"
                                            style="color: var(--sw-title); background: var(--sw-surface)"
                                        >
                                            <v-icon size="12" class="mr-1" color="#4a7c59">mdi-palette</v-icon>{{ item.tenMauSac }}
                                        </v-chip>
                                        <v-chip
                                            size="x-small"
                                            variant="tonal"
                                            rounded="0"
                                            class="font-weight-medium"
                                            style="color: var(--sw-title); background: var(--sw-surface)"
                                        >
                                            <v-icon size="12" class="mr-1" color="#4a7c59">mdi-ruler</v-icon>{{ item.tenKichThuoc }}
                                        </v-chip>
                                        <div v-if="editingItems" class="qty-stepper d-flex align-center">
                                            <v-btn
                                                icon
                                                size="x-small"
                                                variant="tonal"
                                                rounded="0"
                                                :disabled="(parseInt(editQuantities[item.idChiTietSanPham], 10) || 1) <= 1"
                                                style="color: var(--sw-accent); background: var(--sw-accent-soft)"
                                                @click="changeQty(item.idChiTietSanPham, -1)"
                                            >
                                                <v-icon size="16">mdi-minus</v-icon>
                                            </v-btn>
                                            <input
                                                type="text"
                                                inputmode="numeric"
                                                pattern="[0-9]*"
                                                aria-label="Số lượng sản phẩm"
                                                class="qty-input font-weight-bold mx-1"
                                                :value="editQuantities[item.idChiTietSanPham]"
                                                @input="handleQuantityInput(item.idChiTietSanPham, $event)"
                                                @blur="handleQuantityBlur(item.idChiTietSanPham)"
                                                style="
                                                    width: 48px;
                                                    height: 28px;
                                                    border: 1px solid var(--sw-border-strong);
                                                    border-radius: 2px;
                                                    text-align: center;
                                                    font-size: 13px;
                                                    font-weight: 700;
                                                    color: var(--sw-title);
                                                    outline: none;
                                                    background: #ffffff;
                                                "
                                            />
                                            <v-btn
                                                icon
                                                size="x-small"
                                                variant="tonal"
                                                rounded="0"
                                                style="color: var(--sw-accent); background: var(--sw-accent-soft)"
                                                @click="changeQty(item.idChiTietSanPham, 1)"
                                            >
                                                <v-icon size="16">mdi-plus</v-icon>
                                            </v-btn>
                                        </div>
                                        <span v-else class="text-caption" style="color: var(--sw-muted)">x{{ item.soLuong }}</span>
                                    </div>
                                    <div class="d-flex align-center ga-2 mt-1">
                                        <p class="text-caption mb-0" style="color: var(--sw-muted)">
                                            {{ formatPrice(item.donGia) }} / {{ t('storeOrders.perUnitLabel') }}
                                        </p>
                                        <v-chip
                                            v-if="item.phanTramGiam && item.phanTramGiam > 0"
                                            size="x-small"
                                            color="#4a7c59"
                                            variant="flat"
                                            rounded="0"
                                            class="font-weight-bold px-1 text-white"
                                            style="height: 16px; font-size: 10px"
                                            >-{{ item.phanTramGiam }}%</v-chip
                                        >
                                    </div>
                                    <div
                                        v-if="isPriceChanged(item)"
                                        class="price-change-note d-flex align-center ga-2 mt-1 pa-2"
                                        style="background: var(--sw-accent-soft); border: 1px dashed var(--sw-accent); border-radius: 2px"
                                    >
                                        <v-icon size="14" color="#4a7c59">mdi-alert-outline</v-icon>
                                        <span class="text-caption" style="color: var(--sw-accent)">
                                            {{ t('storeOrders.priceChangedLabel') }} <s>{{ formatPrice(item.donGia) }}</s> → <b>{{ formatPrice(item.giaHienTai) }}</b>
                                        </span>
                                    </div>
                                </div>
                                <span class="text-body-1 font-weight-bold text-right flex-shrink-0" style="color: var(--sw-title)">{{
                                    formatPrice(item.thanhTien)
                                }}</span>
                            </div>
                        </div>

                        <!-- Status Timeline -->
                        <div v-if="uniqueOrderStatusHistories.length" class="section-block pa-6">
                            <div class="d-flex align-center justify-space-between mb-4">
                                <div class="d-flex align-center">
                                    <div class="card-icon mr-4 sw-icon-box">
                                        <v-icon color="#4a7c59" size="22">mdi-timeline-clock-outline</v-icon>
                                    </div>
                                    <div>
                                        <h3 class="text-subtitle-1 font-weight-bold mb-0" style="color: var(--sw-title)">
                                            {{ t('storeOrders.historyTitle') }}
                                        </h3>
                                        <p class="text-caption mb-0" style="color: var(--sw-muted)">
                                            {{ t('storeOrders.historyCountDesc', { count: uniqueOrderStatusHistories.length }) }}
                                        </p>
                                    </div>
                                </div>
                            </div>
                            <div class="timeline-scroll-container">
                                <v-timeline density="compact" side="end" class="timeline-modern">
                                    <v-timeline-item
                                        v-for="(ls, i) in uniqueOrderStatusHistories"
                                        :key="i"
                                        size="small"
                                        dot-color="#4a7c59"
                                        :icon="statusIcon(ls.trangThai)"
                                        icon-color="white"
                                        class="timeline-item-custom"
                                    >
                                        <div>
                                            <p class="text-body-2 font-weight-bold mb-0" style="color: var(--sw-title)">
                                                {{ statusLabel(ls.trangThai) }}
                                            </p>
                                            <p class="text-caption mb-1 d-flex align-center" style="color: var(--sw-muted)">
                                                <v-icon size="12" class="mr-1">mdi-clock-outline</v-icon>
                                                {{ formatDateFull(ls.thoiGian) }}
                                            </p>
                                            <p
                                                v-if="ls.ghiChu"
                                                class="text-caption mb-0 pa-3 mt-1"
                                                style="
                                                    background: var(--sw-surface);
                                                    border-left: 2px solid var(--sw-accent);
                                                    color: var(--sw-ink-2);
                                                "
                                            >
                                                <v-icon size="12" class="mr-1">mdi-comment-text-outline</v-icon>
                                                {{ formatStatusNote(ls.ghiChu) }}
                                            </p>
                                        </div>
                                    </v-timeline-item>
                                </v-timeline>
                            </div>
                        </div>
                    </v-col>

                    <!-- Right Column -->
                    <v-col cols="12" lg="4" md="5" class="d-flex flex-column ga-6">
                        <!-- Shipping Info -->
                        <div class="section-block pa-6">
                            <div class="d-flex align-center justify-space-between mb-6">
                                <div class="d-flex align-center">
                                    <div class="card-icon mr-4 sw-icon-box">
                                        <v-icon color="#4a7c59" size="22">mdi-truck-outline</v-icon>
                                    </div>
                                    <h3 class="text-subtitle-1 font-weight-bold mb-0" style="color: var(--sw-title)">
                                        {{ t('storeOrders.shippingInfoTitle') }}
                                    </h3>
                                </div>
                                <v-btn
                                    v-if="order.choPhepSuaThongTin"
                                    variant="tonal"
                                    size="small"
                                    rounded="0"
                                    class="text-none font-weight-bold"
                                    style="color: var(--sw-accent); background: var(--sw-accent-soft)"
                                    @click="openEditDialog"
                                >
                                    <v-icon size="16" class="mr-1">mdi-pencil</v-icon>{{ t('storeOrders.editBtn') }}
                                </v-btn>
                                <v-chip
                                    v-else-if="order.daSuaThongTin"
                                    size="x-small"
                                    color="grey"
                                    variant="tonal"
                                    rounded="0"
                                    class="font-weight-bold"
                                >
                                    {{ t('storeOrders.editedOnceBadge') }}
                                </v-chip>
                            </div>
                            <div class="shipping-details">
                                <div class="shipping-row">
                                    <div class="shipping-label text-caption mb-1" style="color: var(--sw-muted)">
                                        <v-icon size="14" class="mr-1">mdi-account-outline</v-icon>{{ t('storeOrders.recipientLabel') }}
                                    </div>
                                    <p class="text-body-2 font-weight-bold mb-0" style="color: var(--sw-title)">{{ order.tenNguoiNhan }}</p>
                                </div>
                                <div class="shipping-row">
                                    <div class="shipping-label text-caption mb-1" style="color: var(--sw-muted)">
                                        <v-icon size="14" class="mr-1">mdi-phone-outline</v-icon>{{ t('storeOrders.phoneLabel') }}
                                    </div>
                                    <p class="text-body-2 font-weight-bold mb-0" style="color: var(--sw-title)">
                                        {{ order.soDienThoaiNguoiNhan }}
                                    </p>
                                </div>
                                <div class="shipping-row">
                                    <div class="shipping-label text-caption mb-1" style="color: var(--sw-muted)">
                                        <v-icon size="14" class="mr-1">mdi-map-marker-outline</v-icon>{{ t('storeOrders.addressLabel') }}
                                    </div>
                                    <p class="text-body-2 font-weight-medium mb-0" style="color: var(--sw-ink-2)">
                                        {{ order.diaChiNguoiNhan }}
                                    </p>
                                </div>
                                <div v-if="order.ngayDuKienNhan" class="shipping-row">
                                    <div class="shipping-label text-caption mb-1" style="color: var(--sw-muted)">
                                        <v-icon size="14" class="mr-1">mdi-calendar-check-outline</v-icon>{{ t('storeOrders.estimatedArrivalLabel') }}
                                    </div>
                                    <p class="text-body-2 font-weight-bold mb-0" style="color: var(--sw-accent)">
                                        {{ formatDateFull(order.ngayDuKienNhan) }}
                                    </p>
                                </div>
                            </div>
                        </div>

                        <!-- Payment Summary -->
                        <div class="section-block pa-6">
                            <div class="d-flex align-center mb-6">
                                <div class="card-icon mr-4 sw-icon-box">
                                    <v-icon color="#4a7c59" size="22">mdi-receipt-text-outline</v-icon>
                                </div>
                                <h3 class="text-subtitle-1 font-weight-bold mb-0" style="color: var(--sw-title)">{{ t('storeOrders.paymentSummaryTitle') }}</h3>
                            </div>
                            <div class="payment-details pa-4" style="background: var(--sw-surface); border: 1px solid var(--sw-border)">
                                <div class="d-flex justify-space-between mb-3">
                                    <span class="text-body-2" style="color: var(--sw-ink-2)">{{ t('storeOrders.subtotalLabel') }}</span>
                                    <span class="text-body-2 font-weight-medium" style="color: var(--sw-title)">{{
                                        formatPrice(order.tongTien)
                                    }}</span>
                                </div>
                                <div class="d-flex justify-space-between mb-3">
                                    <span class="text-body-2" style="color: var(--sw-ink-2)">{{ t('storeOrders.shippingFeeLabel') }}</span>
                                    <span
                                        class="text-body-2 font-weight-medium"
                                        :style="
                                            !order.phiVanChuyen || order.phiVanChuyen == 0
                                                ? 'color: var(--sw-accent)'
                                                : 'color: var(--sw-title)'
                                        "
                                    >
                                        <v-icon v-if="!order.phiVanChuyen || order.phiVanChuyen == 0" size="14" color="#4a7c59" class="mr-1"
                                            >mdi-check-circle</v-icon
                                        >
                                        {{ !order.phiVanChuyen || order.phiVanChuyen == 0 ? t('storeOrders.freeLabel') : formatPrice(order.phiVanChuyen) }}
                                    </span>
                                </div>
                                <div v-if="order.tienGiam > 0" class="d-flex justify-space-between mb-3">
                                    <span class="text-body-2" style="color: var(--sw-accent)">
                                        <v-icon size="14" class="mr-1" color="#4a7c59">mdi-ticket-percent</v-icon>{{ t('storeOrders.discountLabel') }}
                                    </span>
                                    <span class="text-body-2 font-weight-medium" style="color: var(--sw-accent)"
                                        >-{{ formatPrice(order.tienGiam) }}</span
                                    >
                                </div>
                                <hr style="border: none; border-top: 1px solid var(--sw-border); margin: 12px 0" />
                                <div class="d-flex justify-space-between align-center mb-2">
                                    <span class="text-body-1 font-weight-bold" style="color: var(--sw-title)">{{ t('storeOrders.grandTotalLabel') }}</span>
                                    <span class="text-h6 font-weight-bold" style="color: var(--sw-accent)">{{
                                        formatPrice(order.tongTienSauGiam)
                                    }}</span>
                                </div>
                                <div class="d-flex align-center flex-wrap ga-2 mt-3">
                                    <v-chip
                                        variant="tonal"
                                        size="small"
                                        rounded="0"
                                        class="font-weight-bold"
                                        style="color: var(--sw-title); background: #ffffff; border: 1px solid var(--sw-border)"
                                    >
                                        <v-icon size="14" class="mr-1" color="#4a7c59">mdi-credit-card-outline</v-icon>
                                        {{ formatPaymentMethod(order.phuongThucThanhToan) }}
                                    </v-chip>
                                    <v-chip
                                        v-if="order.maVoucher"
                                        variant="tonal"
                                        size="small"
                                        rounded="0"
                                        class="font-weight-bold"
                                        style="color: var(--sw-accent); background: var(--sw-accent-soft)"
                                    >
                                        <v-icon size="14" class="mr-1">mdi-ticket-percent</v-icon>
                                        {{ order.maVoucher }}
                                    </v-chip>
                                </div>
                                <div
                                    v-if="order.tienHoanTraTruoc"
                                    class="pa-3 mt-3"
                                    style="background: #ecfdf5; border: 1px solid #a7f3d0; border-radius: 2px"
                                >
                                    <div class="d-flex align-center text-success font-weight-bold text-caption">
                                        <v-icon size="16" class="mr-1" color="success">mdi-cash-refund</v-icon>
                                        {{ t('storeOrders.refundSurplusTitle', { amount: formatPrice(order.tienHoanTraTruoc) }) }}
                                    </div>
                                    <p class="text-caption text-slate-600 mb-0 mt-1">
                                        {{ t('storeOrders.refundSurplusDesc') }}
                                    </p>
                                </div>
                            </div>
                        </div>

                        <!-- Repay VNPay Button -->
                        <div v-if="canRepayOrder" class="section-block pa-6 text-center">
                            <div class="repay-icon-wrapper mx-auto mb-4">
                                <v-icon size="32" color="#4a7c59">mdi-credit-card-sync-outline</v-icon>
                            </div>
                            <h4 class="text-body-1 font-weight-bold mb-2" style="color: var(--sw-title)">{{ t('storeOrders.repayCardTitle') }}</h4>
                            <p class="text-caption mb-4" style="color: var(--sw-ink-2)">
                                {{ t('storeOrders.repayCardDesc') }}
                            </p>
                            <v-btn
                                color="#4a7c59"
                                variant="flat"
                                rounded="0"
                                class="font-weight-bold text-none text-white"
                                block
                                :loading="repayLoading"
                                @click="handleRepay"
                            >
                                <v-icon class="mr-2" size="18">mdi-qrcode-scan</v-icon>
                                {{ t('storeOrders.repayVnPayBtn') }}
                            </v-btn>
                        </div>

                        <!-- Cancel Button -->
                        <div v-if="canCancel" class="section-block pa-6 text-center">
                            <div class="cancel-icon-wrapper mx-auto mb-4">
                                <v-icon size="32" color="#4a7c59">mdi-alert-circle-outline</v-icon>
                            </div>
                            <h4 class="text-body-1 font-weight-bold mb-2" style="color: var(--sw-title)">{{ t('storeOrders.cancelCardTitle') }}</h4>
                            <p class="text-caption mb-4" style="color: var(--sw-ink-2)">
                                {{ t('storeOrders.cancelCardDesc') }}
                            </p>
                            <v-btn
                                style="color: var(--sw-accent); border-color: var(--sw-accent)"
                                variant="outlined"
                                rounded="0"
                                class="font-weight-bold text-none"
                                block
                                @click="showCancelDialog = true"
                            >
                                <v-icon class="mr-2" size="18">mdi-close-circle-outline</v-icon>
                                {{ t('storeOrders.cancelOrderBtn') }}
                            </v-btn>
                        </div>
                    </v-col>
                </v-row>
            </div>
        </v-container>

        <!-- Edit Shipping Info Dialog -->
        <v-dialog v-model="showEditDialog" max-width="520">
            <v-card
                class="pa-6 border"
                elevation="10"
                style="border-radius: 2px !important; border-top: 3px solid #4a7c59 !important; background: #ffffff !important"
            >
                <div class="d-flex align-center justify-space-between mb-5">
                    <div class="d-flex align-center">
                        <div class="card-icon mr-3 sw-icon-box">
                            <v-icon color="#4a7c59" size="22">mdi-truck-outline</v-icon>
                        </div>
                        <h3 class="text-h6 font-weight-bold mb-0" style="color: var(--sw-title)">{{ t('storeOrders.editShippingTitle') }}</h3>
                    </div>
                    <v-btn icon="mdi-close" variant="text" size="small" density="comfortable" @click="showEditDialog = false"></v-btn>
                </div>

                <v-text-field
                    v-model="editForm.tenNguoiNhan"
                    :label="t('storeOrders.recipientNameRequired')"
                    variant="outlined"
                    density="comfortable"
                    bg-color="#f1ede5"
                    color="#4a7c59"
                    class="mb-3"
                    hide-details="auto"
                    prepend-inner-icon="mdi-account-outline"
                    maxlength="100"
                    counter="100"
                    :rules="[
                        (v) => !!v?.trim() || 'Vui lòng nhập tên người nhận',
                        (v) => (v && v.trim().length >= 2) || 'Tên từ 2 đến 100 ký tự'
                    ]"
                />
                <v-text-field
                    v-model="editForm.soDienThoaiNguoiNhan"
                    :label="t('storeOrders.recipientPhoneRequired')"
                    variant="outlined"
                    density="comfortable"
                    bg-color="#f1ede5"
                    color="#4a7c59"
                    class="mb-3"
                    hide-details="auto"
                    prepend-inner-icon="mdi-phone-outline"
                    maxlength="10"
                    counter="10"
                    :rules="[
                        (v) => !!v?.trim() || 'Vui lòng nhập SĐT',
                        (v) => /^0[35789][0-9]{8}$/.test(v?.trim() || '') || 'SĐT 10 số không hợp lệ'
                    ]"
                />
                <v-textarea
                    v-model="editForm.diaChiNguoiNhan"
                    :label="t('storeOrders.shippingAddressRequired')"
                    variant="outlined"
                    density="comfortable"
                    bg-color="#f1ede5"
                    color="#4a7c59"
                    rows="2"
                    auto-grow
                    class="mb-3"
                    hide-details="auto"
                    prepend-inner-icon="mdi-map-marker-outline"
                    maxlength="255"
                    counter="255"
                    :rules="[
                        (v) => !!v?.trim() || 'Vui lòng nhập địa chỉ',
                        (v) => (v && v.trim().length >= 5) || 'Địa chỉ tối thiểu 5 ký tự'
                    ]"
                />
                <v-textarea
                    v-model="editForm.ghiChu"
                    :label="t('storeOrders.shippingNoteOptional')"
                    variant="outlined"
                    density="comfortable"
                    bg-color="#f1ede5"
                    color="#4a7c59"
                    rows="2"
                    auto-grow
                    class="mb-2"
                    hide-details="auto"
                    prepend-inner-icon="mdi-note-text-outline"
                    maxlength="500"
                    counter="500"
                />

                <v-alert
                    v-if="!order?.laTienMat"
                    type="info"
                    variant="tonal"
                    density="compact"
                    class="mb-4 text-caption"
                    icon="mdi-information-outline"
                >
                    {{ t('storeOrders.shippingFeeUnchangedNote') }}
                </v-alert>

                <div class="d-flex ga-3 mt-2">
                    <v-btn
                        variant="outlined"
                        rounded="0"
                        class="font-weight-bold text-none flex-grow-1"
                        style="color: var(--sw-ink-2); border-color: var(--sw-border-strong)"
                        :disabled="editLoading"
                        @click="showEditDialog = false"
                    >
                        {{ t('storeOrders.cancelBtn') }}
                    </v-btn>
                    <v-btn
                        rounded="0"
                        color="#4a7c59"
                        variant="flat"
                        class="font-weight-bold text-none flex-grow-1 text-white"
                        :loading="editLoading"
                        @click="handleSaveShipping"
                    >
                        <span class="text-white font-weight-bold">{{ t('storeOrders.saveChangesBtn') }}</span>
                    </v-btn>
                </div>
            </v-card>
        </v-dialog>

        <!-- Cancel Dialog -->
        <v-dialog v-model="showCancelDialog" max-width="440">
            <v-card
                class="pa-6 border"
                elevation="10"
                style="border-radius: 2px !important; border-top: 3px solid #4a7c59 !important; background: #ffffff !important"
            >
                <div class="text-center mb-6">
                    <div class="cancel-dialog-icon mx-auto mb-4">
                        <v-icon size="40" color="#4a7c59">mdi-alert-circle-outline</v-icon>
                    </div>
                    <h3 class="text-h6 font-weight-bold mb-2" style="color: var(--sw-title)">{{ t('storeOrders.cancelDialogTitle') }}</h3>
                    <p class="text-body-2" style="color: var(--sw-ink-2)">
                        {{ t('storeOrders.cancelDialogConfirmText', { code: order?.maHoaDon || '' }) }}
                    </p>
                </div>
                <div class="d-flex ga-3">
                    <v-btn
                        variant="outlined"
                        rounded="0"
                        class="font-weight-bold text-none flex-grow-1"
                        style="color: var(--sw-ink-2); border-color: var(--sw-border-strong)"
                        @click="showCancelDialog = false"
                    >
                        {{ t('storeOrders.keepOrderBtn') }}
                    </v-btn>
                    <v-btn
                        rounded="0"
                        color="#4a7c59"
                        variant="flat"
                        class="font-weight-bold text-none flex-grow-1 text-white"
                        :loading="cancelLoading"
                        @click="handleCancel"
                    >
                        <span class="text-white font-weight-bold">{{ t('storeOrders.confirmCancelBtn') }}</span>
                    </v-btn>
                </div>
            </v-card>
        </v-dialog>

        <!-- Main Footer -->
        <MainFooter class="mt-12" />

        <CustomerChat />

        <ReviewModal v-model:show="showReviewModal" :order="order" @review-success="handleReviewSuccess" />

        <!-- RMA Return / Size Exchange Dialog -->
        <v-dialog v-model="showRmaDialog" max-width="520">
            <v-card class="pa-6" style="border-radius: 2px; border: 1px solid var(--sw-border)">
                <div class="d-flex justify-space-between align-center mb-4">
                    <h3 class="text-h6 font-weight-bold">{{ t('storeOrders.rmaModalTitle') }}</h3>
                    <v-btn icon="mdi-close" variant="text" size="small" @click="showRmaDialog = false" />
                </div>
                <v-radio-group v-model="rmaForm.loaiYeuCau" inline color="#4a7c59" class="mb-2">
                    <v-radio :label="t('storeOrders.rmaTypeExchange')" value="DOI_SIZE" />
                    <v-radio :label="t('storeOrders.rmaTypeReturn')" value="TRA_HANG" />
                </v-radio-group>
                <v-select
                    v-if="rmaForm.loaiYeuCau === 'DOI_SIZE' && (order?.items?.length || 0) > 0"
                    v-model="rmaForm.idChiTietSanPham"
                    :items="
                        (order?.items || []).map((it) => ({
                            title: `${it.tenSanPham} (${it.tenMauSac || ''} · ${it.tenKichThuoc || ''})`,
                            value: it.idChiTietSanPham
                        }))
                    "
                    :label="t('storeOrders.rmaSelectProduct')"
                    variant="outlined"
                    density="comfortable"
                    color="#4a7c59"
                    class="mb-3"
                />
                <v-text-field
                    v-if="rmaForm.loaiYeuCau === 'DOI_SIZE'"
                    v-model="rmaForm.sizeMongMuon"
                    :label="t('storeOrders.rmaDesiredSize')"
                    variant="outlined"
                    density="comfortable"
                    color="#4a7c59"
                    class="mb-3"
                />
                <v-text-field
                    v-model.number="rmaForm.soLuong"
                    type="number"
                    min="1"
                    :label="t('storeOrders.rmaQtyLabel')"
                    variant="outlined"
                    density="comfortable"
                    color="#4a7c59"
                    class="mb-3"
                />
                <v-textarea
                    v-model="rmaForm.lyDo"
                    :label="t('storeOrders.rmaReasonLabel')"
                    :placeholder="t('storeOrders.rmaReasonPlaceholder')"
                    variant="outlined"
                    rows="3"
                    color="#4a7c59"
                />
                <div class="d-flex justify-end ga-2 mt-4">
                    <v-btn variant="text" class="text-none" @click="showRmaDialog = false">{{ t('storeOrders.cancelBtn') }}</v-btn>
                    <v-btn
                        color="#4a7c59"
                        variant="flat"
                        rounded="0"
                        class="text-none text-white font-weight-bold px-5"
                        :loading="rmaSubmitting"
                        @click="submitRmaRequest"
                    >
                        {{ t('storeOrders.rmaSubmitBtn') }}
                    </v-btn>
                </div>
            </v-card>
        </v-dialog>
    </div>
</template>

<style scoped>
.order-detail-page {
    min-height: 100vh;
}

.section-block {
    background: #fff;
    border-radius: 2px;
    border: 1px solid var(--sw-border);
}

.sw-icon-box,
.card-icon {
    width: 42px;
    height: 42px;
    background: var(--sw-accent-soft);
    border: 1px solid var(--sw-accent-border);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
}

.progress-stepper {
    padding: 24px 28px;
}

.stepper-track {
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.stepper-step {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    min-width: 84px;
}

.stepper-circle {
    width: 40px;
    height: 40px;
    border-radius: 2px;
    border: 1px solid var(--sw-border);
    background: var(--sw-surface);
    display: flex;
    align-items: center;
    justify-content: center;
    transition: all 0.2s ease;
}

.stepper-label {
    font-size: 0.78rem;
    font-weight: 700;
    color: var(--sw-muted);
    text-align: center;
}

.stepper-line {
    flex: 1;
    height: 2px;
    background: var(--sw-border);
    margin: 0 8px 24px;
}

.stepper-step.is-done .stepper-circle {
    background: var(--sw-accent);
    border-color: var(--sw-accent);
}
.stepper-step.is-current .stepper-circle {
    box-shadow: 0 0 0 4px rgba(74, 124, 89, 0.16);
}
.stepper-step.is-done .stepper-label {
    color: var(--sw-accent);
}
.stepper-line.is-done {
    background: var(--sw-accent);
}
.cancelled-banner {
    display: flex;
    align-items: center;
    padding: 18px 24px;
    font-weight: 700;
    color: #991b1b;
    background: #fef2f2;
    border-color: #fecaca !important;
}

.timeline-modern :deep(.v-timeline-item__body) {
    padding-top: 4px;
}

.timeline-scroll-container {
    max-height: 340px;
    overflow-y: auto;
    overflow-x: hidden;
    padding-right: 6px;

    &::-webkit-scrollbar {
        width: 6px;
    }
    &::-webkit-scrollbar-track {
        background: var(--sw-surface);
        border-radius: 2px;
    }
    &::-webkit-scrollbar-thumb {
        background: var(--sw-border-strong);
        border-radius: 2px;
    }
    &::-webkit-scrollbar-thumb:hover {
        background: var(--sw-muted);
    }
}

.timeline-dot {
    width: 32px;
    height: 32px;
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.shipping-details .shipping-row {
    padding: 10px 12px;
    border-radius: 2px;
    transition: background 0.2s;
    margin-bottom: 4px;
}
.shipping-details .shipping-row:hover {
    background: var(--sw-surface);
}
.shipping-details .shipping-row .shipping-label {
    display: flex;
    align-items: center;
}

.cancel-icon-wrapper,
.repay-icon-wrapper {
    width: 56px;
    height: 56px;
    background: var(--sw-accent-soft);
    border: 1px solid var(--sw-accent-border);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.cancel-dialog-icon {
    width: 64px;
    height: 64px;
    background: var(--sw-accent-soft);
    border: 1px solid var(--sw-accent-border);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.dialog-content {
    border: 1px solid var(--sw-border);
}

.content-grid {
    gap: 0;
}

.gap-6 {
    gap: 24px;
}

.qty-stepper {
    background: var(--sw-surface);
    border: 1px solid var(--sw-border);
    border-radius: 2px;
    padding: 2px 4px;
}

.qty-value {
    min-width: 24px;
    text-align: center;
    font-size: 0.9rem;
}
</style>
