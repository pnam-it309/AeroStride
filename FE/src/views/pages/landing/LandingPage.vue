<script setup>
import { ref, onMounted, onUnmounted, watch, computed } from 'vue';
import { useRouter } from 'vue-router';
import { PATH } from '@/router/routePaths';
import Preloader from '@/components/common/Preloader.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import FlashSaleSection from './sections/FlashSaleSection.vue';
import { useLandingPage } from '@/composables/useLandingPage';
import { useLandingCatalog } from '@/composables/useLandingCatalog';
import { useSeoMeta } from '@/composables/useSeoMeta';
import { useToastStore } from '@/stores/toastStore';
import api from '@/services/apiService';
import shoe1Img from '@/assets/images/products/cat_running.jpg';
import shoe2Img from '@/assets/images/products/cat_training.jpg';
import shoe3Img from '@/assets/images/products/cat_speed.jpg';
import shoe4Img from '@/assets/images/products/s4.jpg';
import shoe5Img from '@/assets/images/products/s7.jpg';
import shoe6Img from '@/assets/images/products/s11.jpg';

const FALLBACK_SHOES = [shoe1Img, shoe2Img, shoe3Img, shoe4Img, shoe5Img, shoe6Img];
const DEFAULT_SHOE_IMAGE = shoe1Img;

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

const handleImageError = (e, id) => {
    const target = e?.target || (e && e.tagName ? e : null);
    if (!target) return;
    if (target.getAttribute('data-fallback') === 'true') return;
    target.setAttribute('data-fallback', 'true');
    target.src = getDeterministicFallback(id);
};

const router = useRouter();
const toastStore = useToastStore();

const { activeSection, handleLogout, handlePreloaderFinish, isLoading, isLoggedIn, LANDING_SECTIONS, isSectionWarm, mouseX, mouseY } =
    useLandingPage();

const { heroProduct, isCatalogLoading, howProducts, topVariantsByQty, problemProducts, landingProducts, featuredVariants, discountedVariants } =
    useLandingCatalog(activeSection);

// SEO Setup
const { setSeoMeta } = useSeoMeta();
onMounted(() => {
    setSeoMeta({
        title: 'Giày Thể Thao Chính Hãng - Mua Sắm Online',
        description:
            'AeroStride - Cửa hàng giày thể thao chính hãng hàng đầu Việt Nam. Mua sắm giày Nike, Adidas, Puma với giá tốt nhất, giao hàng nhanh toàn quốc, đổi trả miễn phí 30 ngày.'
    });
});

// ─── 3D Model Viewer dynamic loading ─────────────────────────────────────────
const viewerReady = ref(false);
let loadStarted = false;

const loadViewer = async () => {
    if (loadStarted) return;
    loadStarted = true;
    try {
        await import('@google/model-viewer');
        viewerReady.value = true;
    } catch (error) {
        loadStarted = false;
        console.error('[LandingPage] model-viewer failed to load:', error);
    }
};

onMounted(() => {
    // Proactively load the 3D model viewer on landing page mount
    void loadViewer();
    updateFavoriteIds();
    window.addEventListener('favorites-updated', updateFavoriteIds);
});

onUnmounted(() => {
    window.removeEventListener('favorites-updated', updateFavoriteIds);
});

import { getFavoriteIds, toggleFavorite as toggleFavUtil } from '@/utils/favoritesUtil';

// ─── Favorites state tracking ────────────────────────────────────────────────
const favoriteIds = ref([]);
const updateFavoriteIds = () => {
    favoriteIds.value = getFavoriteIds();
};

const toggleFavorite = (productId, event) => {
    if (event) event.stopPropagation();
    const wasFavorite = favoriteIds.value.includes(productId);
    toggleFavUtil(productId);
    if (wasFavorite) {
        toastStore.showToast('Đã xoá khỏi danh sách yêu thích', 'info');
    } else {
        toastStore.showToast('Đã thêm vào danh sách yêu thích', 'success');
    }
    updateFavoriteIds();
};

const isFavorite = (productId) => favoriteIds.value.includes(productId);

// ─── Image path resolving ────────────────────────────────────────────────────
const isAbsoluteUrl = (v) =>
    typeof v !== 'string' || /^(https?:)?\/\//i.test(v) || v.startsWith('data:') || v.startsWith('blob:') || v.startsWith('/');

const resolveImg = (v) => {
    if (!v) return '';
    if (typeof v !== 'string') return v;
    if (isAbsoluteUrl(v)) return v;
    return dichVuFile.layUrlFile(v.replace(/^\/+/, ''));
};

const formatPrice = (v) => {
    if (!v && v !== 0) return '';
    return new Intl.NumberFormat('vi-VN').format(v) + ' ₫';
};

// ─── Products Tab selection & Mock fallbacks ──────────────────────────────────
const activeTab = ref('MỚI NHẤT');

const newestProducts = computed(() => {
    if (featuredVariants.value?.length) {
        return featuredVariants.value;
    }
    if (landingProducts.value?.length) {
        return landingProducts.value;
    }
    return [];
});

