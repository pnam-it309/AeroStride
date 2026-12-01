<template>
    <div class="main-footer-wrapper">
        <!-- 1. Swiss Architectural Brand Index Section -->
        <section class="brand-showcase-section">
            <div class="sw-container">
                <div class="brand-header-row">
                    <div>
                        <span class="sw-kicker">ĐỐI TÁC CHÍNH HÃNG</span>
                        <h2 class="brand-section-title">
                            Các thương hiệu tại AeroStride
                        </h2>
                    </div>
                    <router-link :to="PATH.SHOES" class="sw-link-arrow">
                        Xem toàn bộ danh mục
                        <v-icon size="15">mdi-arrow-right</v-icon>
                    </router-link>
                </div>

                <!-- Infinite Draggable Brand Carousel -->
                <div
                    class="brand-marquee-container"
                    ref="marqueeContainer"
                    @mousedown="startDrag"
                    @mouseup="stopDrag"
                    @mousemove="onDrag"
                    @touchstart="onTouchStart"
                    @touchmove="onTouchMove"
                    @touchend="onTouchEnd"
                    @mouseenter="isHovered = true"
                    @mouseleave="handleMouseLeave"
                >
                    <div class="brand-track-group">
                        <!-- First Track -->
                        <div class="brand-track" :class="{ 'is-paused': isDragging || isHovered }">
                            <div
                                v-for="(brand, idx) in brands"
                                :key="'track1-' + idx"
                                class="brand-card-item"
                                @click="handleBrandClick(brand)"
                            >
                                <div class="brand-card-inner">
                                    <img
                                        :src="brand.image"
                                        :alt="brand.name"
                                        class="brand-bg-image"
                                        loading="eager"
                                    />
                                    <div class="brand-overlay">
                                        <span class="brand-idx">{{ String(idx + 1).padStart(2, '0') }}</span>
                                        <span class="brand-name-badge">{{ brand.name }}</span>
                                    </div>
                                </div>
                            </div>
                        </div>

                        <!-- Second Track for Perfect Seamless Loop -->
                        <div class="brand-track" :class="{ 'is-paused': isDragging || isHovered }" aria-hidden="true">
                            <div
                                v-for="(brand, idx) in brands"
                                :key="'track2-' + idx"
                                class="brand-card-item"
                                @click="handleBrandClick(brand)"
                            >
                                <div class="brand-card-inner">
                                    <img
                                        :src="brand.image"
                                        :alt="brand.name"
                                        class="brand-bg-image"
                                        loading="eager"
                                    />
                                    <div class="brand-overlay">
                                        <span class="brand-idx">{{ String(idx + 1).padStart(2, '0') }}</span>
                                        <span class="brand-name-badge">{{ brand.name }}</span>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </section>

        <!-- 2. Cohesive Light Architectural 4-Column Footer -->
        <footer class="main-footer-body light-swiss-footer">
            <div class="sw-container">
                <v-row class="ga-y-8 justify-space-between">
                    <!-- Cột 1: VỀ AEROSTRIDE -->
                    <v-col cols="12" sm="6" md="3" class="footer-col">
                        <span class="footer-col-index">01 // THƯƠNG HIỆU</span>
                        <h4 class="footer-col-header">AERO<span class="footer-brand-accent">STRIDE</span></h4>
                        <p class="footer-desc-text">
                            <strong style="color: var(--sw-title, #3a3835)">AeroStride</strong> là hệ thống phân phối giày thể thao chính hãng tại Việt Nam — tập trung vào hiệu năng vận động, công nghệ đệm tối ưu và chuẩn kiểm định minh bạch.
                        </p>
                        <div class="footer-badges">
                            <span class="footer-spec-tag">100% CHÍNH HÃNG</span>
                            <span class="footer-spec-tag">ĐỔI TRẢ 30 NGÀY</span>
                        </div>
                    </v-col>

                    <!-- Cột 2: SẢN PHẨM -->
                    <v-col cols="12" sm="6" md="3" class="footer-col">
                        <span class="footer-col-index">02 // DANH MỤC</span>
                        <h4 class="footer-col-header">SẢN PHẨM</h4>
                        <ul class="footer-nav-list list-unstyled d-flex flex-column ga-2.5">
                            <li>
                                <router-link :to="{ path: PATH.SHOES, query: { keyword: 'Chạy Bộ' } }" class="footer-dark-link">
                                    Giày Chạy Bộ Nam / Nữ
                                </router-link>
                            </li>
                            <li>
                                <router-link :to="{ path: PATH.SHOES, query: { keyword: 'Sneaker' } }" class="footer-dark-link">
                                    Giày Sneaker Thể Thao
                                </router-link>
                            </li>
                            <li>
                                <router-link :to="{ path: PATH.SHOES, query: { keyword: 'Bóng Đá' } }" class="footer-dark-link">
                                    Giày Bóng Đá & Futsal
                                </router-link>
                            </li>
                            <li>
                                <router-link :to="{ path: PATH.SHOES, query: { keyword: 'Cầu Lông' } }" class="footer-dark-link">
                                    Giày Cầu Lông & Tennis
                                </router-link>
                            </li>
                            <li>
                                <router-link :to="PATH.SHOES" class="footer-dark-link footer-dark-link--accent">
                                    Tất cả sản phẩm mới nhất →
                                </router-link>
                            </li>
                        </ul>
                    </v-col>

                    <!-- Cột 3: DỊCH VỤ & HỖ TRỢ -->
                    <v-col cols="12" sm="6" md="3" class="footer-col">
                        <span class="footer-col-index">03 // HỖ TRỢ</span>
                        <h4 class="footer-col-header">DỊCH VỤ KHÁCH HÀNG</h4>
                        <ul class="footer-nav-list list-unstyled d-flex flex-column ga-2.5">
                            <li>
                                <router-link :to="PATH.ORDERS" class="footer-dark-link">
                                    Đơn hàng của tôi
                                </router-link>
                            </li>
                            <li>
                                <router-link :to="PATH.TRACK_ORDER" class="footer-dark-link">
                                    Tra cứu đơn hàng
                                </router-link>
                            </li>
                            <li>
                                <router-link to="/about" class="footer-dark-link">
                                    Giới thiệu về chúng tôi
                                </router-link>
                            </li>
                            <li>
                                <router-link to="/help" class="footer-dark-link">
                                    Chính sách đổi trả 30 ngày
                                </router-link>
                            </li>
                            <li>
                                <router-link to="/help" class="footer-dark-link">
                                    Chính sách bảo mật thông tin
                                </router-link>
                            </li>
                            <li>
                                <router-link to="/help" class="footer-dark-link">
                                    Điều khoản dịch vụ & FAQ
                                </router-link>
                            </li>
                        </ul>
                    </v-col>

                    <!-- Cột 4: LIÊN HỆ -->
                    <v-col cols="12" sm="6" md="3" class="footer-col">
                        <span class="footer-col-index">04 // LIÊN HỆ</span>
                        <h4 class="footer-col-header">FLAGSHIP STORE</h4>
                        <div class="d-flex flex-column ga-3 footer-contact-block">
                            <div class="d-flex align-start ga-2.5">
                                <v-icon size="16" color="#4a7c59" class="flex-shrink-0 mt-1">mdi-map-marker-outline</v-icon>
                                <span>21A Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội</span>
                            </div>
                            <div class="d-flex align-center ga-2.5">
                                <v-icon size="16" color="#4a7c59" class="flex-shrink-0">mdi-email-outline</v-icon>
                                <a href="mailto:support@aerostride.vn" class="footer-dark-link">support@aerostride.vn</a>
                            </div>
                            <div class="d-flex align-center ga-2.5">
                                <v-icon size="16" color="#4a7c59" class="flex-shrink-0">mdi-phone-outline</v-icon>
                                <a href="tel:0986525959" class="footer-phone-link">0986 525 959</a>
                            </div>
                            <div class="d-flex align-center ga-2.5">
                                <v-icon size="16" color="#4a7c59" class="flex-shrink-0">mdi-clock-time-four-outline</v-icon>
                                <span>08:00 – 22:00 (Thứ 2 – Chủ Nhật)</span>
                            </div>
                        </div>
                    </v-col>
                </v-row>
            </div>
        </footer>

        <!-- 3. Bottom Copyright Bar -->
        <div class="footer-copyright-bar">
            <div class="sw-container footer-copyright-inner">
                <span class="copyright-text">
                    © 2026 <router-link to="/" class="copyright-brand">AEROSTRIDE.VN</router-link> — GIÀY THỂ THAO CHÍNH HÃNG VIỆT NAM
                </span>
                <span class="copyright-meta">SWISS SPORT EDITORIAL // SS26</span>
            </div>
        </div>

        <!-- Floating Back-to-Top Button (bottom-left, avoids CustomerChat on bottom-right) -->
        <transition name="fade-up-btt">
            <button
                v-if="showBackToTop"
                type="button"
                class="back-to-top-btn"
                aria-label="Lên đầu trang"
                title="Lên đầu trang"
                @click="scrollToTop"
            >
                <v-icon size="20" color="#f7f5f0">mdi-arrow-up</v-icon>
            </button>
        </transition>
    </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue';
