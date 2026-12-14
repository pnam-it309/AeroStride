<script setup>
import { ref, onMounted, onUnmounted, watch, computed, nextTick } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import { dichVuSanPhamPublic } from '@/services/public/dichVuSanPhamPublic';
import { useSeoMeta } from '@/composables/useSeoMeta';
import { dichVuFile } from '@/services/core/dichVuFile';
import shoe1Img from '@/assets/images/products/cat_running.jpg';
import shoe2Img from '@/assets/images/products/cat_training.jpg';
import shoe3Img from '@/assets/images/products/cat_speed.jpg';
import shoe4Img from '@/assets/images/products/s4.jpg';
import shoe5Img from '@/assets/images/products/s7.jpg';
import shoe6Img from '@/assets/images/products/s11.jpg';

const FALLBACK_SHOES = [shoe4Img, shoe5Img, shoe6Img, shoe1Img, shoe2Img, shoe3Img];
const DEFAULT_SHOE_IMAGE = shoe4Img;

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
const route = useRoute();
const loading = ref(false);

const filters = ref([]);
const products = ref([]);
const imageFallbacks = ref({});

const handleImageError = (e, productId) => {
    const target = e?.target || (e && e.tagName ? e : null);
    if (!target) return;
    if (target.getAttribute('data-fallback') === 'true') return;
    target.setAttribute('data-fallback', 'true');
    const fallback = getDeterministicFallback(productId);
    target.src = fallback;
    if (productId) {
        imageFallbacks.value[productId] = fallback;
    }
};
const totalElements = ref(0);
const currentPage = ref(1);
const pageSize = ref(12);

const cleanSearchValue = (v) => {
    if (v === null || v === undefined || v === '' || v === 'null' || v === 'undefined') {
        return null;
    }
    return v;
};

const searchParams = ref({
    keyword: route.query.keyword || '',
    thuongHieuId: route.query.thuongHieuId || null,
    chatLieuId: route.query.chatLieuId || null,
    xuatXuId: route.query.xuatXuId || null,
    mucDichChayIds: [],
    gioiTinhKhachHang: route.query.gioiTinhKhachHang || null,
    sortBy: route.query.sortBy || 'newest',
    minGia: null,
    maxGia: null,
    kichThuoc: null
});

// Additional interactive filters from the wireframe
const priceRange = ref(null); // 'under2', '2to3', '3to4', 'over4'
const priceRangeOptions = [
    { title: '0 - 500.000đ', value: '0to500k' },
    { title: '500.000đ - 1.000.000đ', value: '500kto1M' },
    { title: '1.000.000đ - 2.000.000đ', value: '1Mto2M' },
    { title: '2.000.000đ - 3.000.000đ', value: '2Mto3M' },
    { title: '3.000.000đ - 4.000.000đ', value: '3Mto4M' },
    { title: '4.000.000đ - 5.000.000đ', value: '4Mto5M' },
    { title: '5.000.000đ - 6.000.000đ', value: '5Mto6M' },
    { title: '6.000.000đ - 7.000.000đ', value: '6Mto7M' },
    { title: 'Trên 7.000.000đ', value: 'over7M' }
];
const selectedSizes = ref([]);
const sizeList = ['36', '37', '38', '39', '40', '41', '42', '43', '44'];

// Watch price range options to update query parameters
watch(priceRange, (newRange) => {
    if (newRange === '0to500k') {
        searchParams.value.minGia = 0;
        searchParams.value.maxGia = 500000;
    } else if (newRange === '500kto1M') {
        searchParams.value.minGia = 500000;
        searchParams.value.maxGia = 1000000;
    } else if (newRange === '1Mto2M') {
        searchParams.value.minGia = 1000000;
        searchParams.value.maxGia = 2000000;
    } else if (newRange === '2Mto3M') {
        searchParams.value.minGia = 2000000;
        searchParams.value.maxGia = 3000000;
    } else if (newRange === '3Mto4M') {
        searchParams.value.minGia = 3000000;
        searchParams.value.maxGia = 4000000;
    } else if (newRange === '4Mto5M') {
        searchParams.value.minGia = 4000000;
        searchParams.value.maxGia = 5000000;
    } else if (newRange === '5Mto6M') {
        searchParams.value.minGia = 5000000;
        searchParams.value.maxGia = 6000000;
    } else if (newRange === '6Mto7M') {
        searchParams.value.minGia = 6000000;
        searchParams.value.maxGia = 7000000;
    } else if (newRange === 'over7M') {
        searchParams.value.minGia = 7000000;
        searchParams.value.maxGia = null;
    } else {
        searchParams.value.minGia = null;
        searchParams.value.maxGia = null;
    }
    handleFilterChange();
});