const categoryCardImages = computed(() => {
    const list = featuredVariants.value || landingProducts.value || [];

    const getValidShoeImg = (item, defaultImg) => {
        if (!item) return defaultImg;
        let raw = item.hinhAnh ?? item.imageUrl ?? item.hinhAnhDaiDien ?? item.urlHinhAnh ?? item.sanPham?.hinhAnh;
        if (!raw && item.variants && item.variants.length > 0) {
            const v = item.variants[0];
            raw = v.hinhAnh || (v.images && v.images.length > 0 ? v.images[0].duongDanAnh || v.images[0].hinhAnh : null);
        }
        const resolved = resolveImg(raw);
        return resolved || defaultImg;
    };

    const runningShoe = list.find((p) => {
        const purpose = (p.tenMucDichChay || p.mucDichChay?.ten || '').toLowerCase();
        return purpose.includes('chạy') || purpose.includes('đường dài') || purpose.includes('chay');
    });

    const trainingShoe = list.find((p) => {
        const purpose = (p.tenMucDichChay || p.mucDichChay?.ten || '').toLowerCase();
        return purpose.includes('tập') || purpose.includes('luyện') || purpose.includes('tap');
    });

    const speedShoe = list.find((p) => {
        const purpose = (p.tenMucDichChay || p.mucDichChay?.ten || '').toLowerCase();
        return purpose.includes('tốc độ') || purpose.includes('toc do') || purpose.includes('speed');
    });

    return {
        running: getValidShoeImg(runningShoe, shoe1Img),
        training: getValidShoeImg(trainingShoe, shoe2Img),
        speed: getValidShoeImg(speedShoe, shoe3Img)
    };
});

const mapToCard = (item, type = 'NEW') => {
    let raw = item.hinhAnh ?? item.imageUrl ?? item.hinhAnhDaiDien ?? item.urlHinhAnh ?? item.sanPham?.hinhAnh;
    if (!raw && item.images && item.images.length > 0) {
        raw = item.images[0]?.duongDanAnh || item.images[0]?.hinhAnh || item.images[0];
    }
    if (!raw && item.variants && item.variants.length > 0) {
        const v = item.variants[0];
        raw = v.hinhAnh || (v.images && v.images.length > 0 ? v.images[0].duongDanAnh || v.images[0].hinhAnh : null);
    }
    if (!raw && item.raw) {
        raw = item.raw.hinhAnh || (item.raw.images && item.raw.images.length > 0 ? item.raw.images[0] : null);
    }
    let resolved = resolveImg(raw);
    if (!resolved) {
        resolved = DEFAULT_SHOE_IMAGE;
    }
    const phanTram = Number(item.phanTramGiam ?? item.giamGia ?? 0);
    const giaBan = Number(item.giaBan ?? item.giaBanThapNhat ?? item.gia ?? 0);
    const rawGiaGoc = item.giaGoc != null ? Number(item.giaGoc) : null;
    const giaGoc = rawGiaGoc && rawGiaGoc > giaBan ? rawGiaGoc : null;

    return {
        id: item.idSanPham ?? item.sanPhamId ?? item.id,
        tenSanPham: item.tenSanPham ?? item.title ?? item.sanPham?.tenSanPham ?? item.tenBienThe ?? 'Sản phẩm',
        tenThuongHieu: item.tenThuongHieu ?? item.subtitle ?? item.sanPham?.tenThuongHieu ?? item.thuongHieu?.ten ?? 'AeroStride',
        hinhAnh: resolved,
        giaBanThapNhat: giaBan,
        giaGoc: giaGoc,
        phanTramGiam: phanTram,
        tenDotGiamGia: item.tenDotGiamGia ?? null,
        badgeType: type
    };
};

const deduplicateProducts = (items) => {
    if (!Array.isArray(items)) return [];
    const seen = new Set();
    const result = [];
    for (const item of items) {
        if (!item) continue;
        const prodId = item.idSanPham || item.sanPhamId || item.raw?.id || item.id;
        const prodName = (item.tenSanPham || item.title || '').trim().toLowerCase();
        const key = prodId ? `id_${prodId}` : `name_${prodName}`;
        if (!seen.has(key)) {
            seen.add(key);
            result.push(item);
        }
    }
    return result;
};

const displayedProducts = computed(() => {
    let source = [];
    let badgeType = 'NEW';

    if (activeTab.value === 'MỚI NHẤT') {
        source = newestProducts.value;
        badgeType = 'NEW';
    } else if (activeTab.value === 'BÁN CHẠY') {
        source = topVariantsByQty.value || [];
        badgeType = 'HOT';
    } else if (activeTab.value === 'ĐANG GIẢM GIÁ') {
        source = discountedVariants.value?.length
            ? discountedVariants.value
            : (featuredVariants.value || []).filter((item) => Number(item.phanTramGiam ?? item.giamGia ?? 0) > 0);
        badgeType = 'DISCOUNT';
    }

    const uniqueProducts = deduplicateProducts(source);
    return uniqueProducts.slice(0, 8).map((item) => mapToCard(item, badgeType));
});

const noProductsMessage = computed(() => {
    if (activeTab.value === 'MỚI NHẤT') return 'Chưa có sản phẩm mới';
    if (activeTab.value === 'BÁN CHẠY') return 'Chưa có sản phẩm bán chạy';
    if (activeTab.value === 'ĐANG GIẢM GIÁ') return 'Chưa có sản phẩm giảm giá';
    return 'Chưa có sản phẩm nào';
});

const navigateToProduct = (id) => {
    if (!id) return;
    router.push(`/product/${id}`);
};

const scrollToCategories = () => {
    const el = document.getElementById('categories-section');
    if (el) {
        el.scrollIntoView({ behavior: 'smooth' });
    }
};

const cmsBanners = ref([]);
onMounted(async () => {
    try {
        const res = await api.get('/customer/cms/banners');
        const list = res.data?.data || [];
        if (Array.isArray(list)) {
            cmsBanners.value = list;
        }
    } catch {
        cmsBanners.value = [];
    }
});
</script>

