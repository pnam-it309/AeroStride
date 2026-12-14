<script setup>
import { ref, computed, onMounted } from 'vue';
import MainHeader from '@/components/shared/MainHeader.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import { dichVuVoucher } from '@/services/public/dichVuVoucher';
import { useToastStore } from '@/stores/toastStore';
import { useSeoMeta } from '@/composables/useSeoMeta';

const SNAPSHOT_KEY = 'aerostride-voucher-snapshot';
const toast = useToastStore();
const vouchers = ref([]);
const loading = ref(false);
const changedVoucherIds = ref(new Set());

// Các field dùng để so sánh thay đổi
const COMPARE_FIELDS = ['donHangToiThieu', 'soTienGiam', 'phanTramGiamGia', 'giamToiDa', 'loaiPhieu', 'ngayKetThuc'];

const hasChangedVouchers = computed(() => changedVoucherIds.value.size > 0);

const loadSnapshot = () => {
    try {
        const raw = localStorage.getItem(SNAPSHOT_KEY);
        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
};

const saveSnapshot = (voucherList) => {
    try {
        const snapshot = {};
        voucherList.forEach((v) => {
            snapshot[v.id] = {};
            COMPARE_FIELDS.forEach((f) => {
                snapshot[v.id][f] = v[f];
            });
        });
        localStorage.setItem(SNAPSHOT_KEY, JSON.stringify(snapshot));
    } catch {
        /* ignore quota errors */
    }
};

const detectChanges = (voucherList, snapshot) => {
    const changed = new Set();
    if (!snapshot) return changed; // lần đầu vào — chưa có gì để so sánh
    voucherList.forEach((v) => {
        const prev = snapshot[v.id];
        if (!prev) return; // voucher mới thêm — không coi là "đã thay đổi"
        const isChanged = COMPARE_FIELDS.some((f) => String(v[f] ?? '') !== String(prev[f] ?? ''));
        if (isChanged) changed.add(v.id);
    });
    return changed;
};

const fetchVouchers = async () => {
    loading.value = true;
    try {
        const data = await dichVuVoucher.layDanhSachVoucher();
        const snapshot = loadSnapshot();
        changedVoucherIds.value = detectChanges(data || [], snapshot);
        vouchers.value = data || [];
        // Cập nhật snapshot sau khi detect
        saveSnapshot(vouchers.value);
    } catch (error) {
        console.error('Error fetching vouchers:', error);
        toast.error('Không thể tải danh sách mã giảm giá.');
    } finally {
        loading.value = false;
    }
};

const copyToClipboard = (code) => {
    navigator.clipboard
        .writeText(code)
        .then(() => {
            toast.success(`Đã sao chép mã: ${code}`);
        })
        .catch((err) => {
            console.error('Could not copy text: ', err);
        });
};

const formatPrice = (price) => {
    if (!price) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const formatDate = (timestamp) => {
    if (!timestamp) return 'Không thời hạn';
    return new Date(timestamp).toLocaleDateString('vi-VN');
};

// SEO
const { setSeoMeta } = useSeoMeta();

onMounted(() => {
    void fetchVouchers();
    setSeoMeta({
        title: 'Kho Voucher Ưu Đãi - Mã Giảm Giá Giày',
        description:
            'Săn mã giảm giá cực hời tại AeroStride. Voucher giảm giá giày thể thao chính hãng, cập nhật mới mỗi ngày. Chốt ngay đôi giày ưng ý với giá tốt nhất.',
        url: window.location.origin + '/vouchers'
    });
});
</script>

<template>
    <div class="voucher-listing-page sw-page min-vh-100">
        <MainHeader />

        <div class="sw-header-spacer"></div>

        <!-- Unified Swiss Editorial Page Header -->
        <StorePageHeader
            kicker="01 // KHO MÃ GIẢM GIÁ"
            title="Kho Voucher Ưu Đãi"
            subtitle="Săn mã giảm giá chính hãng được cập nhật liên tục — sao chép và áp dụng trực tiếp tại bước thanh toán."
            :breadcrumbs="[{ label: 'Kho Voucher' }]"
        />

        <v-container class="py-12" style="max-width: 1400px">
            <!-- Banner cảnh báo khi có voucher bị thay đổi -->
            <v-alert
                v-if="hasChangedVouchers && !loading"
                type="warning"
                variant="tonal"
                class="mb-6"
                border="start"
                icon="mdi-bell-alert-outline"
            >
                <strong>Một số phiếu giảm giá vừa được cập nhật điều kiện.</strong>
                Vui lòng kiểm tra lại các mã được đánh dấu
                <span class="font-weight-bold" style="color: #d97706">"Đã cập nhật"</span>
                trước khi sử dụng để tránh nhầm lẫn.
            </v-alert>

            <v-row v-if="loading">
                <v-col v-for="n in 6" :key="n" cols="12" md="6" lg="4">
                    <v-skeleton-loader type="card" height="200"></v-skeleton-loader>
                </v-col>
            </v-row>

            <v-row v-else-if="vouchers.length > 0">
                <v-col v-for="v in vouchers" :key="v.id" cols="12" md="6" lg="4">
                    <div class="voucher-card" :class="{ 'voucher-card--updated': changedVoucherIds.has(v.id) }">
                        <!-- Badge "Đã cập nhật" -->
                        <div v-if="changedVoucherIds.has(v.id)" class="updated-badge">
                            <v-icon size="11" class="mr-1">mdi-refresh</v-icon>
                            Đã cập nhật
                        </div>

                        <div class="voucher-left" :style="{ background: v.phanTramGiamGia ? '#4a7c59' : '#3a3835' }">
                            <span class="voucher-type-code">{{ v.phanTramGiamGia ? 'GIẢM %' : 'GIẢM TIỀN' }}</span>
                            <span class="discount-val">
                                {{ v.phanTramGiamGia ? v.phanTramGiamGia + '%' : formatPrice(v.soTienGiam) }}
                            </span>
                        </div>
                        <div class="voucher-right">
                            <div class="voucher-info">
                                <h3 class="voucher-title">{{ v.ten }}</h3>
                                <p class="min-order">
                                    Đơn tối thiểu: <strong class="sw-mono-num">{{ formatPrice(v.donHangToiThieu) }}</strong>
                                </p>
                                <p class="expiry sw-mono-num">HSD: {{ formatDate(v.ngayKetThuc) }}</p>
                            </div>
                            <div class="voucher-action">
                                <div class="code-box">
                                    <span class="code">{{ v.ma }}</span>
                                    <v-btn
                                        icon="mdi-content-copy"
                                        variant="text"
                                        size="small"
                                        aria-label="Sao chép mã"
                                        @click="copyToClipboard(v.ma)"
                                    ></v-btn>
                                </div>
                                <v-btn color="#4a7c59" block class="mt-2 font-weight-bold text-white" @click="copyToClipboard(v.ma)"
                                    >SAO CHÉP MÃ</v-btn
                                >
                            </div>
                        </div>
                    </div>
                </v-col>
            </v-row>

            <div v-else class="voucher-empty-box text-center py-16">
                <v-icon size="56" color="grey-lighten-1">mdi-ticket-outline</v-icon>
                <p class="text-h6 font-weight-bold mt-4" style="color: var(--sw-title, #3a3835)">
                    Hiện tại chưa có mã giảm giá nào khả dụng.
                </p>
                <v-btn color="#4a7c59" class="mt-6 px-8 text-white font-weight-bold" height="46" to="/shoes">TIẾP TỤC MUA SẮM</v-btn>
            </div>
        </v-container>

        <!-- Main Footer -->
        <MainFooter />

        <CustomerChat />
    </div>
</template>

<style scoped lang="scss">
.voucher-listing-page {
    background: #ffffff;
}

.voucher-card {
    background: #ffffff;
    display: flex;
    min-height: 204px;
    border-radius: 2px;
    border: 1px solid var(--sw-border, #e6e1d8);
    overflow: hidden;
    position: relative;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;

    &:hover {
        transform: translateY(-2px);
        border-color: var(--sw-accent, #4a7c59);
    }
}

.voucher-left {
    width: 126px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: #ffffff;
    padding: 18px 14px;
    flex-shrink: 0;
    border-right: 1px dashed rgba(255, 255, 255, 0.35);

    .voucher-type-code {
        font-family: 'JetBrains Mono', monospace;
        font-size: 10px;
        font-weight: 700;
        letter-spacing: 0.12em;
        opacity: 0.88;
    }

    .discount-val {
        font-family: 'JetBrains Mono', monospace;
        font-variant-numeric: tabular-nums;
        font-size: 1.4rem;
        font-weight: 800;
        text-align: center;
        line-height: 1.1;
    }
}

.voucher-right {
    flex: 1;
    padding: 18px 20px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
}

.voucher-title {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 1rem;
    font-weight: 800;
    color: var(--sw-title, #3a3835);
    margin-bottom: 6px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.min-order,
.expiry {
    font-size: 0.82rem;
    color: #64748b;
    margin-bottom: 3px;
}

.code-box {
    background: var(--sw-surface, #f1ede5);
    border: 1px dashed #cbd5e1;
    border-radius: 2px;
    padding: 2px 10px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;

    .code {
        font-family: 'JetBrains Mono', monospace;
        font-weight: 700;
        font-size: 0.95rem;
        letter-spacing: 0.06em;
        color: var(--sw-title, #3a3835);
    }
}

.voucher-empty-box {
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
}

.min-vh-100 {
    min-height: 100vh;
}

.voucher-card--updated {
    border: 2px solid var(--sw-accent, #4a7c59);
}

.updated-badge {
    position: absolute;
    top: 10px;
    right: 10px;
    z-index: 5;
    background: var(--sw-accent, #4a7c59);
    color: #ffffff;
    font-family: 'JetBrains Mono', monospace;
    font-size: 0.65rem;
    font-weight: 700;
    padding: 3px 8px;
    border-radius: 2px;
    display: flex;
    align-items: center;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    white-space: nowrap;
}
</style>
