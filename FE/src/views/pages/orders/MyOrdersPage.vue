<script setup>
import { ref, computed, onMounted, watch } from 'vue';
import { useRouter } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';

import { dichVuDatHang } from '@/services/public/dichVuDatHang';
import { ORDER_STATUS_LABELS, ORDER_STATUS_COLORS, ORDER_STATUS_ICONS } from '@/constants/hoaDonConstants';
import SafeProductImage from '@/views/modules/san-pham/components/SafeProductImage.vue';
import { useToastStore } from '@/stores/toastStore';
import { useI18n } from '@/i18n';

const router = useRouter();
const toastStore = useToastStore();
const { t, locale } = useI18n();
const loading = ref(true);
const orders = ref([]);
const activeTab = ref('');
const searchKeyword = ref('');
const isLoggedIn = ref(false);
import { PATH } from '@/router/routePaths';

const tabs = computed(() => [
    { label: t('storeOrders.tabAll'), value: '', icon: 'mdi-format-list-bulleted' },
    { label: t('storeOrders.tabPending'), value: 'CHO_XAC_NHAN', icon: 'mdi-progress-clock' },
    { label: t('storeOrders.tabConfirmed'), value: 'XAC_NHAN', icon: 'mdi-check-circle-outline' },
    { label: t('storeOrders.tabDelivering'), value: 'DANG_GIAO', icon: 'mdi-truck-fast-outline' },
    { label: t('storeOrders.tabCompleted'), value: 'HOAN_THANH', icon: 'mdi-checkbox-marked-circle-outline' },
    { label: t('storeOrders.tabCancelled'), value: 'DA_HUY', icon: 'mdi-close-circle-outline' }
]);

const formatPrice = (price) => {
    if (!price) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const formatDate = (timestamp) => {
    if (!timestamp) return '';
    const d = new Date(timestamp);
    return new Intl.DateTimeFormat('vi-VN', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    }).format(d);
};

const formatDateShort = (timestamp) => {
    if (!timestamp) return '';
    const d = new Date(timestamp);
    const now = new Date();
    const diff = now - d;
    const days = Math.floor(diff / (1000 * 60 * 60 * 24));
    if (days === 0) {
        const hours = Math.floor(diff / (1000 * 60 * 60));
        if (hours === 0) return t('storeOrders.justNow');
        return t('storeOrders.hoursAgo', { hours });
    }
    if (days === 1) return t('storeOrders.yesterday');
    return d.toLocaleDateString(locale.value === 'en' ? 'en-US' : 'vi-VN', { day: '2-digit', month: '2-digit' });
};

const statusIcon = (status) => ORDER_STATUS_ICONS[status] || 'mdi-help-circle-outline';
const statusColor = (status) => ORDER_STATUS_COLORS[status] || '#757575';
const statusLabel = (status) => {
    const key = `storeOrders.statusLabels.${status}`;
    const translated = t(key);
    return translated && translated !== key ? translated : ORDER_STATUS_LABELS[status] || status;
};

const stats = ref({ total: 0, completed: 0, cancelled: 0, delivering: 0 });

const fetchOrders = async () => {
    loading.value = true;
    try {
        orders.value = await dichVuDatHang.layDonHangCuaToi(activeTab.value, searchKeyword.value);
    } catch (error) {
        console.error('Error fetching orders:', error);
    } finally {
        loading.value = false;
    }
};

const handleSearch = () => {
    if (isLoggedIn.value) void fetchOrders();
};

const fetchStats = async () => {
    try {
        stats.value = await dichVuDatHang.layThongKeDonHang();
    } catch (error) {
        console.error('Error fetching stats:', error);
    }
};

watch(activeTab, () => {
    if (isLoggedIn.value) void fetchOrders();
});
import { dichVuXacThuc } from '@/services/auth/dichVuXacThuc';
import ReviewModal from '@/components/shared/ReviewModal.vue';

const showReviewModal = ref(false);
const orderToReview = ref(null);
const repayLoadingId = ref(null);

