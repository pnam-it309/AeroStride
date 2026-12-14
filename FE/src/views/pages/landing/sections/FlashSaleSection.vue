<script setup>
import { ref, onMounted, onBeforeUnmount, computed } from 'vue';
import { useRouter } from 'vue-router';
import { dichVuLanding } from '@/services/public/dichVuLanding';
import { formatCurrency } from '@/utils/formatters';
import shoe1Img from '@/assets/images/products/cat_running.jpg';
import shoe2Img from '@/assets/images/products/cat_training.jpg';
import shoe3Img from '@/assets/images/products/cat_speed.jpg';
import shoe4Img from '@/assets/images/products/s4.jpg';
import shoe5Img from '@/assets/images/products/s7.jpg';
import shoe6Img from '@/assets/images/products/s11.jpg';

const FALLBACK_SHOES = [shoe1Img, shoe2Img, shoe3Img, shoe4Img, shoe5Img, shoe6Img];

const getDeterministicFallback = (id) => {
    if (!id) return shoe1Img;
    let hash = 0;
    const str = String(id);
    for (let i = 0; i < str.length; i++) {
        hash = (hash << 5) - hash + str.charCodeAt(i);
        hash = Math.trunc(hash);
    }
    const idx = Math.abs(hash) % FALLBACK_SHOES.length;
    return FALLBACK_SHOES[idx];
};

const handleImgError = (e, id) => {
    const target = e?.target || (e && e.tagName ? e : null);
    if (!target) return;
    if (target.getAttribute('data-fallback') === 'true') return;
    target.setAttribute('data-fallback', 'true');
    target.src = getDeterministicFallback(id);
};

const router = useRouter();

const flashSale = ref(null);
const loading = ref(true);
const remainingSeconds = ref(0);
let timerInterval = null;

const hours = computed(() => {
    const h = Math.floor(remainingSeconds.value / 3600);
    return String(h).padStart(2, '0');
});

const minutes = computed(() => {
    const m = Math.floor((remainingSeconds.value % 3600) / 60);
    return String(m).padStart(2, '0');
});

const seconds = computed(() => {
    const s = remainingSeconds.value % 60;
    return String(s).padStart(2, '0');
});

const startCountdown = () => {
    if (timerInterval) clearInterval(timerInterval);

    timerInterval = setInterval(() => {
        if (remainingSeconds.value > 0) {
            remainingSeconds.value--;
        } else {
            clearInterval(timerInterval);
            // Refresh flash sale state when timer reaches 0
            void loadFlashSale();
        }
    }, 1000);
};

const loadFlashSale = async () => {
    loading.value = true;
    try {
        const data = await dichVuLanding.layFlashSale();
        flashSale.value = data;
        if (data && data.remainingMillis) {
            remainingSeconds.value = Math.floor(data.remainingMillis / 1000);
            startCountdown();
        }
    } catch (e) {
        console.error('Lỗi tải Flash Sale:', e);
    } finally {
        loading.value = false;
    }
};

const goToProduct = (idSanPham) => {
    if (idSanPham) {
        router.push(`/products/${idSanPham}`);
    } else {
        router.push('/products');
    }
};

onMounted(() => {
    void loadFlashSale();
});

onBeforeUnmount(() => {
    if (timerInterval) clearInterval(timerInterval);
});
</script>