import { useRouter } from 'vue-router';
import { PATH } from '@/router/routePaths';
import { dichVuGioiThieu } from '@/services/public/dichVuGioiThieu';

const router = useRouter();
const marqueeContainer = ref(null);
const isHovered = ref(false);
const isDragging = ref(false);
let startX = 0;
let scrollLeft = 0;
let dragDistance = 0;

const brands = ref([
    {
        id: '',
        name: 'NIKE',
        image: 'https://images.unsplash.com/photo-1552346154-21d32810aba3?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'ADIDAS',
        image: 'https://images.unsplash.com/photo-1587563871167-1ee9c731aefb?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'PUMA',
        image: 'https://images.unsplash.com/photo-1608231387042-66d1773070a5?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'KAMITO',
        image: 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'MIZUNO',
        image: 'https://images.unsplash.com/photo-1606107557195-0e29a4b5b4aa?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'ASICS',
        image: 'https://images.unsplash.com/photo-1595950653106-6c9ebd614d3a?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'MOLTEN',
        image: 'https://images.unsplash.com/photo-1551107696-a4b0c5a0d9a2?auto=format&fit=crop&q=80&w=500'
    },
    {
        id: '',
        name: 'ĐỘNG LỰC',
        image: 'https://images.unsplash.com/photo-1579338559194-a162d19bf842?auto=format&fit=crop&q=80&w=500'
    }
]);

