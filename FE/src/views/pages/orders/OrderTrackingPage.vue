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
import { useI18n } from '@/i18n';

const { t } = useI18n();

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
            title: t('storeTracking.warnTitle'),
            subtitle: t('storeTracking.warnMissingFields'),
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
                title: t('storeTracking.noticeTitle'),
                subtitle: t('storeTracking.notFoundMsg'),
                color: 'error'
            });
        }
    } catch (error) {
        addNotification({
            title: t('storeTracking.errorTitle'),
            subtitle: error.response?.data?.message || t('storeTracking.invalidOrderMsg'),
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
            :kicker="t('storeTracking.kicker')"
            :title="t('storeTracking.title')"
            :subtitle="t('storeTracking.subtitle')"
            :breadcrumbs="[{ label: t('storeTracking.breadcrumb') }]"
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
                            <div class="text-subtitle-2 font-weight-bold" style="color: #3a3835">{{ t('storeTracking.loggedInBannerTitle') }}</div>
                            <div class="text-caption text-slate-600">{{ t('storeTracking.loggedInBannerDesc') }}</div>
                        </div>
                    </div>
                    <v-btn
                        :to="PATH.ORDERS"
                        variant="flat"
                        style="background: #4a7c59; color: #ffffff !important"
                        class="text-none font-weight-bold"
                    >
                        {{ t('storeTracking.goToMyOrders') }}
                    </v-btn>
                </div>

                <div class="text-center mb-6">
                    <p class="text-body-2 text-slate-600">
                        {{ t('storeTracking.instructionPrefix') }} <strong>{{ t('storeTracking.instructionOrderCode') }}</strong>
                        ({{ t('storeTracking.instructionMiddle') }})
                        <strong>{{ t('storeTracking.instructionPhone') }}</strong> {{ t('storeTracking.instructionSuffix') }}
                    </p>
                </div>

                <v-form @submit.prevent="handleTrackOrder" class="mx-auto" style="max-width: 520px">
                    <div class="mb-4">
                        <label for="tracking-order-code" class="tracking-field-label">{{ t('storeTracking.orderCodeLabel') }}</label>
                        <v-text-field
                            id="tracking-order-code"
                            v-model="trackingForm.maHoaDon"
                            :placeholder="t('storeTracking.orderCodePlaceholder')"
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
                        <label for="tracking-phone" class="tracking-field-label">{{ t('storeTracking.phoneLabel') }}</label>
                        <v-text-field
                            id="tracking-phone"
                            v-model="trackingForm.soDienThoai"
                            :placeholder="t('storeTracking.phonePlaceholder')"
                            variant="outlined"
                            density="comfortable"
                            hide-details="auto"
                            prepend-inner-icon="mdi-phone-outline"
                            maxlength="10"
                            color="primary"
                            bg-color="white"
                            :rules="[(v) => !v || /^0[35789][0-9]{8}$/.test(v.trim()) || t('storeTracking.invalidPhoneRule')]"
                        />
                    </div>

                    <v-btn type="submit" size="x-large" block class="font-weight-bold tracking-submit-btn" :loading="trackingLoading">
                        <v-icon size="20" class="mr-2">mdi-magnify</v-icon>
                        {{ t('storeTracking.submitBtn') }}
                    </v-btn>
                </v-form>

                <div class="text-center mt-8 pt-6 border-t">
                    <p class="text-body-2 text-slate-600 mb-0">
                        {{ t('storeTracking.haveAccountPrefix') }}
                        <a :href="PATH.LOGIN" class="font-weight-bold" style="color: #4a7c59">{{ t('storeTracking.loginLink') }}</a>
                        {{ t('storeTracking.haveAccountMiddle') }}
                        <a :href="PATH.ORDERS" class="font-weight-bold" style="color: #3a3835">{{ t('storeTracking.myOrdersLink') }}</a>.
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
