<script setup>
import { ref, onMounted, computed, watch } from 'vue';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import { dichVuGioiThieu } from '@/services/public/dichVuGioiThieu';
import { useSeoMeta } from '@/composables/useSeoMeta';

const { setSeoMeta } = useSeoMeta();

const selectedCity = ref('Tất cả');
const stores = ref([]);
const loading = ref(true);

const cities = computed(() => {
    const unique = [...new Set(stores.value.map((s) => s.city).filter(Boolean))];
    return ['Tất cả', ...unique];
});

const filteredStores = computed(() => {
    if (selectedCity.value === 'Tất cả') return stores.value;
    return stores.value.filter((s) => s.city === selectedCity.value);
});

const selectedStore = ref(null);

watch(filteredStores, (list) => {
    if (list.length > 0 && !list.some((s) => s.id === selectedStore.value?.id)) {
        selectedStore.value = list[0];
    }
});

const mapEmbedUrl = computed(() => {
    const query = selectedStore.value?.address || '21A Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội';
    return `https://maps.google.com/maps?q=${encodeURIComponent(query)}&t=&z=15&ie=UTF8&iwloc=&output=embed`;
});

const openDirections = (store) => {
    if (!store?.address) return;
    const url = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${store.name} ${store.address}`)}`;
    window.open(url, '_blank', 'noopener,noreferrer');
};

onMounted(async () => {
    window.scrollTo(0, 0);
    setSeoMeta({
        title: 'Hệ Thống Cửa Hàng | AeroStride',
        description: 'Tìm kiếm cửa hàng giày thể thao AeroStride gần bạn nhất trên toàn quốc.'
    });
    try {
        const res = await dichVuGioiThieu.layDanhSachCuaHang();
        const data = res?.data || res;
        stores.value = Array.isArray(data) ? data : [];
        if (stores.value.length > 0) {
            selectedStore.value = stores.value[0];
        }
    } catch {
        stores.value = [];
    } finally {
        loading.value = false;
    }
});
</script>