<template>
    <div class="landing-page-root sw-page">
        <transition name="preloader-fade">
            <Preloader v-if="isLoading" @finish="handlePreloaderFinish" />
        </transition>

        <!-- Global Header -->
        <MainHeader v-if="!isLoading" />

        <main class="main-content-flow" v-if="!isLoading">
            <div class="header-spacing"></div>

            <!-- 1. SWISS ARCHITECTURAL HERO SPLIT -->
            <section class="sw-hero-band">
                <div class="sw-container">
                    <div class="sw-hero-grid">
                        <!-- Left Editorial Column -->
                        <div class="sw-hero-left">
                            <div class="sw-hero-meta-row">
                                <span class="sw-kicker">SS26 // AEROSTRIDE PERFORMANCE LAB</span>
                                <span class="sw-hero-edition">EDITION 01</span>
                            </div>

                            <h1 class="hero-title">
                                Bứt phá giới hạn<span class="hero-dot">.</span><br />
                                Chinh phục mọi cung đường<span class="hero-dot">.</span>
                            </h1>

                            <p class="hero-subtitle">
                                Giày thể thao chính hãng được tuyển chọn theo hiệu năng đệm, độ hoàn trả năng lượng và độ bám sân cho từng bước chạy.
                            </p>

                            <div class="hero-actions-row">
                                <button type="button" class="sw-btn sw-btn--primary" @click="router.push(PATH.SHOES)">
                                    <span>Khám phá ngay</span>
                                    <v-icon size="16">mdi-arrow-right</v-icon>
                                </button>
                                <button type="button" class="sw-btn sw-btn--outline" @click="scrollToCategories">
                                    Xem bộ sưu tập
                                </button>
                            </div>

                            <!-- Micro Architectural Metrics Strip -->
                            <div class="sw-hero-specs">
                                <div class="sw-hero-spec-cell">
                                    <span class="spec-code">01 // AUTH</span>
                                    <span class="spec-val">100% Chính hãng</span>
                                </div>
                                <div class="sw-hero-spec-cell">
                                    <span class="spec-code">02 // RETURN</span>
                                    <span class="spec-val">Đổi trả 30 ngày</span>
                                </div>
                                <button
                                    type="button"
                                    class="sw-hero-spec-cell sw-hero-spec-cell--action"
                                    @click="router.push(PATH.AI_RECOMMEND)"
                                >
                                    <span class="spec-code">03 // AI FIT</span>
                                    <span class="spec-val spec-val--accent">Gợi ý chọn giày →</span>
                                </button>
                            </div>
                        </div>

                        <!-- Right Interactive 3D Studio Stage -->
                        <div class="sw-hero-stage">
                            <div class="stage-top-bar">
                                <span class="stage-live-pill">
                                    <span class="stage-dot"></span>
                                    360° INTERACTIVE STUDIO
                                </span>
                                <span class="stage-model-id">AERO // 3D-01</span>
                            </div>

                            <div class="stage-grid-bg" aria-hidden="true"></div>
                            <span class="stage-watermark" aria-hidden="true">AEROSTRIDE</span>

                            <div class="shoe-model-container">
                                <model-viewer
                                    v-if="viewerReady"
                                    :src="heroProduct?.raw?.modelUrl || '/models/Shoe.glb'"
                                    :poster="heroProduct?.imageUrl || DEFAULT_SHOE_IMAGE"
                                    alt="AeroStride 3D Shoe"
                                    camera-controls
                                    auto-rotate
                                    rotation-per-second="26deg"
                                    shadow-intensity="1"
                                    environment-image="neutral"
                                    class="shoe-element-3d"
                                ></model-viewer>
                                <img
                                    v-else
                                    :src="heroProduct?.imageUrl || DEFAULT_SHOE_IMAGE"
                                    alt="AeroStride Shoe"
                                    class="fallback-shoe-img"
                                />
                            </div>

                            <div class="stage-bottom-bar">
                                <span class="stage-hint">
                                    <v-icon size="14" color="#4a7c59">mdi-rotate-3d-variant</v-icon>
                                    Kéo để xoay 360° • Cuộn để phóng cận đế
                                </span>
                                <button type="button" class="stage-cta-link" @click="router.push(PATH.VOUCHERS)">
                                    Săn voucher →
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- 2. SWISS TRUST SPEC STRIP -->
            <section class="sw-trust-band">
                <div class="sw-container">
                    <div class="features-grid-bar">
                        <div class="feature-item">
                            <span class="feature-idx">01</span>
                            <div class="feature-body">
                                <div class="feature-head">
                                    <v-icon color="#4a7c59" size="18">mdi-shield-check-outline</v-icon>
                                    <span class="feature-title">100% chính hãng</span>
                                </div>
                                <span class="feature-desc">Kiểm định nguồn gốc minh bạch từng đôi</span>
                            </div>
                        </div>
                        <div class="feature-item">
                            <span class="feature-idx">02</span>
                            <div class="feature-body">
                                <div class="feature-head">
                                    <v-icon color="#4a7c59" size="18">mdi-truck-fast-outline</v-icon>
                                    <span class="feature-title">Giao hàng nhanh</span>
                                </div>
                                <span class="feature-desc">Toàn quốc 2–4 ngày, kiểm hàng trước thanh toán</span>
                            </div>
                        </div>
                        <div class="feature-item">
                            <span class="feature-idx">03</span>
                            <div class="feature-body">
                                <div class="feature-head">
                                    <v-icon color="#4a7c59" size="18">mdi-refresh</v-icon>
                                    <span class="feature-title">Đổi trả 30 ngày</span>
                                </div>
                                <span class="feature-desc">Hỗ trợ đổi size nhanh, hoàn toàn miễn phí</span>
                            </div>
                        </div>
                        <div class="feature-item">
                            <span class="feature-idx">04</span>
                            <div class="feature-body">
                                <div class="feature-head">
                                    <v-icon color="#4a7c59" size="18">mdi-shield-lock-outline</v-icon>
                                    <span class="feature-title">Thanh toán an toàn</span>
                                </div>
                                <span class="feature-desc">COD, chuyển khoản & cổng thanh toán bảo mật</span>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- CMS Dynamic Campaign Banners (nếu Admin đã cấu hình) -->
            <section v-if="cmsBanners.length > 0" class="sw-section-band py-6">
                <div class="sw-container">
                    <v-row dense>
                        <v-col v-for="banner in cmsBanners" :key="banner.id" cols="12" :md="cmsBanners.length === 1 ? 12 : 6">
                            <div
                                class="pa-5 d-flex align-center justify-space-between ga-4 cursor-pointer"
                                style="background: #f1ede5; border: 1px solid #d5cfc3; border-radius: 2px"
                                @click="router.push(banner.duongDanDich || '/shoes')"
                            >
                                <div>
                                    <span v-if="banner.nhanTag" class="sw-kicker">{{ banner.nhanTag }}</span>
                                    <h3 class="text-h6 font-weight-bold mt-1" style="color: #3a3835">{{ banner.tieuDe }}</h3>
                                    <p v-if="banner.moTaNgan" class="text-body-2 mb-0 mt-1" style="color: #6b6760">
                                        {{ banner.moTaNgan }}
                                    </p>
                                </div>
                                <img
                                    v-if="banner.hinhAnh"
                                    :src="banner.hinhAnh"
                                    :alt="banner.tieuDe"
                                    style="width: 110px; height: 76px; object-fit: cover; border: 1px solid #d5cfc3"
                                />
                            </div>
                        </v-col>
                    </v-row>
                </div>
            </section>

            <!-- FLASH SALE GIỜ VÀNG COUNTDOWN -->
            <FlashSaleSection />

            <!-- 3. EDITORIAL CATEGORY MATRIX (01 / PHÂN KHÚC VẬN ĐỘNG) -->
            <section id="categories-section" class="sw-section-band">
                <div class="sw-container">
                    <div class="section-heading-row">
                        <div>
                            <span class="sw-kicker">01 / PHÂN KHÚC VẬN ĐỘNG</span>
                            <h2 class="section-heading">Mua sắm theo nhu cầu</h2>
                        </div>
                        <router-link :to="PATH.SHOES" class="sw-link-arrow">
                            Xem tất cả
                            <v-icon size="15">mdi-arrow-right</v-icon>
                        </router-link>
                    </div>

                    <div class="categories-grid-row">
                        <!-- Category 01: CHẠY BỘ -->
                        <article
                            class="category-card"
                            @click="router.push({ path: PATH.SHOES, query: { mucDichChayId: 'md1' } })"
                        >
                            <div class="category-media">
                                <span class="category-index-tag">01 // ROAD &amp; MARATHON</span>
                                <img :src="shoe1Img" alt="Chạy bộ" class="category-shoe-img" />
                            </div>
                            <div class="category-caption">
                                <div>
                                    <h3 class="category-title">CHẠY BỘ</h3>
                                    <p class="category-desc">Đệm êm đàn hồi, tối ưu cự ly dài</p>
                                </div>
                                <span class="category-arrow">
                                    <v-icon size="18">mdi-arrow-top-right</v-icon>
                                </span>
                            </div>
                        </article>

                        <!-- Category 02: TẬP LUYỆN -->
                        <article
                            class="category-card"
                            @click="router.push({ path: PATH.SHOES, query: { mucDichChayId: 'md3' } })"
                        >
                            <div class="category-media">
                                <span class="category-index-tag">02 // GYM &amp; TRAINING</span>
                                <img :src="shoe2Img" alt="Tập luyện" class="category-shoe-img" />
                            </div>
                            <div class="category-caption">
                                <div>
                                    <h3 class="category-title">TẬP LUYỆN</h3>
                                    <p class="category-desc">Khung đế vững chắc, ổn định đa hướng</p>
                                </div>
                                <span class="category-arrow">
                                    <v-icon size="18">mdi-arrow-top-right</v-icon>
                                </span>
                            </div>
                        </article>

                        <!-- Category 03: CHẠY TỐC ĐỘ -->
                        <article
                            class="category-card"
                            @click="router.push({ path: PATH.SHOES, query: { mucDichChayId: 'md2' } })"
                        >
                            <div class="category-media">
                                <span class="category-index-tag">03 // TEMPO &amp; RACE</span>
                                <img :src="shoe3Img" alt="Chạy tốc độ" class="category-shoe-img" />
                            </div>
                            <div class="category-caption">
                                <div>
                                    <h3 class="category-title">CHẠY TỐC ĐỘ</h3>
                                    <p class="category-desc">Siêu nhẹ, hoàn trả lực tức thì</p>
                                </div>
                                <span class="category-arrow">
                                    <v-icon size="18">mdi-arrow-top-right</v-icon>
                                </span>
                            </div>
                        </article>
                    </div>
                </div>
            </section>

            <!-- 4. FEATURED PRODUCTS GALLERY (02 / DANH MỤC NỔI BẬT) -->
            <section class="sw-section-band sw-section-band--surface">
                <div class="sw-container">
                    <div class="section-heading-row">
                        <div>
                            <span class="sw-kicker">02 / DANH MỤC NỔI BẬT</span>
                            <h2 class="section-heading">Sản phẩm nổi bật</h2>
                        </div>
                        <div class="product-filters-tabs" role="tablist" aria-label="Bộ lọc sản phẩm nổi bật">
                            <button
                                type="button"
                                role="tab"
                                :aria-selected="activeTab === 'MỚI NHẤT'"
                                class="filter-tab-item"
                                :class="{ active: activeTab === 'MỚI NHẤT' }"
                                @click="activeTab = 'MỚI NHẤT'"
                            >
                                MỚI NHẤT
                            </button>
                            <button
                                type="button"
                                role="tab"
                                :aria-selected="activeTab === 'BÁN CHẠY'"
                                class="filter-tab-item"
                                :class="{ active: activeTab === 'BÁN CHẠY' }"
                                @click="activeTab = 'BÁN CHẠY'"
                            >
                                BÁN CHẠY
                            </button>
                            <button
                                type="button"
                                role="tab"
                                :aria-selected="activeTab === 'ĐANG GIẢM GIÁ'"
                                class="filter-tab-item"
                                :class="{ active: activeTab === 'ĐANG GIẢM GIÁ' }"
                                @click="activeTab = 'ĐANG GIẢM GIÁ'"
                            >
                                ĐANG GIẢM GIÁ
                            </button>
                        </div>
                    </div>

                    <!-- Products Grid -->
                    <div v-if="displayedProducts.length > 0" class="products-grid-row">
                        <article
                            v-for="product in displayedProducts"
                            :key="product.id"
                            class="product-card-custom"
                            @click="navigateToProduct(product.id)"
                        >
                            <!-- Gallery Stage -->
                            <div class="card-image-box">
                                <img
                                    :src="product.hinhAnh || getDeterministicFallback(product.id)"
                                    :alt="product.tenSanPham"
                                    class="product-card-img"
                                    referrerpolicy="no-referrer"
                                    loading="lazy"
                                    decoding="async"
                                    @error="(e) => handleImageError(e, product.id)"
                                />

                                <!-- Sharp Swiss Badges -->
                                <div v-if="product.phanTramGiam > 0" class="sale-tag-badge badge-discount">
                                    -{{ Math.round(product.phanTramGiam) }}%
                                </div>
                                <div v-else-if="product.badgeType === 'NEW'" class="sale-tag-badge badge-new">
                                    MỚI
                                </div>
                                <div v-else-if="product.badgeType === 'HOT'" class="sale-tag-badge badge-hot">
                                    BÁN CHẠY
                                </div>

                                <button
                                    type="button"
                                    class="favorite-heart-btn"
                                    :aria-label="isFavorite(product.id) ? 'Bỏ khỏi yêu thích' : 'Thêm vào yêu thích'"
                                    @click.stop="(e) => toggleFavorite(product.id, e)"
                                >
                                    <v-icon :color="isFavorite(product.id) ? '#dc2626' : '#3a3835'" size="18">
                                        {{ isFavorite(product.id) ? 'mdi-heart' : 'mdi-heart-outline' }}
                                    </v-icon>
                                </button>
                            </div>

                            <!-- Info Section -->
                            <div class="card-details-box">
                                <div class="brand-meta-row">
                                    <span class="product-brand-tag">{{ product.tenThuongHieu }}</span>
                                    <span v-if="product.tenDotGiamGia" class="category-sub-chip chip-discount">
                                        {{ product.tenDotGiamGia }}
                                    </span>
                                    <span v-else-if="product.phanTramGiam > 0" class="category-sub-chip chip-discount">
                                        ƯU ĐÃI
                                    </span>
                                </div>

                                <h3 class="product-name-title">{{ product.tenSanPham }}</h3>

                                <div
                                    class="d-flex align-center justify-space-between mb-2 text-caption text-slate-500"
                                    v-if="product.daBan > 0 || product.diemDanhGia > 0"
                                >
                                    <span class="d-inline-flex align-center font-weight-bold" style="color: #3a3835" v-if="product.diemDanhGia > 0">
                                        <v-icon size="13" color="#4a7c59" class="mr-1">mdi-star</v-icon>
                                        {{ product.diemDanhGia }}
                                    </span>
                                    <span class="sw-mono-num" v-if="product.daBan > 0">Đã bán {{ product.daBan }}</span>
                                </div>

                                <div class="price-section-row">
                                    <span class="current-price-text" :class="{ 'text-discount-accent': product.phanTramGiam > 0 }">
                                        {{ formatPrice(product.giaBanThapNhat) }}
                                    </span>
                                    <span v-if="product.phanTramGiam > 0 && product.giaGoc" class="old-price-text">
                                        {{ formatPrice(product.giaGoc) }}
                                    </span>
                                </div>
                            </div>
                        </article>
                    </div>

                    <div v-else class="no-products-placeholder">
                        <span class="sw-index mb-2">DANH MỤC ĐANG CẬP NHẬT</span>
                        <p class="placeholder-text">{{ noProductsMessage }}</p>
                        <button type="button" class="sw-btn sw-btn--outline sw-btn--sm mt-4" @click="router.push(PATH.SHOES)">
                            Xem toàn bộ cửa hàng →
                        </button>
                    </div>
                </div>
            </section>

            <!-- 5. SWISS ARCHITECTURAL AI FIT ENGINE EDITORIAL BAND (03 / AEROSTRIDE LAB) -->
            <section class="sw-lab-band">
                <div class="sw-container">
                    <div class="sw-lab-grid">
                        <div class="sw-lab-left">
                            <span class="sw-kicker">03 / AEROSTRIDE LAB — AI FIT ENGINE</span>
                            <h2 class="sw-lab-title">
                                Chưa biết đôi nào hợp dáng chân của bạn<span class="hero-dot">?</span>
                            </h2>
                            <p class="sw-lab-desc">
                                Trả lời nhanh 4 câu hỏi về mục đích vận động, dáng bàn chân và cự ly chạy. Hệ thống AI sẽ đề xuất chính xác đôi giày tối ưu nhất cho bạn trong 30 giây.
                            </p>
                            <div class="sw-lab-actions">
                                <button type="button" class="sw-btn sw-btn--primary" @click="router.push(PATH.AI_RECOMMEND)">
                                    <span>Bắt đầu tư vấn AI</span>
                                    <v-icon size="16">mdi-arrow-right</v-icon>
                                </button>
                                <button type="button" class="sw-btn sw-btn--outline" @click="router.push(PATH.VOUCHERS)">
                                    Kho mã giảm giá
                                </button>
                            </div>
                        </div>

                        <div class="sw-lab-steps">
                            <div class="sw-lab-step">
                                <span class="lab-step-num">01</span>
                                <div>
                                    <h3 class="lab-step-title">Mục đích sử dụng</h3>
                                    <p class="lab-step-text">Chạy bộ đường dài, tập gym đa năng, tốc độ hay đi lại hằng ngày.</p>
                                </div>
                            </div>
                            <div class="sw-lab-step">
                                <span class="lab-step-num">02</span>
                                <div>
                                    <h3 class="lab-step-title">Phân tích đệm &amp; form chân</h3>
                                    <p class="lab-step-text">Cân bằng độ êm, hỗ trợ vòm chân và trọng lượng đế theo thể trạng.</p>
                                </div>
                            </div>
                            <div class="sw-lab-step">
                                <span class="lab-step-num">03</span>
                                <div>
                                    <h3 class="lab-step-title">Đề xuất chuẩn xác kèm size sẵn kho</h3>
                                    <p class="lab-step-text">Lọc ngay các mẫu chính hãng còn hàng đúng ngân sách của bạn.</p>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </section>

            <!-- 6. Main Footer -->
            <MainFooter />
        </main>

        <!-- Customer Chat Overlay -->
        <CustomerChat v-if="!isLoading" />
    </div>
