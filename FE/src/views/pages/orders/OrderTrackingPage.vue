<script setup>
import { ref, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import { dichVuDatHang } from '@/services/public/dichVuDatHang';
import { PATH } from '@/router/routePaths';
import { useNotifications } from '@/services/notificationService';
import { useAuthStore } from '@/stores/authStore';

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();
const { addNotification } = useNotifications();

const trackingForm = ref({ maHoaDon: '', soDienThoai: '' });
const trackingLoading = ref(false);

onMounted(() => {
    const code = route.query.code || route.query.maHoaDon;
    const phone = route.query.phone || route.query.sdt;
    if (code) {
        trackingForm.value.maHoaDon = String(code).trim();
    }
    if (phone) {
        trackingForm.value.soDienThoai = String(phone).trim();
    }
    if (code && phone) {
        void handleTrackOrder();
    }
});

const handleTrackOrder = async () => {
    const code = trackingForm.value.maHoaDon ? trackingForm.value.maHoaDon.trim() : '';
    const phone = trackingForm.value.soDienThoai ? trackingForm.value.soDienThoai.trim() : '';

    if (!code || !phone) {
        addNotification({
            title: 'Cảnh báo',
            subtitle: 'Vui lòng nhập đầy đủ Mã đơn hàng và Số điện thoại để tra cứu',
            color: 'warning'
        });
        return;
    }

    trackingLoading.value = true;
    try {
        const res = await dichVuDatHang.traCuuDonHang(code, phone);
        if (res && res.id) {
            const query = {};
            if (res.maHoaDon) query.code = res.maHoaDon;
            if (res.soDienThoaiNguoiNhan) query.phone = res.soDienThoaiNguoiNhan;
            router.push({ path: `/my-orders/${res.id}`, query });
        } else {
            addNotification({
                title: 'Thông báo',
                subtitle: 'Không tìm thấy thông tin đơn hàng phù hợp',
                color: 'error'
            });
        }
    } catch (error) {
        addNotification({
            title: 'Lỗi',
            subtitle: error.response?.data?.message || 'Không tìm thấy đơn hàng hợp lệ',
            color: 'error'
        });
    } finally {
        trackingLoading.value = false;
    }
};
</script>

<template>
    <div class="order-tracking-page sw-page min-vh-100 d-flex flex-column">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <!-- Unified Swiss Editorial Page Header -->
        <StorePageHeader
            kicker="01 // TRA CỨU VẬN ĐƠN"
            title="Tra Cứu Đơn Hàng"
            subtitle="Theo dõi hành trình đơn hàng chính xác bằng mã hóa đơn và số điện thoại nhận hàng."
            :breadcrumbs="[{ label: 'Tra cứu đơn hàng' }]"
        />

        <!-- Tracking Form Box -->
        <v-container style="max-width: 720px" class="py-10 flex-grow-1 position-relative z-index-1">
            <v-card class="pa-8 bg-white tracking-form-card">
                <div
                    v-if="authStore.isLoggedIn"
                    class="d-flex align-center justify-space-between flex-wrap ga-3 pa-4 mb-6 border"
                    style="background: #f1ede5; border-color: #e6e1d8 !important; border-radius: 2px"
                >
                    <div class="d-flex align-center ga-3">
                        <v-icon color="#4a7c59" size="24">mdi-account-check-outline</v-icon>
                        <div>
                            <div class="text-subtitle-2 font-weight-bold" style="color: #3a3835">Bạn đang đăng nhập tài khoản</div>
                            <div class="text-caption text-slate-600">Xem toàn bộ lịch sử đơn hàng đã mua tại Đơn hàng của tôi.</div>
                        </div>
                    </div>
                    <v-btn
                        :to="PATH.ORDERS"
                        variant="flat"
                        style="background: #4a7c59; color: #ffffff !important"
                        class="text-none font-weight-bold"
                    >
                        Đến Đơn hàng của tôi
                    </v-btn>
                </div>

                <div class="text-center mb-6">
                    <p class="text-body-2 text-slate-600">
                        Nhập <strong>Mã đơn hàng</strong> (VD: <span class="sw-mono-num">HD12345</span>) và
                        <strong>Số điện thoại</strong> đã dùng khi đặt hàng.
                    </p>
                </div>

                <v-form @submit.prevent="handleTrackOrder" class="mx-auto" style="max-width: 520px">
                    <div class="mb-4">
                        <label for="tracking-order-code" class="tracking-field-label">MÃ ĐƠN HÀNG</label>
                        <v-text-field
                            id="tracking-order-code"
                            v-model="trackingForm.maHoaDon"
                            placeholder="Nhập mã đơn hàng (VD: HD...)"
                            variant="outlined"
                            density="comfortable"
                            hide-details="auto"
                            prepend-inner-icon="mdi-barcode"
                            maxlength="30"
                            color="primary"
                            bg-color="white"
                        />
                    </div>

                    <div class="mb-6">
                        <label for="tracking-phone" class="tracking-field-label">SỐ ĐIỆN THOẠI NHẬN HÀNG</label>
                        <v-text-field
                            id="tracking-phone"
                            v-model="trackingForm.soDienThoai"
                            placeholder="Nhập số điện thoại (10 chữ số)"
                            variant="outlined"
                            density="comfortable"
                            hide-details="auto"
                            prepend-inner-icon="mdi-phone-outline"
                            maxlength="10"
                            color="primary"
                            bg-color="white"
                            :rules="[(v) => !v || /^0[35789][0-9]{8}$/.test(v.trim()) || 'SĐT 10 số không hợp lệ (VD: 0912345678)']"
                        />
                    </div>

                    <v-btn type="submit" size="x-large" block class="font-weight-bold tracking-submit-btn" :loading="trackingLoading">
                        <v-icon size="20" class="mr-2">mdi-magnify</v-icon>
                        TRA CỨU ĐƠN HÀNG NGAY
                    </v-btn>
                </v-form>

                <div class="text-center mt-8 pt-6 border-t">
                    <p class="text-body-2 text-slate-600 mb-0">
                        Đã có tài khoản?
                        <a :href="PATH.LOGIN" class="font-weight-bold" style="color: #4a7c59">Đăng nhập</a>
                        để xem toàn bộ lịch sử
                        <a :href="PATH.ORDERS" class="font-weight-bold" style="color: #3a3835">Đơn mua của tôi</a>.
                    </p>
                </div>
            </v-card>
        </v-container>

        <CustomerChat />
        <MainFooter />
    </div>
</template>

<style scoped>
.order-tracking-page {
    background: #ffffff;
}

.tracking-form-card {
    border-radius: 2px !important;
    border: 1px solid #e6e1d8 !important;
    border-top: 3px solid #4a7c59 !important;
    box-shadow: none !important;
}

.tracking-field-label {
    display: block;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.1em;
    color: #334155;
    margin-bottom: 8px;
}

.tracking-submit-btn {
    background: #4a7c59 !important;
    color: #ffffff !important;
    border-radius: 2px !important;
    letter-spacing: 0.08em;
    transition: background-color 0.18s ease;
}

.tracking-submit-btn:hover {
    background: #3b6648 !important;
}
</style>