<template>
    <section v-if="flashSale && flashSale.items && flashSale.items.length > 0" class="flash-sale-section py-12">
        <v-container class="max-w-7xl">
            <!-- Flash Sale Main Container Card -->
            <div class="flash-sale-container rounded-3xl overflow-hidden elevation-8">
                <!-- Header Banner -->
                <div class="flash-sale-banner pa-6 pa-md-8 d-flex flex-column flex-md-row align-center justify-space-between gap-6">
                    <div class="d-flex align-center gap-4 text-center text-md-left">
                        <div class="lightning-badge">
                            <v-icon icon="mdi-flash" size="36" color="amber-accent-2" class="lightning-pulse" />
                        </div>
                        <div>
                            <div class="d-flex align-center flex-wrap justify-center justify-md-start gap-2 mb-1">
                                <h2 class="text-h4 font-weight-black text-white tracking-tight uppercase mb-0">FLASH SALE GIỜ VÀNG</h2>
                                <v-chip
                                    v-if="flashSale.khungGio"
                                    color="amber-lighten-4"
                                    variant="flat"
                                    class="text-amber-darken-4 font-weight-black px-3"
                                >
                                    ⏰ {{ flashSale.khungGio }}
                                </v-chip>
                            </div>
                            <p class="text-subtitle-1 text-amber-100 font-weight-medium mb-0">
                                {{
                                    flashSale.isHappening
                                        ? 'Ưu đãi cực sốc - Số lượng có hạn - Săn ngay kẻo lỡ!'
                                        : 'Khung giờ vàng sắp diễn ra, chuẩn bị săn deal!'
                                }}
                            </p>
                        </div>
                    </div>

                    <!-- Countdown Timer Display -->
                    <div class="countdown-wrapper d-flex align-center gap-3">
                        <span class="text-caption font-weight-bold text-amber-200 uppercase letter-spacing-1">
                            {{ flashSale.isHappening ? 'KẾT THÚC SAU:' : 'BẮT ĐẦU TRONG:' }}
                        </span>
                        <div class="d-flex align-center gap-1.5 timer-boxes">
                            <div class="timer-unit">
                                <div class="timer-number">{{ hours }}</div>
                                <div class="timer-label">Giờ</div>
                            </div>
                            <span class="timer-colon">:</span>
                            <div class="timer-unit">
                                <div class="timer-number">{{ minutes }}</div>
                                <div class="timer-label">Phút</div>
                            </div>
                            <span class="timer-colon">:</span>
                            <div class="timer-unit pulse-sec">
                                <div class="timer-number">{{ seconds }}</div>
                                <div class="timer-label">Giây</div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Products Carousel / Grid -->
                <div class="flash-sale-products-body pa-6 pa-md-8">
                    <v-row>
                        <v-col v-for="item in flashSale.items" :key="item.id" cols="12" sm="6" md="4" lg="3">
                            <v-card
                                class="flash-product-card rounded-2xl overflow-hidden h-100 d-flex flex-column transition-all cursor-pointer"
                                elevation="2"
                                @click="goToProduct(item.idSanPham)"
                            >
                                <!-- Thumbnail Box -->
                                <div class="product-img-wrapper position-relative overflow-hidden">
                                    <v-img
                                        :src="item.hinhAnh || getDeterministicFallback(item.idSanPham || item.id)"
                                        height="220"
                                        cover
                                        class="product-img bg-slate-50"
                                        loading="lazy"
                                        decoding="async"
                                        @error="(e) => handleImgError(e, item.idSanPham || item.id)"
                                    >
                                        <template #placeholder>
                                            <div class="d-flex align-center justify-center fill-height bg-slate-100">
                                                <v-icon icon="mdi-shoe-sneaker" size="48" color="slate-300" />
                                            </div>
                                        </template>
                                    </v-img>

                                    <!-- Discount Badge -->
                                    <div class="discount-badge">
                                        <span class="font-weight-black text-body-2">-{{ item.phanTramGiam || 30 }}%</span>
                                        <span class="text-xxs uppercase">GIẢM</span>
                                    </div>

                                    <!-- Hot Flame Tag -->
                                    <div class="hot-tag">
                                        <v-icon icon="mdi-fire" size="14" color="white" />
                                        <span>GIẢM SỐC</span>
                                    </div>
                                </div>

                                <!-- Card Content -->
                                <div class="pa-4 d-flex flex-column flex-grow-1 justify-space-between bg-white">
                                    <div>
                                        <div class="text-caption font-weight-bold text-slate-400 uppercase tracking-wider mb-1">
                                            {{ item.tenThuongHieu || 'AeroStride' }}
                                        </div>
                                        <h3
                                            class="text-subtitle-1 font-weight-bold text-slate-900 line-clamp-1 mb-1"
                                            :title="item.tenSanPham"
                                        >
                                            {{ item.tenSanPham }}
                                        </h3>
                                        <div class="d-flex align-center gap-2 mb-3">
                                            <v-chip size="x-small" variant="outlined" color="slate-600" class="font-weight-medium">
                                                Size: {{ item.tenKichThuoc }}
                                            </v-chip>
                                            <v-chip size="x-small" variant="outlined" color="slate-600" class="font-weight-medium">
                                                Màu: {{ item.tenMauSac }}
                                            </v-chip>
                                        </div>
                                    </div>

                                    <div>
                                        <!-- Price -->
                                        <div class="d-flex align-baseline gap-2 mb-3">
                                            <span class="text-h6 font-weight-black text-red-darken-2">
                                                {{ formatCurrency(item.giaFlashSale) }}
                                            </span>
                                            <span class="text-caption text-slate-400 text-decoration-line-through">
                                                {{ formatCurrency(item.giaGoc) }}
                                            </span>
                                        </div>

                                        <!-- Progress Bar of Sold Items -->
                                        <div class="stock-progress-box mb-3">
                                            <div
                                                class="d-flex justify-space-between text-caption font-weight-bold text-amber-darken-4 mb-1"
                                            >
                                                <span>🔥 Đã bán {{ item.daBan || 12 }} đôi</span>
                                                <span>Còn {{ item.soLuong || 5 }} đôi</span>
                                            </div>
                                            <div class="progress-bar-track">
                                                <div
                                                    class="progress-bar-fill"
                                                    :style="{
                                                        width: `${Math.min(100, Math.max(25, (item.daBan / ((item.daBan || 12) + (item.soLuong || 5))) * 100))}%`
                                                    }"
                                                ></div>
                                            </div>
                                        </div>

                                        <!-- Action Button -->
                                        <v-btn
                                            block
                                            color="red-darken-2"
                                            variant="flat"
                                            class="rounded-xl font-weight-bold text-white shadow-md buy-now-btn"
                                            prepend-icon="mdi-cart-plus"
                                        >
                                            SĂN DEAL NGAY
                                        </v-btn>
                                    </div>
                                </div>
                            </v-card>
                        </v-col>
                    </v-row>
                </div>
            </div>
        </v-container>
    </section>