const canRepayOrder = (order) => {
    if (!order || order.laTienMat) return false;
    const payMethod = String(order.phuongThucThanhToan || '')
        .toUpperCase()
        .trim();
    if (payMethod.includes('COD') || payMethod.includes('TIEN_MAT') || payMethod.includes('TIỀN MẶT')) {
        return false;
    }
    if (typeof order.choPhepThanhToanLai === 'boolean') {
        return order.choPhepThanhToanLai;
    }
    const isUnpaid = !order.daThanhToan;
    const isChoXacNhan = order.trangThai === 'CHO_XAC_NHAN' || order.trangThai === 0 || order.trangThai === '0';
    return !order.laTienMat && isUnpaid && isChoXacNhan;
};

const handleRepay = async (order) => {
    repayLoadingId.value = order.id;
    try {
        const returnUrl = `${window.location.origin}/my-orders/${order.id}`;
        const url = await dichVuDatHang.taoUrlThanhToanLai(order.id, returnUrl);
        if (url) {
            window.location.href = url;
        } else {
            toastStore.error(t('storeOrders.repayMissingUrl'));
        }
    } catch (error) {
        console.error('Error creating VNPay URL:', error);
        toastStore.error(error.response?.data?.message || t('storeOrders.repayCreateFailed'));
    } finally {
        repayLoadingId.value = null;
    }
};

const openReviewModal = (order) => {
    orderToReview.value = order;
    showReviewModal.value = true;
};

const handleReviewSuccess = () => {
    void fetchOrders(); // Refresh to update status if needed
};

onMounted(() => {
    isLoggedIn.value = dichVuXacThuc.daDangNhap();
    if (isLoggedIn.value) {
        void fetchOrders();
        void fetchStats();
    } else {
        loading.value = false;
    }
});

const goToDetail = (id) => {
    router.push(`/my-orders/${id}`);
};
</script>