<template>
    <div class="app-container sw-page bg-white min-vh-100">
        <MainHeader />

        <main class="main-content">
            <!-- Header Section -->
            <StorePageHeader
                kicker="HỆ THỐNG CỬA HÀNG"
                title="Hệ thống cửa hàng"
                :subtitle="`Trải nghiệm trực tiếp các mẫu giày mới nhất tại ${stores.length || 5} chi nhánh trên toàn quốc.`"
                :breadcrumbs="[{ label: 'Hệ thống cửa hàng' }]"
            />

            <v-container class="py-10" style="max-width: 1280px">
                <v-row>
                    <!-- Sidebar List -->
                    <v-col cols="12" md="4" class="d-flex flex-column h-md-100">
                        <v-card
                            elevation="0"
                            style="border: 1px solid var(--sw-border); border-radius: 2px"
                            class="flex-grow-1 overflow-hidden d-flex flex-column"
                        >
                            <div class="pa-4" style="background: var(--sw-surface); border-bottom: 2px solid var(--sw-accent)">
                                <h3 class="text-h6 font-weight-bold mb-3" style="color: var(--sw-title)">Tìm cửa hàng</h3>
                                <v-select
                                    v-model="selectedCity"
                                    :items="cities"
                                    variant="outlined"
                                    density="comfortable"
                                    hide-details
                                    prepend-inner-icon="mdi-map-marker"
                                    color="#4a7c59"
                                    bg-color="white"
                                ></v-select>
                            </div>

                            <v-list class="overflow-y-auto flex-grow-1 store-list" max-height="600">
                                <template v-for="store in filteredStores" :key="store.id">
                                    <v-list-item
                                        class="pa-4 store-item border-b"
                                        :style="
                                            selectedStore?.id === store.id
                                                ? 'background: var(--sw-accent-soft); border-left: 3px solid var(--sw-accent)'
                                                : ''
                                        "
                                        @click="selectedStore = store"
                                    >
                                        <h4 class="text-subtitle-1 font-weight-bold mb-2" style="color: var(--sw-title)">
                                            {{ store.name }}
                                        </h4>
                                        <div class="d-flex align-start mb-1 text-caption" style="color: var(--sw-ink-2)">
                                            <v-icon size="14" class="mr-2 mt-1" color="#4a7c59">mdi-map-marker-outline</v-icon>
                                            {{ store.address }}
                                        </div>
                                        <div class="d-flex align-center mb-1 text-caption" style="color: var(--sw-ink-2)">
                                            <v-icon size="14" class="mr-2" color="#4a7c59">mdi-phone-outline</v-icon>
                                            {{ store.phone }}
                                        </div>
                                        <div class="d-flex align-center mb-2 text-caption" style="color: var(--sw-ink-2)">
                                            <v-icon size="14" class="mr-2" color="#4a7c59">mdi-clock-outline</v-icon>
                                            {{ store.time }}
                                        </div>
                                        <div class="d-flex ga-2 mt-2">
                                            <v-btn
                                                variant="outlined"
                                                color="#4a7c59"
                                                size="small"
                                                class="text-none font-weight-bold"
                                                rounded="0"
                                                @click.stop="openDirections(store)"
                                            >
                                                <v-icon start size="14">mdi-directions</v-icon>
                                                Chỉ đường
                                            </v-btn>
                                            <v-btn
                                                variant="text"
                                                color="#3a3835"
                                                size="small"
                                                class="text-none font-weight-bold"
                                                rounded="0"
                                                :href="`tel:${store.phone.replace(/\s+/g, '')}`"
                                                @click.stop
                                            >
                                                <v-icon start size="14">mdi-phone</v-icon>
                                                Gọi ngay
                                            </v-btn>
                                        </div>
                                    </v-list-item>
                                </template>
                                <div v-if="filteredStores.length === 0" class="pa-6 text-center" style="color: var(--sw-muted)">
                                    Không tìm thấy cửa hàng nào tại khu vực này.
                                </div>
                            </v-list>
                        </v-card>
                    </v-col>

                    <!-- Interactive Google Map Panel -->
                    <v-col cols="12" md="8">
                        <v-card
                            elevation="0"
                            style="border: 1px solid var(--sw-border); border-radius: 2px"
                            class="h-100 overflow-hidden d-flex flex-column bg-white min-h-400"
                        >
                            <div
                                v-if="selectedStore"
                                class="pa-4 d-flex align-center justify-space-between flex-wrap ga-2"
                                style="background: var(--sw-surface); border-bottom: 1px solid var(--sw-border)"
                            >
                                <div>
                                    <div class="text-subtitle-1 font-weight-bold" style="color: var(--sw-title)">
                                        {{ selectedStore.name }}
                                    </div>
                                    <div class="text-caption" style="color: var(--sw-muted)">
                                        {{ selectedStore.address }} · {{ selectedStore.time }}
                                    </div>
                                </div>
                                <v-btn
                                    color="#4a7c59"
                                    variant="flat"
                                    size="small"
                                    rounded="0"
                                    class="text-none font-weight-bold text-white"
                                    @click="openDirections(selectedStore)"
                                >
                                    <v-icon start size="16">mdi-google-maps</v-icon>
                                    Mở Google Maps
                                </v-btn>
                            </div>
                            <iframe
                                :src="mapEmbedUrl"
                                title="Bản đồ cửa hàng AeroStride"
                                class="w-100 flex-grow-1"
                                style="border: 0; min-height: 460px"
                                loading="lazy"
                                referrerpolicy="no-referrer-when-downgrade"
                                allowfullscreen
                            ></iframe>
                        </v-card>
                    </v-col>
                </v-row>
            </v-container>
        </main>

        <MainFooter />

        <CustomerChat />
    </div>
</template>

<style scoped>
.main-content {
    padding-top: var(--sw-header-offset, 108px);
}

@media (max-width: 959px) {
    .main-content {
        padding-top: var(--sw-header-offset-mobile, 92px);
    }
}

.store-list::-webkit-scrollbar {
    width: 6px;
}
.store-list::-webkit-scrollbar-thumb {
    background: var(--sw-border-strong);
    border-radius: 2px;
}

.store-item {
    transition: background 0.2s ease;
    cursor: pointer;
}
.store-item:hover {
    background: var(--sw-surface);
}

.min-h-400 {
    min-height: 400px;
}
</style>