// Watch size selection to update query parameters (multi-select: support multiple sizes)
watch(
    selectedSizes,
    (newSizes) => {
        searchParams.value.kichThuocs = newSizes.length > 0 ? [...newSizes] : [];
        searchParams.value.kichThuoc = newSizes.length > 0 ? newSizes.join(',') : null;
        handleFilterChange();
    },
    { deep: true }
);

// Map backend filter categories dynamically
const brandList = computed(() => {
    const group = filters.value.find((f) => f.key === 'thuongHieuId');
    return group ? group.items : [];
});

const purposeList = computed(() => {
    const group = filters.value.find((f) => f.key === 'mucDichChayId');
    return group ? group.items : [];
});

const fetchFilters = async () => {
    try {
        const data = await dichVuSanPhamPublic.layBoLoc();
        filters.value = [
            { title: 'Thương hiệu', key: 'thuongHieuId', items: data?.thuongHieus || [] },
            { title: 'Chất liệu', key: 'chatLieuId', items: data?.chatLieus || [] },
            { title: 'Xuất xứ', key: 'xuatXuId', items: data?.xuatXus || [] },
            { title: 'Mục đích', key: 'mucDichChayId', items: data?.mucDichChays || [] },
            {
                title: 'Giới tính',
                key: 'gioiTinhKhachHang',
                items: (data?.gioiTinhKhachHangs || []).filter((g) => g !== 'TRE_EM').map((g) => ({ id: g, ten: translateGender(g) }))
            }
        ];
    } catch (error) {
        console.error('Error fetching filters:', error);
    }
};

const renderKey = ref(0);
let debounceTimer = null;

const fetchProducts = async () => {
    loading.value = true;
    try {
        const params = {
            page: currentPage.value - 1,
            size: pageSize.value
        };

        Object.keys(searchParams.value).forEach((key) => {
            const val = searchParams.value[key];
            // Handle arrays (mucDichChayIds, kichThuocs, etc.)
            if (Array.isArray(val)) {
                if (val.length > 0) {
                    params[key] = val.join(',');
                }
                return;
            }
            const cleanVal = cleanSearchValue(val);
            if (cleanVal !== null) {
                params[key] = cleanVal;
            }
        });

        const response = await dichVuSanPhamPublic.layDanhSachSanPham(params);
        products.value = response?.content || [];
        totalElements.value = response?.totalElements || 0;
        renderKey.value++;
    } catch (error) {
        console.error('Error fetching products:', error);
    } finally {
        loading.value = false;
    }
};

const debouncedFetchProducts = () => {
    clearTimeout(debounceTimer);
    debounceTimer = setTimeout(() => {
        void fetchProducts();
    }, 200);
};

const onPageChange = () => {
    void fetchProducts();
    window.scrollTo({ top: 0, behavior: 'smooth' });
};

const handleFilterChange = () => {
    currentPage.value = 1;
    debouncedFetchProducts();
};

const resetFilters = () => {
    searchParams.value = {
        keyword: '',
        thuongHieuId: null,
        chatLieuId: null,
        xuatXuId: null,
        mucDichChayIds: [],
        gioiTinhKhachHang: null,
        sortBy: 'newest',
        minGia: null,
        maxGia: null,
        kichThuoc: null,
        kichThuocs: []
    };
    priceRange.value = null;
    selectedSizes.value = [];
    currentPage.value = 1;
    router.replace({ path: route.path, query: {} });
    void fetchProducts();
};

// SEO Setup
const { setSeoMeta } = useSeoMeta();
const updateSeo = () => {
    setSeoMeta({
        title: `Tất Cả Giày Thể Thao (${totalElements.value} sản phẩm)`,
        description: `Khám phá ${totalElements.value}+ đôi giày thể thao chính hãng tại AeroStride. Lọc theo thương hiệu, màu sắc, kích thước. Giao hàng nhanh, đổi trả miễn phí.`,
        url: window.location.origin + '/shoes'
    });
};

onMounted(() => {
    if (route.query.kichThuoc) {
        selectedSizes.value = String(route.query.kichThuoc)
            .split(',')
            .map((s) => s.trim())
            .filter(Boolean);
    }
    void fetchFilters();
    void fetchProducts().then(() => nextTick(updateSeo));
    updateFavoriteIds();
    window.addEventListener('favorites-updated', updateFavoriteIds);
});

onUnmounted(() => {
    window.removeEventListener('favorites-updated', updateFavoriteIds);
});

watch(totalElements, () => {
    updateSeo();
});

watch(
    () => route.query,
    (newQuery) => {
        searchParams.value = { ...searchParams.value, ...newQuery };
        if (newQuery.kichThuoc) {
            selectedSizes.value = String(newQuery.kichThuoc)
                .split(',')
                .map((s) => s.trim())
                .filter(Boolean);
        }
        void fetchProducts();
    }
);

