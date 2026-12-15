<script setup>
import { ref, onMounted, onUnmounted, watch, computed } from 'vue';
import CartDrawer from '@/components/shared/CartDrawer.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import { PATH } from '@/router/routePaths';
import { useAuthStore } from '@/stores/authStore';
import { useCartStore } from '@/stores/cartStore';
import { useToastStore } from '@/stores/toastStore';
import { useRouter } from 'vue-router';
import { dichVuSanPhamPublic } from '@/services/public/dichVuSanPhamPublic';
import { dichVuFile } from '@/services/core/dichVuFile';
import { useI18n } from '@/i18n';

const { t, locale, setLocale } = useI18n();
const authStore = useAuthStore();
const cartStore = useCartStore();
const toastStore = useToastStore();
const router = useRouter();

import { getFavoriteIds } from '@/utils/favoritesUtil';

// ─── Favorites ───────────────────────────────────────────────────────────────
const favoriteCount = ref(0);
const updateFavoriteCount = () => {
    favoriteCount.value = getFavoriteIds().length;
};
const handleFavoriteClick = () => {
    router.push(PATH.FAVORITES);
};

// ─── Auth ─────────────────────────────────────────────────────────────────────
const handleLogout = async () => {
    await authStore.logout();
    toastStore.showToast(t('nav.logoutSuccess'), 'info');
    router.push('/');
};

// ─── Scroll hide/show ─────────────────────────────────────────────────────────
const isScrolled = ref(false);
const isHidden = ref(false);
let lastScrollY = 0;
const handleScroll = () => {
    const y = window.scrollY;
    isScrolled.value = y > 50;
    if (y > lastScrollY && y > 100) {
        isHidden.value = true;
        closeSearch();
    } else if (y < lastScrollY) {
        isHidden.value = false;
    }
    lastScrollY = y;
};
const handleMouseEnter = () => {
    isHidden.value = false;
};

// ─── Nav links ────────────────────────────────────────────────────────────────
const navLinks = computed(() => [
    { label: t('nav.home'), path: PATH.LANDING },
    { label: t('nav.products'), path: PATH.SHOES },
    { label: t('nav.suggest'), path: PATH.AI_RECOMMEND },
    { label: t('nav.about'), path: '/gioi-thieu' },
    { label: t('nav.news'), path: '/tin-tuc' },
    { label: t('nav.contact'), path: '/lien-he' },
    authStore.isLoggedIn ? { label: t('nav.orders'), path: PATH.ORDERS } : { label: t('nav.track'), path: PATH.TRACK_ORDER }
]);

// ─── Live search ──────────────────────────────────────────────────────────────
const searchQuery = ref('');
const searchResults = ref([]);
const isSearchLoading = ref(false);
const isSearchOpen = ref(false);
let searchTimer = null;