const fetchBrandsFromDb = async () => {
    try {
        const res = await dichVuGioiThieu.layDanhSachThuongHieu();
        if (res?.data && Array.isArray(res.data) && res.data.length > 0) {
            brands.value = res.data;
        }
    } catch (e) {
        console.error('Lỗi tải danh sách thương hiệu từ DB:', e);
    }
};

const handleBrandClick = (brand) => {
    if (dragDistance > 8) return;
    const query = {};
    if (brand?.id) {
        query.thuongHieuId = brand.id;
    }
    if (brand?.name) {
        query.keyword = brand.name;
    }
    router.push({
        path: PATH.SHOES,
        query
    });
};

const showBackToTop = ref(false);

const handleScroll = () => {
    showBackToTop.value = window.scrollY > 420;
};

const scrollToTop = () => {
    window.scrollTo({ top: 0, behavior: 'smooth' });
};

onMounted(() => {
    void fetchBrandsFromDb();
    window.addEventListener('scroll', handleScroll, { passive: true });
});

onUnmounted(() => {
    window.removeEventListener('scroll', handleScroll);
});

// Mouse Drag-to-scroll Handlers
const startDrag = (e) => {
    isDragging.value = true;
    dragDistance = 0;
    startX = e.pageX - (marqueeContainer.value?.offsetLeft || 0);
    scrollLeft = marqueeContainer.value?.scrollLeft || 0;
};

const stopDrag = () => {
    setTimeout(() => {
        isDragging.value = false;
    }, 50);
};

const handleMouseLeave = () => {
    isHovered.value = false;
    stopDrag();
};