// Image Path Resolver
const isAbsoluteUrl = (v) =>
    typeof v !== 'string' ||
    /^(https?:)?\/\//i.test(v) ||
    v.startsWith('data:') ||
    v.startsWith('blob:') ||
    (v.startsWith('/') && !v.startsWith('/uploads/'));

import { isPlaceholderImageUrl } from '@/utils/imageDisplay';

const isInvalidImage = (v) => {
    if (!v || typeof v !== 'string') return true;
    return isPlaceholderImageUrl(v);
};

const resolveImg = (v) => {
    if (!v || isInvalidImage(v)) return '';
    if (typeof v !== 'string') return v;
    if (isAbsoluteUrl(v)) return v;
    return dichVuFile.layUrlFile(v);
};

const getImageUrl = (p) => {
    if (!p) return DEFAULT_SHOE_IMAGE;
    if (p.id && imageFallbacks.value[p.id]) {
        return imageFallbacks.value[p.id];
    }
    let raw = null;
    if (p.hinhAnh && !isInvalidImage(p.hinhAnh)) {
        raw = p.hinhAnh;
    }
    if (!raw && p.variants && p.variants.length > 0) {
        for (const v of p.variants) {
            const vImg = v.hinhAnh || (v.images && v.images.length > 0 ? v.images[0].duongDanAnh || v.images[0].hinhAnh : null);
            if (vImg && !isInvalidImage(vImg)) {
                raw = vImg;
                break;
            }
        }
    }
    if (!raw && p.images && p.images.length > 0) {
        for (const img of p.images) {
            const pImg = img.duongDanAnh || img.hinhAnh;
            if (pImg && !isInvalidImage(pImg)) {
                raw = pImg;
                break;
            }
        }
    }
    const resolved = resolveImg(raw);
    return resolved && !isInvalidImage(resolved) ? resolved : getDeterministicFallback(p.id || p.maSanPham);
};