const resolveImg = (v) => {
    if (!v) return '';
    if (/^(https?:)?\/\//i.test(v) || v?.startsWith('data:') || v?.startsWith('blob:')) return v;
    return dichVuFile.layUrlFile(v.replace(/^\/+/, ''));
};

const doSearch = async (q) => {
    if (!q || q.trim().length < 2) {
        searchResults.value = [];
        return;
    }
    isSearchLoading.value = true;
    try {
        searchResults.value = await dichVuSanPhamPublic.timKiemNhanh(q.trim(), 6);
    } catch {
        searchResults.value = [];
    } finally {
        isSearchLoading.value = false;
    }
};

watch(searchQuery, (val) => {
    clearTimeout(searchTimer);
    if (!val || val.trim().length < 2) {
        searchResults.value = [];
        return;
    }
    searchTimer = setTimeout(() => doSearch(val), 320);
});

const openSearch = () => {
    isSearchOpen.value = true;
};
const closeSearch = () => {
    isSearchOpen.value = false;
    searchResults.value = [];
};
const onSearchBlur = () => {
    setTimeout(() => {
        closeSearch();
    }, 250);
};

const handleSearchSubmit = () => {
    if (searchQuery.value.trim()) {
        router.push({ path: PATH.SHOES, query: { keyword: searchQuery.value.trim() } });
        closeSearch();
    }
};

const handleResultClick = (product) => {
    router.push(`/product/${product.id}`);
    searchQuery.value = '';
    closeSearch();
};

const clearSearch = () => {
    searchQuery.value = '';
};

const formatPrice = (v) => {
    if (!v && v !== 0) return '';
    return new Intl.NumberFormat('vi-VN').format(v) + ' đ';
};

// ─── Mobile Menu ─────────────────────────────────────────────────────────────
const isMobileMenuOpen = ref(false);
const isMobile = ref(false);

const checkMobile = () => {
    isMobile.value = window.innerWidth <= 768;
    if (!isMobile.value) {
        isMobileMenuOpen.value = false;
    }
};

const toggleMobileMenu = () => {
    isMobileMenuOpen.value = !isMobileMenuOpen.value;
};

const closeMobileMenu = () => {
    isMobileMenuOpen.value = false;
};

const handleMobileNavClick = (path) => {
    closeMobileMenu();
    router.push(path);
};

// ─── Mobile Search ────────────────────────────────────────────────────────────
const isMobileSearchOpen = ref(false);
const toggleMobileSearch = () => {
    isMobileSearchOpen.value = !isMobileSearchOpen.value;
    if (isMobileSearchOpen.value) {
        // auto focus after render
        setTimeout(() => {
            document.querySelector('.mobile-search-input')?.focus();
        }, 100);
    }
};

// ─── Lifecycle ────────────────────────────────────────────────────────────────
onMounted(() => {
    window.addEventListener('scroll', handleScroll);
    window.addEventListener('resize', checkMobile);
    checkMobile();
    updateFavoriteCount();
    window.addEventListener('storage', updateFavoriteCount);
    window.addEventListener('favorites-updated', updateFavoriteCount);
});

onUnmounted(() => {
    window.removeEventListener('scroll', handleScroll);
    window.removeEventListener('resize', checkMobile);
    window.removeEventListener('storage', updateFavoriteCount);
    window.removeEventListener('favorites-updated', updateFavoriteCount);
    clearTimeout(searchTimer);
});
</script>

<template>
    <div class="header-hover-zone" v-if="isHidden" @mouseenter="handleMouseEnter"></div>
    <header class="main-header-system" :class="{ scrolled: isScrolled, 'header-hidden': isHidden }" @mouseenter="handleMouseEnter">
        <!-- Top Announcement Bar -->
        <div class="top-announcement-bar">
            <span class="announcement-dot" aria-hidden="true"></span>
            <span class="announcement-text">{{ t('nav.announcement') }}</span>
        </div>

        <!-- Main Nav -->
        <nav class="main-navbar">
            <!-- Logo -->
            <div class="logo-wrap">
                <LogoClient class="header-logo" />
            </div>

            <!-- Desktop Nav Links -->
            <div class="nav-links">
                <router-link
                    v-for="link in navLinks"
                    :key="link.label"
                    :to="link.path"
                    class="nav-link"
                    :class="{ active: $route.path === link.path || ($route.path.startsWith(link.path) && link.path !== '/') }"
                >
                    {{ link.label }}
                </router-link>
            </div>

            <!-- Desktop Actions (Search Box + Icons) -->
            <div class="nav-actions">
                <!-- Desktop Search Box -->
                <div class="search-box-custom desktop-search">
                    <v-icon size="18" class="search-icon-custom">mdi-magnify</v-icon>
                    <input
                        type="text"
                        :aria-label="t('nav.searchPlaceholder')"
                        :placeholder="t('nav.searchPlaceholder')"
                        class="search-input-custom"
                        v-model="searchQuery"
                        @keyup.enter="handleSearchSubmit"
                        @focus="openSearch"
                        @blur="onSearchBlur"
                    />
                    <v-icon v-if="searchQuery" size="16" class="clear-icon-custom" color="grey-darken-1" @mousedown.prevent="clearSearch">
                        mdi-close-circle
                    </v-icon>
                    <!-- Dropdown results -->
                    <div v-if="isSearchOpen && (searchResults.length > 0 || isSearchLoading)" class="search-dropdown-custom">
                        <div v-if="isSearchLoading" class="search-loading">
                            <v-progress-circular size="16" width="2" indeterminate color="#4a7c59"></v-progress-circular>
                            <span>{{ t('nav.searching') }}</span>
                        </div>
                        <div
                            v-for="item in searchResults"
                            :key="item.id"
                            class="search-result-item"
                            @mousedown.prevent="handleResultClick(item)"
                        >
                            <div class="result-img-wrap">
                                <img v-if="item.hinhAnh" :src="item.hinhAnh" :alt="item.tenSanPham" class="result-img" />
                                <v-icon v-else size="20" color="grey-lighten-1">mdi-shoe-sneaker</v-icon>
                            </div>
                            <div class="result-info">
                                <div class="result-name">{{ item.tenSanPham }}</div>
                                <div class="result-meta">
                                    <span class="result-brand">{{ item.tenThuongHieu }}</span>
                                    <span class="result-price" v-if="item.giaBanThapNhat">
                                        {{ formatPrice(item.giaBanThapNhat) }}
                                    </span>
                                </div>
                            </div>
                        </div>
                        <div class="search-footer" v-if="searchResults.length > 0" @mousedown.prevent="handleSearchSubmit">
                            {{ t('nav.viewAllResults') }}
                            <v-icon size="12">mdi-arrow-right</v-icon>
                        </div>
                    </div>
                </div>

                <!-- Heart Icon (Favorites) -->
                <button type="button" class="action-icon-btn cursor-pointer" :aria-label="t('nav.favorites')" @click="handleFavoriteClick">
                    <v-badge :content="favoriteCount" color="primary" v-if="favoriteCount > 0" offset-x="2" offset-y="2">
                        <v-icon size="24" class="action-icon">mdi-heart-outline</v-icon>
                    </v-badge>
                    <v-icon v-else size="24" class="action-icon">mdi-heart-outline</v-icon>
                </button>

                <!-- Account Icon -->
                <v-menu v-if="authStore.isLoggedIn" location="bottom end" offset="4" transition="slide-y-transition">
                    <template v-slot:activator="{ props: menuProps }">
                        <button type="button" v-bind="menuProps" class="action-icon-btn cursor-pointer" :aria-label="t('nav.account')">
                            <v-icon size="24" class="action-icon">mdi-account-outline</v-icon>
                        </button>
                    </template>
                    <v-list density="compact" width="180" class="rounded-lg mt-2 border elevation-1">
                        <v-list-item prepend-icon="mdi-account-outline" :title="t('nav.account')" :to="PATH.PROFILE"></v-list-item>
                        <v-list-item prepend-icon="mdi-package-variant-closed" :title="t('nav.myOrders')" :to="PATH.ORDERS"></v-list-item>
                        <v-divider class="my-1"></v-divider>
                        <v-list-item prepend-icon="mdi-logout" :title="t('nav.signOut')" @click="handleLogout" color="error"></v-list-item>
                    </v-list>
                </v-menu>
                <button v-else type="button" class="action-icon-btn cursor-pointer" :aria-label="t('nav.signIn')" @click="router.push(PATH.LOGIN)">
                    <v-icon size="24" class="action-icon">mdi-account-outline</v-icon>
                </button>

                <!-- Cart Icon -->
                <button type="button" class="action-icon-btn cursor-pointer" :aria-label="t('nav.cart')" @click="cartStore.openDrawer()">
                    <v-badge :content="cartStore.cartCount" color="primary" v-if="cartStore.cartCount > 0" offset-x="2" offset-y="2">
                        <v-icon size="24" class="action-icon">mdi-shopping-outline</v-icon>
                    </v-badge>
                    <v-icon v-else size="24" class="action-icon">mdi-shopping-outline</v-icon>
                </button>

                <!-- Mobile: Search icon + Hamburger (shown only on mobile) -->
                <div class="mobile-only-actions">
                    <button type="button" class="action-icon-btn cursor-pointer" aria-label="Tìm kiếm" @click="toggleMobileSearch">
                        <v-icon size="22" class="action-icon">{{ isMobileSearchOpen ? 'mdi-close' : 'mdi-magnify' }}</v-icon>
                    </button>
                    <button
                        type="button"
                        class="action-icon-btn cursor-pointer hamburger-btn"
                        @click="toggleMobileMenu"
                        aria-label="Mở menu điều hướng"
                    >
                        <v-icon size="22" class="action-icon">{{ isMobileMenuOpen ? 'mdi-close' : 'mdi-menu' }}</v-icon>
                    </button>
                </div>
            </div>
        </nav>

        <!-- Mobile Search Bar (expandable, below navbar) -->
        <transition name="mobile-search-slide">
            <div v-if="isMobileSearchOpen" class="mobile-search-bar">
                <div class="mobile-search-inner">
                    <v-icon size="18" color="#637085">mdi-magnify</v-icon>
                    <input
                        type="text"
                        :aria-label="t('nav.searchPlaceholder')"
                        :placeholder="t('nav.searchPlaceholder')"
                        class="mobile-search-input"
                        v-model="searchQuery"
                        @keyup.enter="
                            handleSearchSubmit();
                            isMobileSearchOpen = false;
                        "
                        @focus="openSearch"
                        @blur="onSearchBlur"
                    />
                    <v-icon v-if="searchQuery" size="16" color="grey-darken-1" @mousedown.prevent="clearSearch" style="cursor: pointer">
                        mdi-close-circle
                    </v-icon>
                </div>
                <!-- Mobile search dropdown -->
                <div v-if="isSearchOpen && (searchResults.length > 0 || isSearchLoading)" class="mobile-search-dropdown">
                    <div v-if="isSearchLoading" class="search-loading">
                        <v-progress-circular size="16" width="2" indeterminate color="#4a7c59"></v-progress-circular>
                        <span>{{ t('nav.searching') }}</span>
                    </div>
                    <div
                        v-for="item in searchResults"
                        :key="item.id"
                        class="search-result-item"
                        @mousedown.prevent="
                            handleResultClick(item);
                            isMobileSearchOpen = false;
                        "
                    >
                        <div class="result-img-wrap">
                            <img v-if="item.hinhAnh" :src="item.hinhAnh" :alt="item.tenSanPham" class="result-img" />
                            <v-icon v-else size="20" color="grey-lighten-1">mdi-shoe-sneaker</v-icon>
                        </div>
                        <div class="result-info">
                            <div class="result-name">{{ item.tenSanPham }}</div>
                            <div class="result-meta">
                                <span class="result-brand">{{ item.tenThuongHieu }}</span>
                                <span class="result-price" v-if="item.giaBanThapNhat">{{ formatPrice(item.giaBanThapNhat) }}</span>
                            </div>
                        </div>
                    </div>
                    <div
                        class="search-footer"
                        v-if="searchResults.length > 0"
                        @mousedown.prevent="
                            handleSearchSubmit();
                            isMobileSearchOpen = false;
                        "
                    >
                        {{ t('nav.viewAllResults') }}
                        <v-icon size="12">mdi-arrow-right</v-icon>
                    </div>
                </div>
            </div>
        </transition>
    </header>

    <!-- Mobile Navigation Drawer Overlay -->
    <transition name="mobile-drawer-fade">
        <div v-if="isMobileMenuOpen" class="mobile-nav-overlay" @click.self="closeMobileMenu">
            <transition name="mobile-drawer-slide">
                <div v-if="isMobileMenuOpen" class="mobile-nav-drawer">
                    <!-- Drawer Header -->
                    <div class="mobile-drawer-header">
                        <LogoClient class="header-logo" />
                        <button class="drawer-close-btn" @click="closeMobileMenu" aria-label="Đóng menu">
                            <v-icon size="22">mdi-close</v-icon>
                        </button>
                    </div>

                    <!-- Nav Links List -->
                    <nav class="mobile-nav-list">
                        <button
                            v-for="link in navLinks"
                            :key="link.label"
                            class="mobile-nav-item"
                            :class="{ active: $route.path === link.path || ($route.path.startsWith(link.path) && link.path !== '/') }"
                            @click="handleMobileNavClick(link.path)"
                        >
                            {{ link.label }}
                        </button>
                    </nav>

                    <!-- Drawer Footer Actions -->
                    <div class="mobile-drawer-footer">
                        <button class="mobile-footer-btn" @click="handleMobileNavClick(PATH.FAVORITES)">
                            <v-icon size="20">mdi-heart-outline</v-icon>
                            <span>{{ t('nav.favorites') }}</span>
                            <v-badge v-if="favoriteCount > 0" :content="favoriteCount" color="primary" inline></v-badge>
                        </button>
                        <button
                            class="mobile-footer-btn"
                            @click="authStore.isLoggedIn ? handleMobileNavClick(PATH.PROFILE) : handleMobileNavClick(PATH.LOGIN)"
                        >
                            <v-icon size="20">mdi-account-outline</v-icon>
                            <span>{{ authStore.isLoggedIn ? t('nav.account') : t('nav.signIn') }}</span>
                        </button>
                        <button
                            class="mobile-footer-btn"
                            @click="
                                closeMobileMenu();
                                cartStore.openDrawer();
                            "
                        >
                            <v-icon size="20">mdi-shopping-outline</v-icon>
                            <span>{{ t('nav.cart') }}</span>
                            <v-badge v-if="cartStore.cartCount > 0" :content="cartStore.cartCount" color="primary" inline></v-badge>
                        </button>
                    </div>
                </div>
            </transition>
        </div>
    </transition>

    <!-- Include Cart Drawer globally -->
    <CartDrawer />
</template>

<style scoped lang="scss">
.main-header-system {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    z-index: 1000;
    background: rgba(247, 245, 240, 0.94);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    border-top: 2px solid var(--sw-accent, #4a7c59);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    transition: transform 0.32s cubic-bezier(0.22, 1, 0.36, 1);

    &.scrolled {
        border-bottom-color: var(--sw-border-strong, #c9c1b4);
    }

    &.header-hidden {
        transform: translateY(-100%);
    }
}

.header-hover-zone {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    height: 20px;
    z-index: 1001;
}

/* ── Announcement Bar (Cohesive Light Cool Stone Utility Strip) ───── */
.top-announcement-bar {
    width: 100%;
    height: 32px;
    background: var(--sw-surface, #f1ede5);
    color: var(--sw-ink-2, #475569);
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 0 16px;
    overflow: hidden;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.announcement-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--sw-accent, #4a7c59);
    flex-shrink: 0;
}

.announcement-text {
    font-family: 'JetBrains Mono', ui-monospace, monospace;
    font-size: 11px;
    font-weight: 600;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    text-align: center;
    color: var(--sw-title, #3a3835);
}

/* ── Main Navbar ──────────────────────────────────────────────────── */
.main-navbar {
    height: 74px;
    max-width: 1400px;
    margin: 0 auto;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 24px;
    padding: 0 32px;
    background: transparent;
}

.logo-wrap {
    display: flex;
    align-items: center;
    flex-shrink: 0;
}

:deep(.header-logo) {
    display: inline-flex;
    align-items: center;
}

/* ── Desktop Nav Links ────────────────────────────────────────────── */
.nav-links {
    display: flex;
    align-items: center;
    gap: 24px;
    flex-shrink: 0;
}

.nav-link {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 12px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    text-decoration: none;
    letter-spacing: 0.08em;
    white-space: nowrap;
    flex-shrink: 0;
    transition: color 0.18s ease;
    padding: 10px 0;
    position: relative;

    &::after {
        content: '';
        position: absolute;
        bottom: 0;
        left: 0;
        width: 100%;
        height: 2px;
        background: var(--sw-accent, #4a7c59);
        transform: scaleX(0);
        transition: transform 0.2s cubic-bezier(0.22, 1, 0.36, 1);
        transform-origin: left;
    }

    &:hover {
        color: var(--sw-accent, #4a7c59);
        &::after {
            transform: scaleX(1);
        }
    }

    &.active {
        color: var(--sw-accent, #4a7c59);
        &::after {
            transform: scaleX(1);
        }
    }
}

/* ── Actions area ─────────────────────────────────────────────────── */
.nav-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
}

.mobile-only-actions {
    display: none;
}

/* ── Search Box (Swiss Sharp Rectangular Input) ───────────────────── */
.search-box-custom {
    position: relative;
    width: 210px;
    height: 38px;
    background: var(--sw-surface, #f1ede5);
    border-radius: 2px;
    display: flex;
    align-items: center;
    padding: 0 12px;
    border: 1px solid var(--sw-border, #e6e1d8);
    margin-right: 6px;
    transition:
        border-color 0.18s ease,
        background-color 0.18s ease;

    &:focus-within {
        background: #ffffff;
        border-color: var(--sw-accent, #4a7c59);
    }
}

.search-icon-custom {
    color: #64748b;
}

.search-input-custom {
    border: none;
    background: transparent;
    outline: none;
    width: 100%;
    margin-left: 8px;
    font-family: 'Inter', sans-serif;
    font-size: 12.5px;
    font-weight: 500;
    color: var(--sw-title, #3a3835);

    &::placeholder {
        color: #64748b;
    }
}

.clear-icon-custom {
    cursor: pointer;
    opacity: 0.65;
    transition: opacity 0.18s;
    &:hover {
        opacity: 1;
    }
}

/* ── Search Dropdown ──────────────────────────────────────────────── */
.search-dropdown-custom {
    position: absolute;
    top: calc(100% + 6px);
    right: 0;
    width: 360px;
    background: #ffffff;
    border-radius: 2px;
    border: 1px solid var(--sw-accent, #4a7c59);
    box-shadow: 0 12px 28px rgba(58, 56, 53, 0.08);
    overflow: hidden;
    z-index: 2000;
}

.search-loading {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 16px;
    font-size: 0.85rem;
    color: #64748b;
}

.search-result-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 16px;
    cursor: pointer;
    border-bottom: 1px solid #f1f5f9;
    transition: background 0.15s;

    &:hover {
        background: var(--sw-surface, #f1ede5);
    }
}

.result-img-wrap {
    width: 44px;
    height: 44px;
    border-radius: 2px;
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    overflow: hidden;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    justify-content: center;
}

.result-img {
    width: 100%;
    height: 100%;
    object-fit: contain;
    padding: 2px;
}

.result-info {
    flex: 1;
    min-width: 0;
}

.result-name {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 0.85rem;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
}

.result-meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 2px;
}

.result-brand {
    font-family: 'JetBrains Mono', monospace;
    font-size: 0.7rem;
    text-transform: uppercase;
    letter-spacing: 0.06em;
    color: #64748b;
    font-weight: 600;
}

.result-price {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 0.78rem;
    font-weight: 700;
    color: var(--sw-accent, #4a7c59);
}

.search-footer {
    padding: 12px 16px;
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    font-weight: 700;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--sw-title, #3a3835);
    background: var(--sw-surface, #f1ede5);
    cursor: pointer;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    display: flex;
    align-items: center;
    justify-content: space-between;

    &:hover {
        background: var(--sw-accent, #4a7c59);
        color: #ffffff;
    }
}

/* ── Icon Buttons (Swiss Square Architectural Triggers) ────────────── */
.action-icon-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 38px;
    height: 38px;
    border-radius: 2px;
    border: 1px solid transparent;
    background: transparent;
    color: var(--sw-title, #3a3835);
    transition:
        background-color 0.16s ease,
        color 0.16s ease,
        border-color 0.16s ease;

    &:hover {
        background-color: var(--sw-accent-soft, #edf5f0);
        border-color: var(--sw-accent-border, #c5dec9);
        color: var(--sw-accent, #4a7c59);
    }
}

.action-icon {
    font-size: 21px !important;
    width: 21px !important;
    height: 21px !important;
}

/* ── Mobile Search Bar ────────────────────────────────────────────── */
.mobile-search-bar {
    background: #ffffff;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    padding: 10px 16px 12px;
}

.mobile-search-inner {
    display: flex;
    align-items: center;
    gap: 10px;
    background: var(--sw-surface, #f1ede5);
    border-radius: 2px;
    padding: 0 14px;
    height: 42px;
    border: 1px solid var(--sw-border, #e6e1d8);
    transition: border-color 0.18s;

    &:focus-within {
        background: #ffffff;
        border-color: var(--sw-accent, #4a7c59);
    }
}

.mobile-search-input {
    flex: 1;
    border: none;
    background: transparent;
    outline: none;
    font-family: 'Inter', sans-serif;
    font-size: 14px;
    color: var(--sw-title, #3a3835);

    &::placeholder {
        color: #64748b;
    }
}

.mobile-search-dropdown {
    margin-top: 8px;
    background: #ffffff;
    border-radius: 2px;
    border: 1px solid var(--sw-accent, #4a7c59);
    overflow: hidden;
}

/* ── Mobile Drawer Overlay ────────────────────────────────────────── */
.mobile-nav-overlay {
    position: fixed;
    inset: 0;
    background: rgba(58, 56, 53, 0.36);
    z-index: 1200;
    backdrop-filter: blur(2px);
}

.mobile-nav-drawer {
    position: fixed;
    top: 0;
    right: 0;
    width: min(320px, 86vw);
    height: 100%;
    background: #ffffff;
    border-left: 2px solid var(--sw-accent, #4a7c59);
    display: flex;
    flex-direction: column;
    overflow-y: auto;
    overscroll-behavior: contain;
}

.mobile-drawer-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 18px 20px;
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
}

.drawer-close-btn {
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    width: 38px;
    height: 38px;
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    color: var(--sw-title, #3a3835);
    transition: all 0.16s;

    &:hover {
        background: var(--sw-accent, #4a7c59);
        border-color: var(--sw-accent, #4a7c59);
        color: #ffffff;
    }
}

.mobile-nav-list {
    display: flex;
    flex-direction: column;
    flex: 1;
}

.mobile-nav-item {
    background: none;
    border: none;
    border-bottom: 1px solid #f1f5f9;
    border-left: 3px solid transparent;
    text-align: left;
    padding: 16px 24px;
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 13px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    letter-spacing: 0.08em;
    cursor: pointer;
    transition:
        background 0.15s,
        color 0.15s,
        border-color 0.15s;

    &:hover {
        background: var(--sw-surface, #f1ede5);
        color: var(--sw-accent, #4a7c59);
        border-left-color: var(--sw-accent, #4a7c59);
    }

    &.active {
        background: var(--sw-accent-soft, #edf5f0);
        color: var(--sw-accent, #4a7c59);
        border-left-color: var(--sw-accent, #4a7c59);
    }
}

.mobile-drawer-footer {
    padding: 16px;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;
    background: var(--sw-surface, #f1ede5);
}

.mobile-footer-btn {
    background: #ffffff;
    border: 1px solid var(--sw-border, #e6e1d8);
    border-radius: 2px;
    padding: 12px 6px;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    cursor: pointer;
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 11px;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    transition: all 0.16s;

    &:hover {
        border-color: var(--sw-accent, #4a7c59);
        color: var(--sw-accent, #4a7c59);
    }
}

/* ── Transition Animations ────────────────────────────────────────── */
.mobile-search-slide-enter-active,
.mobile-search-slide-leave-active {
    transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
    overflow: hidden;
}
.mobile-search-slide-enter-from,
.mobile-search-slide-leave-to {
    opacity: 0;
    max-height: 0;
}
.mobile-search-slide-enter-to,
.mobile-search-slide-leave-from {
    opacity: 1;
    max-height: 200px;
}

.mobile-drawer-fade-enter-active,
.mobile-drawer-fade-leave-active {
    transition: opacity 0.25s ease;
}
.mobile-drawer-fade-enter-from,
.mobile-drawer-fade-leave-to {
    opacity: 0;
}
.mobile-drawer-fade-enter-to,
.mobile-drawer-fade-leave-from {
    opacity: 1;
}

.mobile-drawer-slide-enter-active,
.mobile-drawer-slide-leave-active {
    transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.mobile-drawer-slide-enter-from,
.mobile-drawer-slide-leave-to {
    transform: translateX(100%);
}
.mobile-drawer-slide-enter-to,
.mobile-drawer-slide-leave-from {
    transform: translateX(0);
}

/* ── Responsive Breakpoints ───────────────────────────────────────── */
@media (max-width: 1280px) {
    .main-navbar {
        padding: 0 24px;
        gap: 16px;
    }
    .nav-links {
        gap: 16px;
    }
    .nav-link {
        font-size: 11.5px;
    }
    .search-box-custom {
        width: 175px;
    }
}

@media (max-width: 1080px) {
    .main-navbar {
        padding: 0 20px;
        gap: 12px;
    }
    .nav-links {
        gap: 12px;
    }
    .nav-link {
        font-size: 11px;
        letter-spacing: 0.04em;
    }
    .search-box-custom {
        width: 150px;
    }
    .nav-actions {
        gap: 4px;
    }
}

@media (max-width: 960px) {
    .main-navbar {
        padding: 0 16px;
        height: 62px;
    }

    .nav-links {
        display: none;
    }
    .desktop-search {
        display: none;
    }

    .nav-actions > .action-icon-btn:not(.hamburger-btn) {
        display: none;
    }

    .mobile-only-actions {
        display: flex;
        align-items: center;
        gap: 4px;
    }

    .top-announcement-bar {
        height: auto;
        min-height: 30px;
        padding: 6px 12px;
    }

    .announcement-text {
        font-size: 10px;
        white-space: normal;
        line-height: 1.4;
    }
}

@media (max-width: 480px) {
    .announcement-text {
        font-size: 9.5px;
    }
    .main-navbar {
        padding: 0 12px;
    }
}
</style>
