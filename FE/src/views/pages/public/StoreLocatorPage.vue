<script setup>
import { ref, onMounted, computed } from 'vue';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import { useSeoMeta } from '@/composables/useSeoMeta';

const { setSeoMeta } = useSeoMeta();

const selectedCity = ref('Tất cả');
const cities = ['Tất cả', 'Hà Nội', 'TP. Hồ Chí Minh', 'Đà Nẵng'];

const stores = [
    {
        id: 1,
        name: 'AeroStride Nam Từ Liêm (Flagship Store)',
        city: 'Hà Nội',
        address: '21A Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội',
        phone: '0986 525 959',
        time: '08:00 - 22:00'
    },
    {
        id: 2,
        name: 'AeroStride Hai Bà Trưng',
        city: 'Hà Nội',
        address: '456 Phố Huế, Phường Phạm Đình Hổ, Hai Bà Trưng, Hà Nội',
        phone: '024 8765 4321',
        time: '08:00 - 22:00'
    },
    {
        id: 3,
        name: 'AeroStride Quận 1',
        city: 'TP. Hồ Chí Minh',
        address: '789 Nguyễn Trãi, Phường Bến Thành, Quận 1, TP. HCM',
        phone: '028 9999 8888',
        time: '08:30 - 22:30'
    },
    {
        id: 4,
        name: 'AeroStride Gò Vấp',
        city: 'TP. Hồ Chí Minh',
        address: '101 Phan Văn Trị, Phường 10, Gò Vấp, TP. HCM',
        phone: '028 7777 6666',
        time: '08:30 - 22:30'
    },
    {
        id: 5,
        name: 'AeroStride Hải Châu',
        city: 'Đà Nẵng',
        address: '202 Lê Duẩn, Phường Hải Châu 1, Hải Châu, Đà Nẵng',
        phone: '023 5555 4444',
        time: '08:00 - 21:30'
    }
];

const filteredStores = computed(() => {
    if (selectedCity.value === 'Tất cả') return stores;
    return stores.filter((s) => s.city === selectedCity.value);
});

onMounted(() => {
    window.scrollTo(0, 0);
    setSeoMeta({
        title: 'Hệ Thống Cửa Hàng | AeroStride',
        description: 'Tìm kiếm cửa hàng giày thể thao AeroStride gần bạn nhất. Hệ thống 50+ cửa hàng trên toàn quốc.'
    });
});
</script>

<template>
    <div class="app-container sw-page bg-white min-vh-100">
        <MainHeader />

        <main class="main-content">
            <!-- Header Section -->
            <StorePageHeader
                kicker="01 // HỆ THỐNG FLAGSHIP"
                title="Hệ thống cửa hàng"
                subtitle="Trải nghiệm trực tiếp các mẫu giày mới nhất tại 50+ chi nhánh trên toàn quốc."
                :breadcrumbs="[{ label: 'Hệ thống cửa hàng' }]"
            />

            <v-container class="py-10" style="max-width: 1280px">
                <v-row>
                    <!-- Sidebar List -->
                    <v-col cols="12" md="4" class="d-flex flex-column h-md-100">
                        <v-card elevation="0" style="border: 1px solid var(--sw-border); border-radius: 2px" class="flex-grow-1 overflow-hidden d-flex flex-column">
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
                                    <v-list-item class="pa-4 store-item border-b">
                                        <h4 class="text-subtitle-1 font-weight-bold mb-2" style="color: var(--sw-title)">{{ store.name }}</h4>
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
                                        <v-btn variant="outlined" color="#4a7c59" size="small" class="mt-2 text-none font-weight-bold" rounded="0">
                                            Chỉ đường
                                        </v-btn>
                                    </v-list-item>
                                </template>
                                <div v-if="filteredStores.length === 0" class="pa-6 text-center" style="color: var(--sw-muted)">
                                    Không tìm thấy cửa hàng nào tại khu vực này.
                                </div>
                            </v-list>
                        </v-card>
                    </v-col>

                    <!-- Map / Image Banner -->
                    <v-col cols="12" md="8">
                        <v-card
                            elevation="0"
                            style="border: 1px solid var(--sw-border); border-radius: 2px"
                            class="h-100 overflow-hidden d-flex flex-column align-center justify-center bg-white min-h-400"
                        >
                            <!-- In a real app, this would be a Google Map component -->
                            <v-img
                                src="https://images.unsplash.com/photo-1555529771-835f59fc5efe?auto=format&fit=crop&q=80&w=1200"
                                cover
                                class="w-100 h-100"
                            >
                                <div
                                    class="fill-height d-flex flex-column align-center justify-center"
                                    style="background: rgba(58, 56, 53, 0.56)"
                                >
                                    <v-icon size="64" color="#edf5f0" class="mb-4">mdi-store-search-outline</v-icon>
                                    <h2 class="text-h4 font-weight-black text-white text-center px-4">CHỌN CỬA HÀNG ĐỂ XEM TRÊN BẢN ĐỒ</h2>
                                </div>
                            </v-img>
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