const onDrag = (e) => {
    if (!isDragging.value || !marqueeContainer.value) return;
    e.preventDefault();
    const x = e.pageX - marqueeContainer.value.offsetLeft;
    const walk = (x - startX) * 1.5;
    dragDistance = Math.abs(walk);
    marqueeContainer.value.scrollLeft = scrollLeft - walk;
};

// Touch Handlers for Mobile
let touchStartX = 0;
let touchScrollLeft = 0;

const onTouchStart = (e) => {
    isDragging.value = true;
    dragDistance = 0;
    touchStartX = e.touches[0].pageX - (marqueeContainer.value?.offsetLeft || 0);
    touchScrollLeft = marqueeContainer.value?.scrollLeft || 0;
};

const onTouchMove = (e) => {
    if (!isDragging.value || !marqueeContainer.value) return;
    const x = e.touches[0].pageX - marqueeContainer.value.offsetLeft;
    const walk = (x - touchStartX) * 1.5;
    dragDistance = Math.abs(walk);
    marqueeContainer.value.scrollLeft = touchScrollLeft - walk;
};

const onTouchEnd = () => {
    setTimeout(() => {
        isDragging.value = false;
    }, 50);
};
</script>

<style scoped lang="scss">
.main-footer-wrapper {
    font-family: 'Inter', sans-serif;
}