const formatPrice = (price) => {
    if (!price) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const getProductPrice = (p) => {
    return p.giaBanThapNhat ?? p.giaBan ?? 0;
};

const getOldPrice = (p) => {
    if (p.giaGoc && Number(p.giaGoc) > Number(getProductPrice(p))) {
        return p.giaGoc;
    }
    return null;
};

const goToDetail = (id) => {
    router.push(`/product/${id}`);
};

const translateGender = (gender) => {
    const map = {
        NAM: 'Nam',
        NU: 'Nữ',
        TRE_EM: 'Trẻ em',
        UNISEX: 'Unisex'
    };
    return map[gender] || gender;
};

import { getFavoriteIds, toggleFavorite as toggleFavUtil } from '@/utils/favoritesUtil';

// Real-time synchronization of favorites count with the header
const favoriteIds = ref([]);
const updateFavoriteIds = () => {
    favoriteIds.value = getFavoriteIds();
};

const toggleFavorite = (productId, event) => {
    if (event) event.stopPropagation();
    toggleFavUtil(productId);
    updateFavoriteIds();
};

const isFavorite = (productId) => favoriteIds.value.includes(productId);

// Sorting Label computed helper
const activeSortLabel = computed(() => {
    if (searchParams.value.sortBy === 'newest') return 'Nổi bật';
    if (searchParams.value.sortBy === 'price_asc') return 'Giá: Thấp - Cao';
    if (searchParams.value.sortBy === 'price_desc') return 'Giá: Cao - Thấp';
    return 'Nổi bật';
});

// ── Mobile filter drawer ──────────────────────────────────────────────────────
const isMobileFilterOpen = ref(false);

const activeFilterCount = computed(() => {
    let count = 0;
    if (searchParams.value.thuongHieuId) count++;
    if (priceRange.value) count++;
    if (searchParams.value.mucDichChayIds && searchParams.value.mucDichChayIds.length > 0) count++;
    if (selectedSizes.value.length > 0) count++;
    return count;
});

const closeMobileFilter = () => {
    isMobileFilterOpen.value = false;
};
</script>

<template>
    <div class="shoe-listing-page sw-page min-vh-100">
        <!-- Global Header -->
        <MainHeader />

        <div class="header-spacing"></div>

        <!-- Unified Swiss Editorial Page Header -->
        <StorePageHeader
            kicker="01 // DANH MỤC SẢN PHẨM"
            title="Giày thể thao"
            :subtitle="`Khám phá ${totalElements} mẫu giày chính hãng tuyển chọn theo hiệu năng và phong cách.`"
            :breadcrumbs="[{ label: 'Giày thể thao' }]"
        >
            <template #right>
                <div class="title-row-actions">
                    <!-- Mobile: Filter trigger button -->
                    <button class="mobile-filter-btn" @click="isMobileFilterOpen = true">
                        <v-icon size="18">mdi-filter-variant</v-icon>
                        <span>Bộ lọc</span>
                        <span v-if="activeFilterCount > 0" class="filter-badge">{{ activeFilterCount }}</span>
                    </button>

                    <!-- Sort Dropdown -->
                    <v-menu offset-y>
                        <template v-slot:activator="{ props }">
                            <div class="custom-sort-card-btn" v-bind="props">
                                <span>Sắp xếp: {{ activeSortLabel }}</span>
                                <v-icon size="16" class="ml-2">mdi-chevron-down</v-icon>
                            </div>
                        </template>
                        <v-list class="sort-dropdown-menu">
                            <v-list-item
                                @click="
                                    searchParams.sortBy = 'newest';
                                    handleFilterChange();
                                "
                                class="sort-menu-item"
                            >
                                <v-list-item-title>Nổi bật</v-list-item-title>
                            </v-list-item>
                            <v-list-item
                                @click="
                                    searchParams.sortBy = 'price_asc';
                                    handleFilterChange();
                                "
                                class="sort-menu-item"
                            >
                                <v-list-item-title>Giá: Thấp - Cao</v-list-item-title>
                            </v-list-item>
                            <v-list-item
                                @click="
                                    searchParams.sortBy = 'price_desc';
                                    handleFilterChange();
                                "
                                class="sort-menu-item"
                            >
                                <v-list-item-title>Giá: Cao - Thấp</v-list-item-title>
                            </v-list-item>
                        </v-list>
                    </v-menu>
                </div>
            </template>
        </StorePageHeader>

        <v-container fluid class="main-catalog-container py-8">
            <v-row class="mt-2">
                <!-- Left Sidebar Filters — desktop only -->
                <v-col cols="12" md="3" lg="3" class="pr-4 desktop-filter-col">
                    <div class="sidebar-filter-panel">
                        <div class="filter-header-row mb-6">
                            <span class="filter-main-title">BỘ LỌC</span>
                            <span class="filter-reset-action" @click="resetFilters">Đặt lại</span>
                        </div>

                        <div class="filter-section-group mb-4">
                            <h4 class="filter-group-title">THƯƠNG HIỆU</h4>
                            <v-select
                                v-model="searchParams.thuongHieuId"
                                :items="brandList"
                                item-title="ten"
                                item-value="id"
                                placeholder="Tất cả thương hiệu"
                                variant="outlined"
                                density="compact"
                                clearable
                                hide-details
                                class="custom-filter-select"
                                @update:model-value="handleFilterChange"
                            ></v-select>
                        </div>

                        <div class="filter-section-group mb-6">
                            <h4 class="filter-group-title">KHOẢNG GIÁ</h4>
                            <v-select
                                v-model="priceRange"
                                :items="priceRangeOptions"
                                item-title="title"
                                item-value="value"
                                placeholder="Tất cả mức giá"
                                variant="outlined"
                                density="compact"
                                clearable
                                hide-details
                                class="custom-filter-select"
                            ></v-select>
                        </div>

                        <div class="filter-section-group mb-6">
                            <h4 class="filter-group-title">MỤC ĐÍCH</h4>
                            <div class="checkboxes-list">
                                <label v-for="purpose in purposeList" :key="purpose.id" class="checkbox-item-row">
                                    <input
                                        type="checkbox"
                                        :checked="searchParams.mucDichChayIds.includes(purpose.id)"
                                        @change="
                                            () => {
                                                const idx = searchParams.mucDichChayIds.indexOf(purpose.id);
                                                if (idx >= 0) {
                                                    searchParams.mucDichChayIds.splice(idx, 1);
                                                } else {
                                                    searchParams.mucDichChayIds.push(purpose.id);
                                                }
                                                handleFilterChange();
                                            }
                                        "
                                        class="custom-check-input"
                                    />
                                    <span class="checkbox-label-text">{{ purpose.ten }}</span>
                                </label>
                                <div v-if="purposeList.length === 0" class="empty-list-indicator">Không có mục đích</div>
                            </div>
                        </div>

                        <div class="filter-section-group">
                            <h4 class="filter-group-title">KÍCH CỠ</h4>
                            <div class="sizes-boxes-grid">
                                <div
                                    v-for="size in sizeList"
                                    :key="size"
                                    class="size-box-cell"
                                    :class="{ active: selectedSizes.includes(size) }"
                                    @click="
                                        () => {
                                            const idx = selectedSizes.indexOf(size);
                                            if (idx >= 0) {
                                                selectedSizes.splice(idx, 1);
                                            } else {
                                                selectedSizes.push(size);
                                            }
                                        }
                                    "
                                >
                                    {{ size }}
                                </div>
                            </div>
                        </div>
                    </div>
                </v-col>

                <!-- Right Products Grid -->
                <v-col cols="12" md="9" lg="9">
                    <v-row v-if="products.length > 0" :key="'grid-' + renderKey" class="products-list-row">
                        <v-col
                            v-for="(p, index) in products"
                            :key="p.id + '-' + renderKey"
                            cols="6"
                            sm="4"
                            md="4"
                            lg="3"
                            class="product-col-item"
                            :style="{ '--item-idx': index }"
                        >
                            <div class="product-item-card animate-product-pop" @click="goToDetail(p.id)">
                                <div class="card-image-wrapper">
                                    <img
                                        :src="getImageUrl(p)"
                                        :alt="p.tenSanPham"
                                        class="card-shoe-img"
                                        loading="lazy"
                                        decoding="async"
                                        referrerpolicy="no-referrer"
                                        @error="(e) => handleImageError(e, p.id)"
                                    />
                                    <div v-if="p.phanTramGiam > 0" class="badge-label-new">-{{ p.phanTramGiam }}%</div>
                                    <div class="favorite-overlay-btn" @click.stop="(e) => toggleFavorite(p.id, e)">
                                        <v-icon :color="isFavorite(p.id) ? 'red' : 'grey-darken-1'" size="20">
                                            {{ isFavorite(p.id) ? 'mdi-heart' : 'mdi-heart-outline' }}
                                        </v-icon>
                                    </div>
                                </div>
                                <div class="card-info-wrapper">
                                    <span class="product-brand-badge">{{ p.tenThuongHieu || 'AEROSTRIDE' }}</span>
                                    <h4 class="product-name-title">{{ p.tenSanPham }}</h4>
                                    <div
                                        class="d-flex align-center justify-space-between mb-1 text-caption text-slate-500"
                                        v-if="p.daBan > 0 || p.diemDanhGia > 0"
                                    >
                                        <span
                                            class="d-inline-flex align-center font-weight-bold"
                                            style="color: #f59e0b"
                                            v-if="p.diemDanhGia > 0"
                                        >
                                            <v-icon size="13" color="amber" class="mr-0.5">mdi-star</v-icon>
                                            {{ p.diemDanhGia }}
                                        </span>
                                        <span class="text-caption text-grey" v-if="p.daBan > 0">Đã bán {{ p.daBan }}</span>
                                    </div>
                                    <div class="price-row-block">
                                        <span class="current-price-label">{{ formatPrice(getProductPrice(p)) }}</span>
                                        <span v-if="p.phanTramGiam > 0 && getOldPrice(p)" class="old-price-label">
                                            {{ formatPrice(getOldPrice(p)) }}
                                        </span>
                                    </div>
                                </div>
                            </div>
                        </v-col>
                    </v-row>

                    <div v-else-if="!loading" class="empty-state-card text-center py-16">
                        <v-icon size="64" color="grey-lighten-1">mdi-package-variant</v-icon>
                        <p class="text-h6 text-grey-darken-1 mt-4">Không tìm thấy sản phẩm nào.</p>
                    </div>

                    <div class="pagination-wrapper mt-12" v-if="totalElements > pageSize">
                        <v-pagination
                            v-model="currentPage"
                            :length="Math.ceil(totalElements / pageSize)"
                            :total-visible="5"
                            @update:model-value="onPageChange"
                            color="#4a7c59"
                            class="custom-nav-pagination"
                        ></v-pagination>
                    </div>
                </v-col>
            </v-row>
        </v-container>

        <!-- ── Mobile Filter Drawer ────────────────────────────────────────── -->
        <transition name="filter-overlay-fade">
            <div v-if="isMobileFilterOpen" class="mobile-filter-overlay" @click.self="closeMobileFilter">
                <transition name="filter-drawer-slide">
                    <div v-if="isMobileFilterOpen" class="mobile-filter-drawer">
                        <!-- Drawer header -->
                        <div class="mobile-filter-drawer-header">
                            <span class="filter-main-title">BỘ LỌC</span>
                            <div class="mobile-filter-header-actions">
                                <span class="filter-reset-action" @click="resetFilters">Đặt lại</span>
                                <button class="drawer-close-btn" @click="closeMobileFilter">
                                    <v-icon size="20">mdi-close</v-icon>
                                </button>
                            </div>
                        </div>

                        <!-- Scrollable filter content -->
                        <div class="mobile-filter-body">
                            <div class="filter-section-group mb-4">
                                <h4 class="filter-group-title">THƯƠNG HIỆU</h4>
                                <v-select
                                    v-model="searchParams.thuongHieuId"
                                    :items="brandList"
                                    item-title="ten"
                                    item-value="id"
                                    placeholder="Tất cả thương hiệu"
                                    variant="outlined"
                                    density="compact"
                                    clearable
                                    hide-details
                                    class="custom-filter-select"
                                    @update:model-value="handleFilterChange"
                                ></v-select>
                            </div>

                            <div class="filter-section-group mb-4">
                                <h4 class="filter-group-title">KHOẢNG GIÁ</h4>
                                <v-select
                                    v-model="priceRange"
                                    :items="priceRangeOptions"
                                    item-title="title"
                                    item-value="value"
                                    placeholder="Tất cả mức giá"
                                    variant="outlined"
                                    density="compact"
                                    clearable
                                    hide-details
                                    class="custom-filter-select"
                                ></v-select>
                            </div>

                            <div class="filter-section-group mb-4">
                                <h4 class="filter-group-title">MỤC ĐÍCH</h4>
                                <div class="checkboxes-list">
                                    <label v-for="purpose in purposeList" :key="purpose.id" class="checkbox-item-row">
                                        <input
                                            type="checkbox"
                                            :checked="searchParams.mucDichChayId === purpose.id"
                                            @change="
                                                searchParams.mucDichChayId = searchParams.mucDichChayId === purpose.id ? null : purpose.id;
                                                handleFilterChange();
                                            "
                                            class="custom-check-input"
                                        />
                                        <span class="checkbox-label-text">{{ purpose.ten }}</span>
                                    </label>
                                    <div v-if="purposeList.length === 0" class="empty-list-indicator">Không có mục đích</div>
                                </div>
                            </div>

                            <div class="filter-section-group mb-6">
                                <h4 class="filter-group-title">KÍCH CỠ</h4>
                                <div class="sizes-boxes-grid">
                                    <div
                                        v-for="size in sizeList"
                                        :key="size"
                                        class="size-box-cell"
                                        :class="{ active: selectedSize === size }"
                                        @click="selectedSize = selectedSize === size ? null : size"
                                    >
                                        {{ size }}
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- Drawer footer -->
                        <div class="mobile-filter-drawer-footer">
                            <button class="filter-apply-btn" @click="closeMobileFilter">Xem {{ totalElements }} sản phẩm</button>
                        </div>
                    </div>
                </transition>
            </div>
        </transition>

        <!-- Main Footer -->
        <MainFooter />

        <!-- Customer Chat Overlay -->
        <CustomerChat />
    </div>
</template>

<style scoped lang="scss">
.shoe-listing-page {
    background: #ffffff;
    min-height: 100vh;
    font-family: 'Inter', sans-serif;
    color: var(--sw-title, #3a3835);
}

/* ── Header spacing (matches MainHeader height at each breakpoint) ── */
.header-spacing {
    height: var(--sw-header-offset, 108px);

    @media (max-width: 960px) {
        height: var(--sw-header-offset-mobile, 92px);
    }
}

/* ── Container padding ────────────────────────────────────────────── */
.main-catalog-container {
    max-width: 1400px !important;
    margin: 0 auto;
    padding-left: 32px !important;
    padding-right: 32px !important;

    @media (max-width: 960px) {
        padding-left: 20px !important;
        padding-right: 20px !important;
    }
    @media (max-width: 600px) {
        padding-left: 16px !important;
        padding-right: 16px !important;
        padding-top: 16px !important;
        padding-bottom: 16px !important;
    }
}

.title-row-actions {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-shrink: 0;
}

/* ── Custom Sort button ────────────────────────────────────────────── */
.custom-sort-card-btn {
    background: #ffffff;
    border-radius: 2px;
    padding: 9px 16px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11.5px;
    font-weight: 600;
    letter-spacing: 0.04em;
    color: var(--sw-title, #3a3835);
    cursor: pointer;
    border: 1px solid var(--sw-border, #e6e1d8);
    display: flex;
    align-items: center;
    transition:
        border-color 0.16s,
        color 0.16s;
    white-space: nowrap;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        color: var(--sw-accent, #4a7c59);
    }

    @media (max-width: 480px) {
        padding: 8px 12px;
        font-size: 11px;
    }
}

.sort-dropdown-menu {
    border-radius: 2px;
    box-shadow: 0 10px 24px rgba(58, 56, 53, 0.08);
    border: 1px solid var(--sw-accent, #4a7c59);
}

.sort-menu-item {
    font-size: 13px;
    font-weight: 500;
    color: var(--sw-title, #3a3835);
    cursor: pointer;
    &:hover {
        background-color: var(--sw-accent-soft, #edf5f0);
        color: var(--sw-accent, #4a7c59);
    }
}

/* ── Mobile filter trigger button ──────────────────────────────────── */
.mobile-filter-btn {
    display: none;
    align-items: center;
    gap: 6px;
    background: var(--sw-accent, #4a7c59);
    border: 1px solid var(--sw-accent, #4a7c59);
    border-radius: 2px;
    padding: 9px 14px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11.5px;
    font-weight: 600;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: #ffffff;
    cursor: pointer;
    position: relative;
    transition: background-color 0.16s;

    &:hover {
        background: var(--sw-accent-hover, #3b6648);
        border-color: var(--sw-accent-hover, #3b6648);
    }

    @media (max-width: 959px) {
        display: flex;
    }
    @media (max-width: 480px) {
        padding: 8px 12px;
        font-size: 11px;
    }
}

.filter-badge {
    background: #ffffff;
    color: var(--sw-accent, #4a7c59);
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    min-width: 18px;
    height: 18px;
    border-radius: 2px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 0 5px;
}

.desktop-filter-col {
    @media (max-width: 959px) {
        display: none !important;
    }
}

/* ── Swiss Architectural Sidebar Filters ──────────────────────────── */
.sidebar-filter-panel {
    background: var(--sw-surface, #f1ede5);
    border-radius: 2px;
    padding: 22px;
    border: 1px solid var(--sw-border, #e6e1d8);
    position: sticky;
    top: 124px;
}

.filter-header-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    padding-bottom: 14px;
}

.filter-main-title {
    font-family: 'JetBrains Mono', monospace;
    font-size: 12px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    letter-spacing: 0.12em;
}

.filter-reset-action {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: var(--sw-accent, #4a7c59);
    cursor: pointer;
    transition: opacity 0.16s;
    &:hover {
        opacity: 0.75;
    }
}

.filter-group-title {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    color: #475569;
    margin-bottom: 10px;
    letter-spacing: 0.1em;
}

.checkboxes-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.checkbox-item-row {
    display: flex;
    align-items: center;
    gap: 10px;
    cursor: pointer;
}

.custom-check-input {
    width: 15px;
    height: 15px;
    cursor: pointer;
    accent-color: var(--sw-accent, #4a7c59);
}

.checkbox-label-text {
    font-size: 13px;
    font-weight: 500;
    color: #334155;
    transition: color 0.16s;
    &:hover {
        color: var(--sw-title, #3a3835);
    }
}

.empty-list-indicator {
    font-size: 12px;
    color: #94a3b8;
    font-style: italic;
}

/* ── Shoe Sizes Grid ──────────────────────────────────────────────── */
.sizes-boxes-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 6px;
}

.size-box-cell {
    height: 36px;
    border: 1px solid #cbd5e1;
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 12.5px;
    font-weight: 600;
    color: #334155;
    cursor: pointer;
    background: #ffffff;
    transition: all 0.15s ease;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        color: var(--sw-accent, #4a7c59);
    }
    &.active {
        background: var(--sw-accent, #4a7c59);
        border-color: var(--sw-accent, #4a7c59);
        color: #ffffff;
        font-weight: 700;
    }
}

/* ── Product Grid (Swiss Gallery Cards) ───────────────────────────── */
.products-list-row {
    margin: 0 !important;
}

.product-col-item {
    display: flex;
    justify-content: center;
    padding: 8px !important;

    @media (max-width: 768px) {
        padding: 5px !important;
    }
}

.animate-product-pop {
    animation: swissFadeUp 0.28s cubic-bezier(0.22, 1, 0.36, 1) both;
    animation-delay: calc(var(--item-idx, 0) * 28ms);
}

@keyframes swissFadeUp {
    from {
        opacity: 0;
        transform: translateY(10px);
    }
    to {
        opacity: 1;
        transform: translateY(0);
    }
}

.product-item-card {
    background: #ffffff;
    border-radius: 2px;
    padding: 0;
    width: 100%;
    max-width: none;
    height: 100%;
    cursor: pointer;
    border: 1px solid var(--sw-border, #e6e1d8);
    display: flex;
    flex-direction: column;
    overflow: hidden;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;
    margin: 0 auto;

    &:hover {
        transform: translateY(-2px);
        border-color: var(--sw-accent, #4a7c59);

        .card-shoe-img {
            transform: scale(1.05);
        }
    }
}

.card-image-wrapper {
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    width: 100%;
    aspect-ratio: 4 / 3;
    position: relative;
    overflow: hidden;
    display: block;
}

.card-shoe-img {
    position: absolute !important;
    top: 0 !important;
    left: 0 !important;
    width: 100% !important;
    height: 100% !important;
    object-fit: cover;
    display: block;
    transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}

.badge-label-new {
    position: absolute;
    top: 8px;
    left: 8px;
    background: var(--sw-accent, #4a7c59);
    color: #ffffff;
    padding: 3px 7px;
    border-radius: 2px;
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
}

.favorite-overlay-btn {
    position: absolute;
    top: 8px;
    right: 8px;
    width: 32px;
    height: 32px;
    background: rgba(255, 255, 255, 0.94);
    border: 1px solid var(--sw-border, #e6e1d8);
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 2px;
    transition:
        border-color 0.16s,
        background-color 0.16s;
    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        background: #ffffff;
    }
}

.card-info-wrapper {
    padding: 14px 14px 16px;
    display: flex;
    flex-direction: column;
    flex-grow: 1;

    @media (max-width: 768px) {
        padding: 10px 10px 12px;
    }
}

.product-brand-badge {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    color: #64748b;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    margin-bottom: 4px;
}

.product-name-title {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 14px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    line-height: 1.35;
    min-height: 38px;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    margin-bottom: 8px;

    @media (max-width: 768px) {
        font-size: 12.5px;
        min-height: 32px;
        margin-bottom: 6px;
    }
}

.price-row-block {
    display: flex;
    align-items: baseline;
    gap: 8px;
    flex-wrap: wrap;
    margin-top: auto;
    padding-top: 8px;
    border-top: 1px solid #f1f5f9;
}

.current-price-label {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 14.5px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    @media (max-width: 768px) {
        font-size: 13px;
    }
}

.old-price-label {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 11px;
    color: #94a3b8;
    text-decoration: line-through;
    font-weight: 500;
}

/* ── Pagination ───────────────────────────────────────────────────── */
.pagination-wrapper {
    display: flex;
    justify-content: center;
    width: 100%;
}

.custom-nav-pagination {
    :deep(.v-pagination__item) {
        border-radius: 2px;
        font-family: 'JetBrains Mono', monospace;
        font-weight: 600;
        font-size: 13px;
    }
}

/* ── Filter Select Overrides ──────────────────────────────────────── */
.custom-filter-select {
    margin-top: 6px;
    :deep(.v-field) {
        border-radius: 2px !important;
        font-size: 13px !important;
        background-color: #ffffff !important;
        box-shadow: none !important;

        .v-field__outline {
            --v-field-border-width: 1px !important;
            --v-field-border-opacity: 1 !important;
            border-color: #cbd5e1 !important;
        }

        &.v-field--focused .v-field__outline {
            border-color: var(--sw-accent, #4a7c59) !important;
        }
    }
    :deep(.v-field__input),
    :deep(.v-field__input input),
    :deep(.v-select__selection-text) {
        color: var(--sw-title, #3a3835) !important;
        font-size: 13px !important;
        font-weight: 500 !important;
    }
}

/* ── Empty state ──────────────────────────────────────────────────── */
.empty-state-card {
    background: var(--sw-surface, #f1ede5);
    border-radius: 2px;
    border: 1px solid var(--sw-border, #e6e1d8);
}

/* ── Mobile Filter Drawer ─────────────────────────────────────────── */
.mobile-filter-overlay {
    position: fixed;
    inset: 0;
    background: rgba(58, 56, 53, 0.38);
    z-index: 1300;
    backdrop-filter: blur(2px);
}

.mobile-filter-drawer {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    width: 100%;
    max-height: 88vh;
    background: #ffffff;
    border-top: 2px solid var(--sw-accent, #4a7c59);
    border-radius: 0;
    display: flex;
    flex-direction: column;
    overflow: hidden;
}

.mobile-filter-drawer-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 20px;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    flex-shrink: 0;
}

.mobile-filter-header-actions {
    display: flex;
    align-items: center;
    gap: 16px;
}

.drawer-close-btn {
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    width: 34px;
    height: 34px;
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    color: var(--sw-title, #3a3835);
    transition: all 0.16s;
    &:hover {
        background: var(--sw-accent, #4a7c59);
        color: #ffffff;
        border-color: var(--sw-accent, #4a7c59);
    }
}

.mobile-filter-body {
    flex: 1;
    overflow-y: auto;
    padding: 20px 20px 8px;
    overscroll-behavior: contain;
    -webkit-overflow-scrolling: touch;
}

.mobile-filter-drawer-footer {
    padding: 14px 20px 20px;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    flex-shrink: 0;
}

.filter-apply-btn {
    width: 100%;
    height: 48px;
    background: var(--sw-accent, #4a7c59);
    color: #ffffff;
    border: none;
    border-radius: 2px;
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 13px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    cursor: pointer;
    transition: background-color 0.18s;
    &:hover {
        background: var(--sw-accent-hover, #3b6648);
    }
}

/* ── Mobile Drawer Transitions ────────────────────────────────────── */
.filter-overlay-fade-enter-active,
.filter-overlay-fade-leave-active {
    transition: opacity 0.25s ease;
}
.filter-overlay-fade-enter-from,
.filter-overlay-fade-leave-to {
    opacity: 0;
}

.filter-drawer-slide-enter-active,
.filter-drawer-slide-leave-active {
    transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.filter-drawer-slide-enter-from,
.filter-drawer-slide-leave-to {
    transform: translateY(100%);
}
.filter-drawer-slide-enter-to,
.filter-drawer-slide-leave-from {
    transform: translateY(0);
}
</style>