<template>
    <div class="my-orders-page sw-page bg-white min-vh-100">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <!-- Unified Swiss Header -->
        <StorePageHeader
            :kicker="t('storeOrders.kicker')"
            :title="t('storeOrders.title')"
            :subtitle="t('storeOrders.subtitle')"
            :breadcrumbs="[{ label: t('storeOrders.title') }]"
        >
            <template #right>
                <v-btn variant="flat" rounded="0" class="sw-btn sw-btn--primary text-none" @click="router.push('/shoes')">
                    <v-icon class="mr-2" size="18">mdi-shopping-outline</v-icon>
                    {{ t('storeOrders.shopNow') }}
                </v-btn>
            </template>
        </StorePageHeader>

        <!-- Stats (Logged In Only) -->
        <v-container v-if="isLoggedIn" style="max-width: 1120px" class="pt-6 pb-2">
            <v-row class="stats-row">
                <v-col cols="6" sm="3" class="pa-2">
                    <div class="stats-block text-center pa-4">
                        <p class="text-h5 font-weight-bold mb-0 sw-stat-val">{{ stats.total }}</p>
                        <p class="text-caption text-slate-500 mb-0 font-weight-medium">{{ t('storeOrders.totalOrders') }}</p>
                    </div>
                </v-col>
                <v-col cols="6" sm="3" class="pa-2">
                    <div class="stats-block text-center pa-4">
                        <p class="text-h5 font-weight-bold mb-0 sw-stat-val--accent">{{ stats.completed }}</p>
                        <p class="text-caption text-slate-500 mb-0 font-weight-medium">{{ t('storeOrders.completedOrders') }}</p>
                    </div>
                </v-col>
                <v-col cols="6" sm="3" class="pa-2">
                    <div class="stats-block text-center pa-4">
                        <p class="text-h5 font-weight-bold mb-0 sw-stat-val">{{ stats.delivering }}</p>
                        <p class="text-caption text-slate-500 mb-0 font-weight-medium">{{ t('storeOrders.deliveringOrders') }}</p>
                    </div>
                </v-col>
                <v-col cols="6" sm="3" class="pa-2">
                    <div class="stats-block text-center pa-4">
                        <p class="text-h5 font-weight-bold mb-0 sw-stat-val--muted">{{ stats.cancelled }}</p>
                        <p class="text-caption text-slate-500 mb-0 font-weight-medium">{{ t('storeOrders.cancelledOrders') }}</p>
                    </div>
                </v-col>
            </v-row>
        </v-container>

        <!-- Not Logged In CTA (Prompt user to login) -->
        <v-container v-if="!isLoggedIn" style="max-width: 600px" class="py-10 mb-12">
            <v-card class="pa-8 text-center bg-white sw-login-cta" elevation="0">
                <div class="sw-cta-icon mx-auto mb-4">
                    <v-icon size="32" color="#4a7c59">mdi-account-lock-outline</v-icon>
                </div>
                <h2 class="text-h5 font-weight-bold mb-2" style="color: var(--sw-title)">{{ t('storeOrders.loginRequiredTitle') }}</h2>
                <p class="text-body-2 mb-6" style="color: var(--sw-ink-2)">
                    {{ t('storeOrders.loginRequiredDesc') }}
                </p>
                <div class="d-flex ga-3 justify-center flex-wrap">
                    <v-btn :href="PATH.LOGIN" size="large" rounded="0" class="sw-btn sw-btn--primary px-8 text-none">
                        {{ t('storeOrders.loginBtn') }}
                    </v-btn>
                    <v-btn
                        :href="PATH.TRACK_ORDER"
                        variant="outlined"
                        size="large"
                        rounded="0"
                        class="sw-btn sw-btn--outline px-6 text-none"
                    >
                        {{ t('storeOrders.trackGuestBtn') }}
                    </v-btn>
                </div>
            </v-card>
        </v-container>

        <!-- Main Content (Logged In) -->
        <v-container v-if="isLoggedIn" class="py-6" style="max-width: 1120px">
            <!-- Status Tabs and Search -->
            <div class="mb-6 pb-4" style="border-bottom: 1px solid var(--sw-border)">
                <div class="d-flex align-center justify-space-between flex-wrap ga-4">
                    <div class="order-tabs">
                        <v-chip-group v-model="activeTab" mandatory selected-class="active-tab" show-arrows>
                            <v-chip
                                v-for="tab in tabs"
                                :key="tab.value"
                                :value="tab.value"
                                variant="outlined"
                                class="tab-chip font-weight-bold text-none"
                                rounded="0"
                                filter
                            >
                                <v-icon size="16" class="mr-1">{{ tab.icon }}</v-icon>
                                {{ tab.label }}
                            </v-chip>
                        </v-chip-group>
                    </div>
                    <div style="width: 320px; min-width: 250px">
                        <v-text-field
                            v-model="searchKeyword"
                            :label="t('storeOrders.searchPlaceholder')"
                            variant="outlined"
                            density="compact"
                            hide-details="auto"
                            prepend-inner-icon="mdi-magnify"
                            maxlength="100"
                            clearable
                            @click:clear="handleSearch"
                            @keyup.enter="handleSearch"
                        ></v-text-field>
                    </div>
                </div>
            </div>

            <!-- Loading -->
            <div v-if="loading" class="text-center py-16">
                <v-progress-circular indeterminate color="#4a7c59" size="48" width="4"></v-progress-circular>
                <p class="text-body-2 mt-4" style="color: var(--sw-muted)">{{ t('storeOrders.loadingOrders') }}</p>
            </div>

            <!-- Orders List -->
            <div v-else-if="orders.length > 0" class="orders-list custom-scrollbar">
                <div v-for="order in orders" :key="order.id" class="order-row pa-5 mb-5" @click="goToDetail(order.id)">
                    <!-- Header -->
                    <div class="d-flex align-center justify-space-between mb-4">
                        <div class="d-flex align-center">
                            <div class="order-status-dot mr-3" :style="{ background: statusColor(order.trangThai) }"></div>
                            <div>
                                <div class="d-flex align-center ga-2 mb-1">
                                    <span class="text-body-2 font-weight-bold" style="color: var(--sw-title)">{{
                                        order.maHoaDon || t('storeOrders.creatingCode')
                                    }}</span>
                                    <v-chip
                                        :color="statusColor(order.trangThai)"
                                        variant="tonal"
                                        size="x-small"
                                        class="font-weight-bold"
                                        rounded="0"
                                    >
                                        <v-icon size="12" class="mr-1">{{ statusIcon(order.trangThai) }}</v-icon>
                                        {{ statusLabel(order.trangThai) }}
                                    </v-chip>
                                </div>
                                <div class="d-flex align-center text-caption" style="color: var(--sw-muted)">
                                    <v-icon size="12" class="mr-1">mdi-calendar-outline</v-icon>
                                    {{ formatDateShort(order.ngayTao) }}
                                    <span class="mx-1">•</span>
                                    <v-icon size="12" class="mr-1">mdi-shopping-outline</v-icon>
                                    {{ t('storeOrders.itemsCount', { count: order.items?.length || 0 }) }}
                                </div>
                            </div>
                        </div>
                        <v-icon size="20" color="#94a3b8" class="flex-shrink-0">mdi-chevron-right</v-icon>
                    </div>

                    <!-- Products Preview -->
                    <div class="product-preview d-flex ga-3 mb-3">
                        <div
                            v-for="(item, i) in (order.items || []).slice(0, 3)"
                            :key="i"
                            class="preview-thumb-wrapper overflow-hidden position-relative"
                            style="width: 52px; height: 52px"
                        >
                            <SafeProductImage :src="item.hinhAnh" :alt="item.tenSanPham" :iconSize="20" />
                            <span class="preview-overlay" v-if="i === 2 && order.items.length > 3">+{{ order.items.length - 3 }}</span>
                        </div>
                        <div v-if="order.items?.length === 1" class="preview-info d-flex flex-column justify-center">
                            <p class="text-body-2 font-weight-bold mb-0 text-truncate" style="max-width: 240px; color: var(--sw-title)">
                                {{ order.items[0].tenSanPham }}
                            </p>
                            <p class="text-caption mb-0" style="color: var(--sw-muted)">
                                {{ order.items[0].tenMauSac }} / {{ order.items[0].tenKichThuoc }} · x{{ order.items[0].soLuong }}
                            </p>
                        </div>
                    </div>

                    <hr style="border: none; border-top: 1px solid var(--sw-border); margin: 12px 0" />

                    <!-- Footer -->
                    <div class="d-flex align-center justify-space-between mt-3">
                        <div class="d-flex align-center">
                            <v-icon size="14" color="#64748b" class="mr-1">mdi-currency-usd</v-icon>
                            <span class="text-body-2" style="color: var(--sw-ink-2)">{{ t('storeOrders.totalLabel') }}</span>
                        </div>
                        <span class="text-body-1 font-weight-bold" style="color: var(--sw-accent)">{{
                            formatPrice(order.tongTienSauGiam)
                        }}</span>
                    </div>

                    <!-- Actions -->
                    <div class="d-flex justify-end mt-4 ga-2 pt-3" style="border-top: 1px solid var(--sw-border)">
                        <v-btn
                            v-if="canRepayOrder(order)"
                            color="#4a7c59"
                            variant="flat"
                            size="small"
                            rounded="0"
                            class="text-none font-weight-bold px-4 text-white"
                            :loading="repayLoadingId === order.id"
                            @click.stop="handleRepay(order)"
                        >
                            <v-icon size="16" class="mr-1">mdi-credit-card-sync-outline</v-icon>{{ t('storeOrders.repayBtn') }}
                        </v-btn>
                        <v-btn
                            v-if="order.trangThai === 'HOAN_THANH'"
                            color="#4a7c59"
                            variant="outlined"
                            size="small"
                            rounded="0"
                            class="text-none font-weight-bold px-4"
                            @click.stop="openReviewModal(order)"
                        >
                            <v-icon size="16" class="mr-1">mdi-star-outline</v-icon>{{ t('storeOrders.reviewBtn') }}
                        </v-btn>
                        <v-btn
                            :color="canRepayOrder(order) ? '#3a3835' : '#4a7c59'"
                            :variant="canRepayOrder(order) ? 'outlined' : 'flat'"
                            size="small"
                            rounded="0"
                            class="text-none font-weight-bold px-4"
                            :class="{ 'text-white': !canRepayOrder(order) }"
                            @click.stop="goToDetail(order.id)"
                        >
                            {{ t('storeOrders.viewDetailBtn') }}
                        </v-btn>
                    </div>
                </div>
            </div>

            <!-- Empty State -->
            <div v-else class="text-center py-16">
                <div class="pa-12">
                    <div class="empty-icon-large mx-auto mb-6">
                        <v-icon size="52" color="#4a7c59">mdi-package-variant-closed</v-icon>
                    </div>
                    <h3 class="text-h6 font-weight-bold mb-2" style="color: var(--sw-title)">
                        {{ activeTab ? t('storeOrders.emptyTabTitle') : t('storeOrders.emptyAllTitle') }}
                    </h3>
                    <p class="text-body-2 mb-6" style="color: var(--sw-muted)">
                        {{ activeTab ? t('storeOrders.emptyTabDesc') : t('storeOrders.emptyAllDesc') }}
                    </p>
                    <v-btn rounded="0" size="large" class="sw-btn sw-btn--primary px-8 text-none" @click="router.push('/shoes')">
                        <v-icon class="mr-2">mdi-cart-outline</v-icon>
                        {{ t('storeOrders.exploreBtn') }}
                    </v-btn>
                </div>
            </div>
        </v-container>

        <!-- Main Footer -->
        <MainFooter class="mt-12" />

        <CustomerChat />

        <ReviewModal v-model:show="showReviewModal" :order="orderToReview" @review-success="handleReviewSuccess" />
    </div>