/* ── Swiss Brand Index Section ── */
.brand-showcase-section {
    background: #ffffff;
    border-top: 1px solid var(--sw-border, #e6e1d8);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);
    padding: 52px 0 44px;
}

.brand-header-row {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 16px;
    flex-wrap: wrap;
    margin-bottom: 24px;
}

.brand-section-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: clamp(1.35rem, 2.2vw, 1.9rem);
    font-weight: 800;
    letter-spacing: -0.025em;
    color: var(--sw-title, #3a3835);
    margin-top: 8px;
    line-height: 1.15;
}

.brand-marquee-container {
    overflow-x: auto;
    overflow-y: hidden;
    white-space: nowrap;
    cursor: grab;
    user-select: none;
    -webkit-overflow-scrolling: touch;
    scrollbar-width: none;
    &::-webkit-scrollbar {
        display: none;
    }
    padding: 4px 0;

    &:active {
        cursor: grabbing;
    }
}

.brand-track-group {
    display: flex;
    width: max-content;
}

.brand-track {
    display: flex;
    gap: 14px;
    padding-right: 14px;
    flex-shrink: 0;
    animation: seamlessScroll 55s linear infinite;
    will-change: transform;

    &.is-paused {
        animation-play-state: paused;
    }
}

@keyframes seamlessScroll {
    from {
        transform: translateX(0);
    }
    to {
        transform: translateX(-100%);
    }
}

.brand-card-item {
    flex: 0 0 216px;
    width: 216px;
    height: 164px;
    border-radius: 2px;
    overflow: hidden;
    position: relative;
    cursor: pointer;
    border: 1px solid var(--sw-border, #e6e1d8);
    background: var(--sw-surface, #f1ede5);
    transition: border-color 0.2s ease, transform 0.2s ease;

    &:hover {
        transform: translateY(-2px);
        border-color: var(--sw-accent, #4a7c59);

        .brand-name-badge {
            background: var(--sw-accent, #4a7c59);
            border-color: var(--sw-accent, #4a7c59);
            color: #ffffff;
        }
    }

    @media (max-width: 600px) {
        flex: 0 0 156px;
        width: 156px;
        height: 132px;
    }
}

.brand-card-inner {
    width: 100%;
    height: 100%;
    position: relative;
}

.brand-bg-image {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
    filter: grayscale(40%) contrast(1.04);
    transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1), filter 0.3s ease;

    .brand-card-item:hover & {
        transform: scale(1.06);
        filter: grayscale(0%) contrast(1.04);
    }
}

.brand-overlay {
    position: absolute;
    inset: 0;
    background: linear-gradient(180deg, rgba(58, 56, 53, 0.12) 0%, rgba(58, 56, 53, 0.65) 100%);
    display: flex;
    flex-direction: column;
    justify-content: space-between;
    align-items: flex-start;
    padding: 12px 14px;
}

.brand-idx {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.12em;
    color: rgba(255, 255, 255, 0.9);
}

.brand-name-badge {
    color: var(--sw-title, #3a3835);
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 0.88rem;
    font-weight: 800;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    border: 1px solid #ffffff;
    padding: 4px 10px;
    border-radius: 2px;
    background: rgba(255, 255, 255, 0.94);
    transition: background-color 0.18s ease, border-color 0.18s ease, color 0.18s ease;
}

/* ── Cohesive Light Swiss Footer Body ── */
.light-swiss-footer {
    background-color: var(--sw-surface, #f1ede5);
    border-top: 2px solid var(--sw-accent, #4a7c59);
    padding: 56px 0 48px;
    color: var(--sw-ink-2, #475569);
}

.footer-col-index {
    display: block;
    font-family: 'JetBrains Mono', monospace;
    font-size: 10.5px;
    font-weight: 700;
    letter-spacing: 0.14em;
    color: var(--sw-accent, #4a7c59);
    margin-bottom: 8px;
}

.footer-col-header {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 0.95rem;
    font-weight: 800;
    letter-spacing: 0.06em;
    color: var(--sw-title, #3a3835);
    margin-bottom: 16px;
}

.footer-brand-accent {
    color: var(--sw-accent, #4a7c59);
}

.footer-desc-text {
    font-size: 0.875rem;
    line-height: 1.7;
    color: var(--sw-ink-2, #475569);
    margin-bottom: 18px;
}

.footer-badges {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
}

.footer-spec-tag {
    font-family: 'JetBrains Mono', monospace;
    font-size: 10px;
    font-weight: 700;
    letter-spacing: 0.08em;
    color: var(--sw-title, #3a3835);
    background: #ffffff;
    border: 1px solid var(--sw-border, #e6e1d8);
    padding: 4px 8px;
    border-radius: 2px;
}

.footer-nav-list {
    padding-left: 0;
    margin-bottom: 0;
}

.footer-dark-link {
    color: var(--sw-ink-2, #475569);
    text-decoration: none;
    font-size: 0.875rem;
    font-weight: 500;
    transition: color 0.18s ease, transform 0.18s ease;
    display: inline-block;

    &:hover {
        color: var(--sw-accent, #4a7c59) !important;
        transform: translateX(3px);
    }

    &--accent {
        color: var(--sw-accent, #4a7c59);
        font-weight: 700;
    }
}

.footer-phone-link {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    color: var(--sw-title, #3a3835);
    font-weight: 700;
    text-decoration: none;

    &:hover {
        color: var(--sw-accent, #4a7c59);
    }
}

.footer-contact-block {
    font-size: 0.875rem;
    line-height: 1.65;
    color: var(--sw-ink-2, #475569);
}

/* ── Copyright Bar ── */
.footer-copyright-bar {
    background-color: var(--sw-surface-2, #e7e2d7);
    border-top: 1px solid var(--sw-border, #e6e1d8);
    padding: 16px 0;
}

.footer-copyright-inner {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
}

.copyright-text,
.copyright-meta {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11px;
    letter-spacing: 0.06em;
    color: #64748b;
}

.copyright-brand {
    color: var(--sw-accent, #4a7c59);
    font-weight: 700;
    text-decoration: none;

    &:hover {
        text-decoration: underline;
    }
}

.back-to-top-btn {
    position: fixed;
    left: 24px;
    bottom: 24px;
    width: 44px;
    height: 44px;
    border-radius: 2px;
    background: #3a3835;
    border: 1px solid rgba(247, 245, 240, 0.25);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    z-index: 900;
    box-shadow: 0 8px 20px rgba(58, 56, 53, 0.22);
    transition:
        background-color 0.2s ease,
        transform 0.2s ease;

    &:hover {
        background: #4a7c59;
        transform: translateY(-3px);
    }
}

.fade-up-btt-enter-active,
.fade-up-btt-leave-active {
    transition:
        opacity 0.25s ease,
        transform 0.25s ease;
}

.fade-up-btt-enter-from,
.fade-up-btt-leave-to {
    opacity: 0;
    transform: translateY(12px);
}
</style>