</template>

<style scoped>
.flash-sale-container {
    background: #ffffff;
    border: 1px solid #e6e1d8;
    border-top: 3px solid #4a7c59;
    border-radius: 2px !important;
    box-shadow: none !important;
}

.flash-sale-banner {
    background: #f1ede5;
    border-bottom: 1px solid #e6e1d8;
    color: #3a3835 !important;
}

.flash-sale-banner :deep(.text-white) {
    color: #3a3835 !important;
}

.flash-sale-banner :deep(.text-amber-100),
.flash-sale-banner :deep(.text-amber-200) {
    color: #475569 !important;
}

.lightning-badge {
    width: 48px;
    height: 48px;
    background: #4a7c59;
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px solid #4a7c59;
}

.lightning-pulse {
    animation: none;
}

@keyframes flashGlow {
    0%,
    100% {
        transform: scale(1);
    }
    50% {
        transform: scale(1.06);
    }
}

.countdown-wrapper {
    background: #ffffff;
    padding: 8px 14px;
    border-radius: 2px;
    border: 1px solid #e6e1d8;
}

.timer-boxes {
    font-family: 'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
}

.timer-unit {
    background: #edf5f0;
    color: #4a7c59;
    border-radius: 2px;
    padding: 6px 10px;
    text-align: center;
    min-width: 48px;
    border: 1px solid #c5dec9;
    box-shadow: none;
}

.timer-number {
    font-size: 1.2rem;
    font-weight: 800;
    line-height: 1.1;
    color: #4a7c59;
}

.timer-label {
    font-size: 0.62rem;
    text-transform: uppercase;
    color: #64748b;
    font-weight: 700;
}

.timer-colon {
    font-size: 1.2rem;
    font-weight: 800;
    color: #4a7c59;
}

.flash-sale-products-body {
    background: #ffffff;
}

.flash-product-card {
    border: 1px solid #e6e1d8;
    border-radius: 2px !important;
    box-shadow: none !important;
    transition:
        border-color 0.2s ease,
        transform 0.2s ease;
}

.flash-product-card:hover {
    transform: translateY(-2px);
    border-color: #4a7c59;
    box-shadow: none !important;
}

.flash-product-card:hover .product-img {
    transform: scale(1.05);
}

.product-img-wrapper {
    background: #f1ede5;
    border-bottom: 1px solid #e6e1d8;
}

.product-img {
    transition: transform 0.35s ease;
}

.discount-badge {
    position: absolute;
    top: 10px;
    right: 10px;
    background: #4a7c59;
    color: #ffffff;
    padding: 4px 8px;
    border-radius: 2px;
    display: flex;
    flex-direction: column;
    align-items: center;
    line-height: 1;
    z-index: 2;
}

.hot-tag {
    position: absolute;
    bottom: 10px;
    left: 10px;
    background: #3a3835;
    color: #ffffff;
    font-size: 0.65rem;
    font-weight: 800;
    letter-spacing: 0.08em;
    padding: 3px 8px;
    border-radius: 2px;
    display: flex;
    align-items: center;
    gap: 3px;
    z-index: 2;
}

.text-xxs {
    font-size: 0.6rem;
    font-weight: 800;
    opacity: 0.9;
}

.stock-progress-box {
    background: #edf5f0;
    border: 1px solid #c5dec9;
    border-radius: 2px;
    padding: 6px 10px;
}

.progress-bar-track {
    width: 100%;
    height: 6px;
    background: #f8d8ce;
    border-radius: 0;
    overflow: hidden;
}

.progress-bar-fill {
    height: 100%;
    background: #4a7c59;
    border-radius: 0;
    transition: width 0.5s ease;
}

.buy-now-btn {
    background: #4a7c59 !important;
    border-radius: 2px !important;
    letter-spacing: 0.06em;
    transition: background-color 0.18s ease;
}

.buy-now-btn:hover {
    background: #3b6648 !important;
    filter: none;
    transform: none;
}

.line-clamp-1 {
    display: -webkit-box;
    -webkit-line-clamp: 1;
    -webkit-box-orient: vertical;
    overflow: hidden;
}
</style>