</template>

<style scoped lang="scss">
.landing-page-root {
    background: var(--sw-bg, #f7f5f0);
    min-height: 100vh;
    font-family: 'Inter', sans-serif;
    color: var(--sw-title, #3a3835);
    overflow-x: hidden;
}

.main-content-flow {
    display: flex;
    flex-direction: column;
    width: 100%;
}

.header-spacing {
    height: var(--sw-header-offset, 109px);

    @media (max-width: 960px) {
        height: var(--sw-header-offset-mobile, 105px);
    }
}

/* ── 1. SWISS ARCHITECTURAL HERO SPLIT ───────────────────────────────── */
.sw-hero-band {
    background: var(--sw-bg, #f7f5f0);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.sw-hero-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
    min-height: 550px;
    border-left: 1px solid var(--sw-border, #e6e1d8);
    border-right: 1px solid var(--sw-border, #e6e1d8);
}

.sw-hero-left {
    padding: 52px 48px 40px;
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    border-right: 1px solid var(--sw-border, #e6e1d8);
    background: var(--sw-bg, #f7f5f0);
}

.sw-hero-meta-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 24px;
}

.sw-hero-edition {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.12em;
    color: var(--sw-muted, #64748b);
    padding: 4px 8px;
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
}

.hero-title {
    font-family: 'Be Vietnam Pro', 'Inter', sans-serif;
    font-size: clamp(2rem, 2.85vw, 2.72rem);
    font-weight: 900;
    line-height: 1.1;
    color: var(--sw-title, #3a3835);
    letter-spacing: -0.035em;
    margin: 0 0 20px;
}

.hero-dot {
    color: var(--sw-accent, #4a7c59);
}

.hero-subtitle {
    font-size: 15.5px;
    line-height: 1.65;
    color: var(--sw-ink-2, #475569);
    max-width: 500px;
    margin: 0 0 32px;
}

.hero-actions-row {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
    margin-bottom: 40px;
}

.sw-hero-specs {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    border-top: 1px solid var(--sw-border, #e6e1d8);
    margin: 0 -48px -40px;
}

.sw-hero-spec-cell {
    padding: 18px 24px;
    display: flex;
    flex-direction: column;
    gap: 4px;
    border-right: 1px solid var(--sw-border, #e6e1d8);
    background: #ffffff;
    text-align: left;

    &:last-child {
        border-right: none;
    }

    &--action {
        border-top: none;
        border-bottom: none;
        border-left: none;
        cursor: pointer;
        transition: background-color 0.18s ease;

        &:hover {
            background: var(--sw-accent-soft, #edf5f0);
        }
    }
}

.spec-code {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    color: #64748b;
}

.spec-val {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 13px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);

    &--accent {
        color: var(--sw-accent, #4a7c59);
    }
}

/* Right 3D Studio Stage (Crisp Cool Stone Studio — zero black) */
.sw-hero-stage {
    position: relative;
    background: var(--sw-surface, #f1ede5);
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    overflow: hidden;
    min-height: 510px;
}

.stage-grid-bg {
    position: absolute;
    inset: 0;
    background-image:
        linear-gradient(to right, rgba(58, 56, 53, 0.05) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(58, 56, 53, 0.05) 1px, transparent 1px);
    background-size: 40px 40px;
    pointer-events: none;
}

.stage-watermark {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: clamp(3.5rem, 6vw, 5.5rem);
    font-weight: 900;
    font-style: italic;
    letter-spacing: 0.04em;
    color: rgba(58, 56, 53, 0.05);
    white-space: nowrap;
    pointer-events: none;
    user-select: none;
}

.stage-top-bar {
    position: relative;
    z-index: 2;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 24px;
    background: rgba(255, 255, 255, 0.85);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.stage-live-pill {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 10.5px;
    font-weight: 700;
    letter-spacing: 0.12em;
    color: var(--sw-title, #3a3835);
}

.stage-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: var(--sw-accent, #4a7c59);
    box-shadow: 0 0 0 3px rgba(74, 124, 89, 0.22);
}

.stage-model-id {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10.5px;
    font-weight: 600;
    letter-spacing: 0.1em;
    color: #64748b;
}

.shoe-model-container {
    position: relative;
    z-index: 3;
    flex: 1;
    width: 100%;
    min-height: 360px;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 12px 24px;
}

.shoe-element-3d {
    width: 100%;
    height: 380px;
    outline: none;
    --poster-color: transparent;
}

.fallback-shoe-img {
    width: 82%;
    max-height: 320px;
    object-fit: contain;
}

.stage-bottom-bar {
    position: relative;
    z-index: 2;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 14px 24px;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    background: rgba(255, 255, 255, 0.9);
}

.stage-hint {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    color: var(--sw-ink-2, #475569);
}

.stage-cta-link {
    background: none;
    border: none;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--sw-accent, #4a7c59);
    cursor: pointer;

    &:hover {
        color: var(--sw-accent-hover, #3b6648);
    }
}

/* ── 2. SWISS TRUST SPEC STRIP ───────────────────────────────────────── */
.sw-trust-band {
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.features-grid-bar {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    border-left: 1px solid var(--sw-border, #e6e1d8);
    border-right: 1px solid var(--sw-border, #e6e1d8);
}

.feature-item {
    display: flex;
    align-items: flex-start;
    gap: 14px;
    padding: 24px 22px;
    border-right: 1px solid var(--sw-border, #e6e1d8);
    background: var(--sw-surface, #f1ede5);

    &:last-child {
        border-right: none;
    }
}

.feature-idx {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    color: var(--sw-accent, #4a7c59);
    padding-top: 2px;
}

.feature-body {
    display: flex;
    flex-direction: column;
    gap: 4px;
}

.feature-head {
    display: flex;
    align-items: center;
    gap: 8px;
}

.feature-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 13.5px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
}

.feature-desc {
    font-size: 12px;
    line-height: 1.5;
    color: #64748b;
}

/* ── SHARED SECTION BANDS ────────────────────────────────────────────── */
.sw-section-band {
    padding: 72px 0;
    background: var(--sw-bg, #f7f5f0);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);

    &--surface {
        background: var(--sw-surface, #f1ede5);
    }
}

.section-heading-row {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 20px;
    flex-wrap: wrap;
    margin-bottom: 32px;
}

.section-heading {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: clamp(1.55rem, 2.4vw, 2.15rem);
    font-weight: 800;
    letter-spacing: -0.03em;
    color: var(--sw-title, #3a3835);
    margin: 8px 0 0;
    line-height: 1.12;
}

/* ── 3. EDITORIAL CATEGORY MATRIX ────────────────────────────────────── */
.categories-grid-row {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 20px;
}

.category-card {
    background: #ffffff;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    overflow: hidden;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    transition: border-color 0.2s ease, transform 0.2s ease;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        transform: translateY(-2px);

        .category-shoe-img {
            transform: scale(1.06);
        }

        .category-arrow {
            background: var(--sw-accent, #4a7c59);
            border-color: var(--sw-accent, #4a7c59);
            color: #ffffff;
        }
    }
}

.category-media {
    position: relative;
    height: 240px;
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    overflow: hidden;
}

.category-index-tag {
    position: absolute;
    top: 14px;
    left: 14px;
    z-index: 2;
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.1em;
    color: var(--sw-title, #3a3835);
    background: rgba(255, 255, 255, 0.94);
    border: 1px solid var(--sw-border, #e6e1d8);
    padding: 4px 8px;
    border-radius: 2px;
}

.category-shoe-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
    transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1);
}

.category-caption {
    padding: 20px 22px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
}

.category-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 1.15rem;
    font-weight: 800;
    letter-spacing: 0.02em;
    color: var(--sw-title, #3a3835);
    margin: 0 0 4px;
}

.category-desc {
    font-size: 13px;
    color: #64748b;
    margin: 0;
}

.category-arrow {
    width: 38px;
    height: 38px;
    border-radius: 2px;
    border: 1px solid var(--sw-border, #e6e1d8);
    display: flex;
    align-items: center;
    justify-content: center;
    color: var(--sw-title, #3a3835);
    flex-shrink: 0;
    transition: all 0.18s ease;
}

/* ── 4. FEATURED PRODUCTS GALLERY ────────────────────────────────────── */
.product-filters-tabs {
    display: inline-flex;
    align-items: center;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    background: #ffffff;
    overflow: hidden;
}

.filter-tab-item {
    border: none;
    background: transparent;
    padding: 10px 18px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    color: var(--sw-ink-2, #475569);
    cursor: pointer;
    border-right: 1px solid var(--sw-border, #e6e1d8);
    transition: background-color 0.16s ease, color 0.16s ease;

    &:last-child {
        border-right: none;
    }

    &:hover {
        color: var(--sw-accent, #4a7c59);
        background: var(--sw-accent-soft, #edf5f0);
    }

    &.active {
        background: var(--sw-accent, #4a7c59);
        color: #ffffff;
    }
}

.products-grid-row {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 20px;
}

.product-card-custom {
    background: #ffffff;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    overflow: hidden;
    cursor: pointer;
    display: flex;
    flex-direction: column;
    transition: border-color 0.2s ease, transform 0.2s ease;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        transform: translateY(-2px);

        .product-card-img {
            transform: scale(1.05);
        }
    }
}

.card-image-box {
    position: relative;
    aspect-ratio: 4 / 3;
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    overflow: hidden;
}

.product-card-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
    transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}

.sale-tag-badge {
    position: absolute;
    top: 10px;
    left: 10px;
    padding: 4px 8px;
    border-radius: 2px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: #ffffff;

    &.badge-discount {
        background: var(--sw-accent, #4a7c59);
    }

    &.badge-new {
        background: var(--sw-title, #3a3835);
    }

    &.badge-hot {
        background: var(--sw-accent, #4a7c59);
    }
}

.favorite-heart-btn {
    position: absolute;
    top: 10px;
    right: 10px;
    width: 34px;
    height: 34px;
    border-radius: 2px;
    border: 1px solid var(--sw-border, #e6e1d8);
    background: rgba(255, 255, 255, 0.94);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: border-color 0.16s ease, background-color 0.16s ease;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        background: #ffffff;
    }
}

.card-details-box {
    padding: 16px 18px 18px;
    display: flex;
    flex-direction: column;
    flex: 1;
}

.brand-meta-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 6px;
}

.product-brand-tag {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10.5px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: #64748b;
}

.category-sub-chip {
    font-family: 'JetBrains Mono', monospace;
    font-size: 9.5px;
    font-weight: 700;
    padding: 2px 6px;
    border-radius: 2px;

    &.chip-discount {
        background: var(--sw-accent-soft, #edf5f0);
        color: var(--sw-accent, #4a7c59);
        border: 1px solid var(--sw-accent-border, #c5dec9);
    }
}

.product-name-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 14.5px;
    font-weight: 700;
    line-height: 1.35;
    color: var(--sw-title, #3a3835);
    margin: 0 0 10px;
    min-height: 40px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.price-section-row {
    margin-top: auto;
    display: flex;
    align-items: baseline;
    gap: 10px;
    padding-top: 10px;
    border-top: 1px solid #f1f5f9;
}

.current-price-text {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 15px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);

    &.text-discount-accent {
        color: var(--sw-accent, #4a7c59);
    }
}

.old-price-text {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 12px;
    color: #94a3b8;
    text-decoration: line-through;
}

.no-products-placeholder {
    background: #ffffff;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    padding: 56px 24px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
}

.placeholder-text {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 15px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    margin: 4px 0 0;
}

/* ── 5. SWISS ARCHITECTURAL AI FIT LAB BAND (Light Stone + Terracotta) ─ */
.sw-lab-band {
    background: #ffffff;
    color: var(--sw-title, #3a3835);
    padding: 72px 0;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.sw-lab-grid {
    display: grid;
    grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
    gap: 48px;
    align-items: center;
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    border-left: 4px solid var(--sw-accent, #4a7c59);
    padding: 48px;
    border-radius: 2px;

    @media (max-width: 768px) {
        padding: 28px 20px;
    }
}

.sw-lab-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: clamp(1.65rem, 2.7vw, 2.35rem);
    font-weight: 800;
    letter-spacing: -0.03em;
    line-height: 1.12;
    color: var(--sw-title, #3a3835);
    margin: 12px 0 16px;
}

.sw-lab-desc {
    font-size: 15px;
    line-height: 1.68;
    color: var(--sw-ink-2, #475569);
    max-width: 520px;
    margin: 0 0 28px;
}

.sw-lab-actions {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}

.sw-lab-steps {
    display: flex;
    flex-direction: column;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    background: #ffffff;
}

.sw-lab-step {
    display: flex;
    align-items: flex-start;
    gap: 18px;
    padding: 20px 24px;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);

    &:last-child {
        border-bottom: none;
    }
}

.lab-step-num {
    font-family: 'JetBrains Mono', monospace;
    font-size: 13px;
    font-weight: 700;
    color: var(--sw-accent, #4a7c59);
    background: var(--sw-accent-soft, #edf5f0);
    padding: 4px 8px;
    border: 1px solid var(--sw-accent-border, #c5dec9);
    border-radius: 2px;
    flex-shrink: 0;
}

.lab-step-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 14.5px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    margin: 0 0 4px;
}

.lab-step-text {
    font-size: 13px;
    line-height: 1.55;
    color: var(--sw-ink-2, #475569);
    margin: 0;
}

/* ── RESPONSIVE ──────────────────────────────────────────────────────── */
@media (max-width: 1120px) {
    .sw-hero-grid {
        grid-template-columns: 1fr;
    }

    .sw-hero-left {
        border-right: none;
        border-bottom: 1px solid #e2e8f0;
        padding: 40px 28px 32px;
    }

    .sw-hero-specs {
        margin: 0 -28px -32px;
    }

    .sw-hero-stage {
        min-height: 380px;
    }

    .shoe-element-3d {
        height: 300px;
    }

    .features-grid-bar {
        grid-template-columns: repeat(2, 1fr);
    }

    .feature-item:nth-child(2) {
        border-right: none;
    }

    .feature-item:nth-child(1),
    .feature-item:nth-child(2) {
        border-bottom: 1px solid #e2e8f0;
    }

    .products-grid-row {
        grid-template-columns: repeat(3, 1fr);
    }

    .sw-lab-grid {
        grid-template-columns: 1fr;
        gap: 32px;
    }
}

@media (max-width: 768px) {
    .sw-hero-grid {
        border-left: none;
        border-right: none;
    }

    .sw-hero-left {
        padding: 28px 0 24px;
    }

    .sw-hero-specs {
        margin: 0;
        grid-template-columns: 1fr;
        border: 1px solid #e2e8f0;
    }

    .sw-hero-spec-cell {
        border-right: none;
        border-bottom: 1px solid #e2e8f0;
        padding: 14px 16px;

        &:last-child {
            border-bottom: none;
        }
    }

    .hero-actions-row {
        margin-bottom: 24px;
    }

    .hero-actions-row .sw-btn {
        flex: 1 1 auto;
        min-height: 44px;
        padding: 0 18px;
    }

    .sw-hero-stage {
        min-height: 320px;
        margin-bottom: 24px;
    }

    .shoe-model-container {
        min-height: 230px;
    }

    .shoe-element-3d {
        height: 230px;
    }

    .stage-bottom-bar {
        flex-direction: column;
        align-items: flex-start;
    }

    .features-grid-bar {
        grid-template-columns: 1fr;
        border-left: none;
        border-right: none;
    }

    .feature-item {
        border-right: none !important;
        border-bottom: 1px solid #e2e8f0;
        padding: 18px 0;

        &:last-child {
            border-bottom: none;
        }
    }

    .sw-section-band {
        padding: 48px 0;
    }

    .categories-grid-row {
        grid-template-columns: 1fr;
        gap: 16px;
    }

    .category-media {
        height: 200px;
    }

    .product-filters-tabs {
        width: 100%;
    }

    .filter-tab-item {
        flex: 1;
        padding: 10px 8px;
        font-size: 10px;
    }

    .products-grid-row {
        grid-template-columns: repeat(2, 1fr);
        gap: 12px;
    }

    .card-details-box {
        padding: 12px;
    }

    .product-name-title {
        font-size: 13px;
        min-height: 36px;
    }

    .current-price-text {
        font-size: 13.5px;
    }

    .sw-lab-band {
        padding: 48px 0;
    }
}
</style>