</template>

<style scoped>
.my-orders-page {
    min-height: 100vh;
}

.stats-row .stats-block {
    border: 1px solid var(--sw-border);
    background: var(--sw-bg);
    border-radius: 2px;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;
}

.stats-row .stats-block:hover {
    transform: translateY(-2px);
    border-color: var(--sw-accent);
}

.sw-stat-val {
    color: var(--sw-title);
}

.sw-stat-val--accent {
    color: var(--sw-accent);
}

.sw-stat-val--muted {
    color: var(--sw-muted);
}

.sw-login-cta {
    border: 1px solid var(--sw-border);
    border-top: 3px solid var(--sw-accent) !important;
    border-radius: 2px;
}

.sw-cta-icon {
    width: 64px;
    height: 64px;
    background: var(--sw-accent-soft);
    border: 1px solid var(--sw-accent-border);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.order-tabs .tab-chip {
    border-color: var(--sw-border);
    color: var(--sw-ink-2);
    font-size: 0.85rem;
    transition: all 0.2s ease;
    padding: 0 16px;
}
.order-tabs .tab-chip:hover {
    border-color: var(--sw-accent);
    color: var(--sw-accent);
    background: var(--sw-accent-soft);
}

:deep(.active-tab) {
    background: var(--sw-accent) !important;
    color: #fff !important;
    border-color: var(--sw-accent) !important;
}

.order-row {
    border: 1px solid var(--sw-border);
    border-radius: 2px;
    cursor: pointer;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;
    background: var(--sw-bg);
}
.order-row:hover {
    border-color: var(--sw-accent);
    transform: translateY(-2px);
}

.order-status-dot {
    width: 10px;
    height: 10px;
    border-radius: 50%;
    flex-shrink: 0;
}

.product-preview .preview-thumb-wrapper {
    position: relative;
    border: 1px solid var(--sw-border);
    border-radius: 2px;
}
.product-preview .preview-thumb-wrapper .preview-overlay {
    position: absolute;
    inset: 0;
    background: rgba(58, 56, 53, 0.65);
    color: white;
    font-size: 0.75rem;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
}

.thumb-placeholder {
    width: 52px;
    height: 52px;
    background: var(--sw-surface);
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 2px;
}

.preview-info {
    min-width: 0;
}

.empty-icon-large {
    width: 96px;
    height: 96px;
    background: var(--sw-accent-soft);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px dashed var(--sw-accent-border);
}

.orders-list {
    max-height: calc(100vh - 400px);
    min-height: 300px;
    overflow-y: auto;
    padding-right: 8px;
}

.custom-scrollbar::-webkit-scrollbar {
    width: 6px;
}
.custom-scrollbar::-webkit-scrollbar-track {
    background: transparent;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
    background-color: #d1d5db;
    border-radius: 10px;
}
.custom-scrollbar::-webkit-scrollbar-thumb:hover {
    background-color: #9ca3af;
}
</style>
