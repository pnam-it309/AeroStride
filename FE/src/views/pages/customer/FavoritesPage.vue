<script setup>
import { ref, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { useToastStore } from '@/stores/toastStore';
import { dichVuSanPhamPublic } from '@/services/public/dichVuSanPhamPublic';
import { dichVuFile } from '@/services/core/dichVuFile';
import shoe1Img from '@/assets/images/products/cat_running.jpg';
import shoe2Img from '@/assets/images/products/cat_training.jpg';
import shoe3Img from '@/assets/images/products/cat_speed.jpg';
import shoe4Img from '@/assets/images/products/s4.jpg';
import shoe5Img from '@/assets/images/products/s7.jpg';
import shoe6Img from '@/assets/images/products/s11.jpg';
import MainHeader from '@/components/shared/MainHeader.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import { useI18n } from '@/i18n';

const { t } = useI18n();

const FALLBACK_SHOES = [shoe3Img, shoe1Img, shoe2Img, shoe4Img, shoe5Img, shoe6Img];
const DEFAULT_SHOE_IMAGE = shoe3Img;

const getDeterministicFallback = (id) => {
    if (!id) return DEFAULT_SHOE_IMAGE;
    let hash = 0;
    const str = String(id);
    for (let i = 0; i < str.length; i++) {
        hash = (hash << 5) - hash + str.charCodeAt(i);
        hash = Math.trunc(hash);
    }
    const idx = Math.abs(hash) % FALLBACK_SHOES.length;
    return FALLBACK_SHOES[idx];
};

const router = useRouter();
const toastStore = useToastStore();
const favoriteProducts = ref([]);
const loading = ref(true);

const isAbsoluteUrl = (v) =>
    typeof v !== 'string' ||
    /^(https?:)?\/\//i.test(v) ||
    v.startsWith('data:') ||
    v.startsWith('blob:') ||
    (v.startsWith('/') && !v.startsWith('/uploads/'));

const getProductImage = (p) => {
    const raw = p.hinhAnh || p.duongDanAnh || p.images?.[0]?.duongDanAnh;
    if (!raw) return getDeterministicFallback(p.id);
    if (isAbsoluteUrl(raw)) return raw;
    return dichVuFile.layUrlFile(raw.replace(/^\/+/, ''));
};

const getProductPrice = (p) => {
    return p.minPrice ?? p.giaBanThapNhat ?? p.giaBan ?? 0;
};

const formatPrice = (price) => {
    if (!price || Number.isNaN(Number(price))) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const handleImageError = (e, id) => {
    const target = e?.target || (e && e.tagName ? e : null);
    if (!target) return;
    if (target.getAttribute('data-fallback') === 'true') return;
    target.setAttribute('data-fallback', 'true');
    target.src = getDeterministicFallback(id);
};

import { getFavoriteIds, setFavoriteIds, removeFavorite as removeFavUtil } from '@/utils/favoritesUtil';
import { dichVuYeuThich } from '@/services/public/dichVuYeuThich';
import { useAuthStore } from '@/stores/authStore';

const authStore = useAuthStore();

const fetchFavorites = async (silent = false) => {
    if (!silent) loading.value = true;
    try {
        if (authStore.isLoggedIn) {
            const localIds = getFavoriteIds();
            if (localIds.length > 0) {
                await dichVuYeuThich.dongBo(localIds).catch(() => {});
            }
            const dbList = await dichVuYeuThich.layDanhSach();
            favoriteProducts.value = dbList;
            setFavoriteIds(dbList.map((p) => p.id));
            loading.value = false;
            return;
        }

        const favoriteIds = getFavoriteIds();
        if (favoriteIds.length === 0) {
            favoriteProducts.value = [];
            loading.value = false;
            return;
        }

        const promises = favoriteIds.map((id) => dichVuSanPhamPublic.layChiTietSanPham(id).catch(() => null));
        const results = await Promise.all(promises);

        const validProducts = [];
        const validIds = [];

        results.forEach((p, index) => {
            if (p && p.id && (p.tenSanPham || p.ten)) {
                validProducts.push(p);
                validIds.push(p.id);
            }
        });

        favoriteProducts.value = validProducts;

        // Chỉ cập nhật lại nếu có sản phẩm bị xóa khỏi database
        if (validIds.length > 0 && validIds.length !== favoriteIds.length) {
            setFavoriteIds(validIds);
        }
    } catch (error) {
        console.error('Error fetching favorites:', error);
    } finally {
        loading.value = false;
    }
};

const onFavoritesUpdated = () => {
    void fetchFavorites(true);
};

onMounted(() => {
    void fetchFavorites();
    window.addEventListener('favorites-updated', onFavoritesUpdated);
});

onUnmounted(() => {
    window.removeEventListener('favorites-updated', onFavoritesUpdated);
});

const goToDetail = (id) => {
    router.push(`/product/${id}`);
};

const removeFavorite = async (id, event) => {
    if (event) event.stopPropagation();
    removeFavUtil(id);
    if (authStore.isLoggedIn) {
        await dichVuYeuThich.xoa(id).catch(() => {});
    }
    toastStore.showToast(t('storeFavorites.removedToast'), 'info');
    void fetchFavorites(true);
};
</script>

<template>
    <div class="favorites-page sw-page min-vh-100 d-flex flex-column">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <!-- Unified Swiss Editorial Page Header -->
        <StorePageHeader
            :kicker="t('storeFavorites.kicker')"
            :title="t('storeFavorites.title')"
            :subtitle="t('storeFavorites.subtitle', { count: favoriteProducts.length })"
            :breadcrumbs="[{ label: t('storeFavorites.breadcrumb') }]"
        >
            <template #right>
                <button
                    v-if="favoriteProducts.length > 0"
                    type="button"
                    class="sw-btn sw-btn--outline sw-btn--sm"
                    @click="router.push('/shoes')"
                >
                    {{ t('storeFavorites.browseMore') }}
                </button>
            </template>
        </StorePageHeader>

        <v-container class="py-10 flex-grow-1" style="max-width: 1400px">
            <!-- Loading State -->
            <v-row v-if="loading">
                <v-col v-for="i in 4" :key="i" cols="12" sm="6" md="4" lg="3">
                    <v-skeleton-loader type="image, article"></v-skeleton-loader>
                </v-col>
            </v-row>

            <!-- Product Grid -->
            <v-row v-else-if="favoriteProducts.length > 0">
                <v-col v-for="p in favoriteProducts" :key="p.id" cols="12" sm="6" md="4" lg="3">
                    <div class="product-fav-card bg-white position-relative" @click="goToDetail(p.id)">
                        <!-- Nút Xoá Yêu Thích -->
                        <button
                            type="button"
                            class="fav-remove-btn"
                            :title="t('storeFavorites.removeTitle')"
                            :aria-label="t('storeFavorites.removeTitle')"
                            @click="(e) => removeFavorite(p.id, e)"
                        >
                            <v-icon color="#dc2626" size="18">mdi-heart</v-icon>
                        </button>

                        <!-- Box Ảnh Sản Phẩm -->
                        <div class="product-img-box overflow-hidden d-flex align-center justify-center">
                            <img
                                :src="getProductImage(p)"
                                :alt="p.tenSanPham"
                                class="fav-shoe-img"
                                referrerpolicy="no-referrer"
                                loading="lazy"
                                decoding="async"
                                @error="(e) => handleImageError(e, p.id)"
                            />
                        </div>

                        <!-- Thông tin sản phẩm -->
                        <div class="pa-4 text-left">
                            <div class="sw-index text-uppercase mb-1">
                                {{ p.tenThuongHieu || 'AEROSTRIDE' }}
                            </div>
                            <h3
                                class="text-subtitle-1 font-weight-bold mb-2 text-truncate"
                                style="color: var(--sw-title, #3a3835)"
                                :title="p.tenSanPham"
                            >
                                {{ p.tenSanPham }}
                            </h3>
                            <div class="d-flex align-center justify-space-between pt-2 border-t">
                                <span class="sw-mono-num font-weight-bold" style="font-size: 1rem; color: var(--sw-title, #3a3835)">
                                    {{ formatPrice(getProductPrice(p)) }}
                                </span>
                                <v-btn
                                    size="small"
                                    color="#4a7c59"
                                    variant="flat"
                                    class="px-3 text-caption font-weight-bold text-white"
                                    @click.stop="goToDetail(p.id)"
                                >
                                    {{ t('storeFavorites.viewNow') }}
                                </v-btn>
                            </div>
                        </div>
                    </div>
                </v-col>
            </v-row>

            <!-- Empty State -->
            <div v-else class="fav-empty-state text-center py-16 px-6 mt-2">
                <v-icon size="56" color="grey-lighten-1" class="mb-4">mdi-heart-broken-outline</v-icon>
                <h2 class="text-h5 font-weight-black mb-2" style="color: var(--sw-title, #3a3835)">{{ t('storeFavorites.emptyTitle') }}</h2>
                <p class="text-body-2 text-slate-600 mb-6 max-w-500 mx-auto">
                    {{ t('storeFavorites.emptyDesc') }}
                </p>
                <button type="button" class="sw-btn sw-btn--primary" @click="router.push('/shoes')">{{ t('storeFavorites.exploreNow') }}</button>
            </div>
        </v-container>

        <!-- Main Footer -->
        <MainFooter class="mt-8" />

        <CustomerChat />
    </div>
</template>

<style scoped>
.favorites-page {
    background: #ffffff;
}

.product-fav-card {
    cursor: pointer;
    border-radius: 2px;
    border: 1px solid #e2e8f0;
    overflow: hidden;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;
}

.product-fav-card:hover {
    transform: translateY(-2px);
    border-color: var(--sw-accent, #4a7c59);
}

.product-img-box {
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.fav-remove-btn {
    position: absolute;
    top: 10px;
    right: 10px;
    z-index: 5;
    width: 34px;
    height: 34px;
    border-radius: 2px;
    border: 1px solid var(--sw-border, #e6e1d8);
    background: rgba(255, 255, 255, 0.94);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
}

.fav-empty-state {
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
}

.fav-remove-btn:hover {
    border-color: var(--sw-accent, #4a7c59);
    background-color: #ffffff;
}

.product-img-box {
    aspect-ratio: 1;
    width: 100%;
}

.fav-shoe-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    transition: transform 0.4s ease;
}

.product-fav-card:hover .fav-shoe-img {
    transform: scale(1.06);
}

.max-w-500 {
    max-width: 500px;
}
</style>
