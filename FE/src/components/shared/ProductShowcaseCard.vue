<script setup>
import { computed } from 'vue';
import { dichVuFile } from '@/services/core/dichVuFile';
import defaultShoeImg from '@/assets/images/products/cat_running.jpg';

const props = defineProps({
    product: {
        type: Object,
        required: true
    }
});

const emit = defineEmits(['view-detail']);

const DEFAULT_IMAGE = defaultShoeImg || new URL('/src/assets/images/products/cat_running.jpg', import.meta.url).href;

const isAbsoluteUrl = (v) =>
    typeof v !== 'string' ||
    /^(https?:)?\/\//i.test(v) ||
    v.startsWith('data:') ||
    v.startsWith('blob:') ||
    (v.startsWith('/') && !v.startsWith('/uploads/'));

const isInvalidImage = (v) => {
    if (!v || typeof v !== 'string') return true;
    const lower = v.toLowerCase().trim();
    if (!lower || lower === 'null' || lower === 'undefined' || lower === '[object object]' || lower === 'string') return true;
    return lower.includes('via.placeholder.com') || lower.includes('placeholder.com') || lower.includes('dummyimage.com');
};

const resolveImg = (v) => {
    if (!v || isInvalidImage(v)) return '';
    if (typeof v !== 'string') return '';
    const clean = v.trim();
    if (isAbsoluteUrl(clean)) return clean;
    return dichVuFile.layUrlFile(clean.replace(/^\/+/, ''));
};

const displayImage = computed(() => {
    const p = props.product;
    let raw = p.hinhAnh || p.imageUrl || p.hinhAnhDaiDien;
    const resolved = resolveImg(raw);
    return resolved || DEFAULT_IMAGE;
});

const handleImgError = (e) => {
    if (!e || !e.target) return;
    if (e.target.getAttribute('data-fallback') === 'true') return;
    e.target.setAttribute('data-fallback', 'true');
    e.target.src = DEFAULT_IMAGE;
};

const formatPrice = (price) => {
    if (!price && price !== 0) return 'Liên hệ';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

const originalPrice = computed(() => {
    if (props.product.giaGoc && Number(props.product.giaGoc) > Number(props.product.giaBan)) {
        return props.product.giaGoc;
    }
    return null;
});
</script>

<template>
    <div class="product-showcase-card elevation-2" @click="emit('view-detail', product.idSanPham)">
        <div class="card-inner">
            <!-- Visual Section -->
            <div class="visual-section">
                <v-img
                    :src="displayImage"
                    cover
                    class="product-image"
                    @error="handleImgError"
                >
                    <template v-slot:placeholder>
                        <div class="d-flex align-center justify-center fill-height bg-grey-lighten-4">
                            <v-progress-circular indeterminate size="20" width="2" color="primary" />
                        </div>
                    </template>
                </v-img>

                <div class="brand-tag">
                    {{ product.tenThuongHieu || 'AeroStride' }}
                </div>

                <div v-if="product.phanTramGiam && Number(product.phanTramGiam) > 0" class="discount-badge">
                    -{{ Math.round(product.phanTramGiam) }}%
                </div>
            </div>

            <!-- Info Section -->
            <div class="info-section pa-3">
                <h4 class="product-title mb-1" :title="product.tenSanPham">
                    {{ product.tenSanPham }}
                </h4>

                <div class="price-wrap mb-2">
                    <span class="current-price">{{ formatPrice(product.giaBan) }}</span>
                    <span v-if="originalPrice" class="old-price ml-2">
                        {{ formatPrice(originalPrice) }}
                    </span>
                </div>

                <!-- Attributes Info -->
                <div class="d-flex ga-1 mb-3 flex-wrap">
                    <span v-if="product.tenDotGiamGia" class="attr-chip discount-chip">
                        {{ product.tenDotGiamGia }}
                    </span>
                    <span v-else-if="product.phanTramGiam && Number(product.phanTramGiam) > 0" class="attr-chip discount-chip">
                        Sale -{{ Math.round(product.phanTramGiam) }}%
                    </span>
                    <span v-if="product.kichThuoc" class="attr-chip">Size {{ product.kichThuoc }}</span>
                    <span v-if="product.chatLieu" class="attr-chip">{{ product.chatLieu }}</span>
                    <span v-if="product.soLuong > 0" class="attr-chip in-stock">Còn hàng</span>
                </div>

                <!-- Action Button -->
                <v-btn
                    block
                    color="primary"
                    variant="flat"
                    rounded="lg"
                    size="small"
                    class="view-btn font-weight-bold text-none"
                    @click.stop="emit('view-detail', product.idSanPham)"
                >
                    <span class="mr-1">Xem chi tiết</span>
                    <v-icon size="14">mdi-arrow-right</v-icon>
                </v-btn>
            </div>
        </div>
    </div>
</template>

<style scoped lang="scss">
.product-showcase-card {
    background: #ffffff;
    border-radius: 2px;
    width: 224px;
    min-width: 224px;
    max-width: 224px;
    flex-shrink: 0;
    transition: border-color 0.2s ease, transform 0.2s ease;
    border: 1px solid #e2e8f0;
    box-shadow: none !important;
    cursor: pointer;

    &:hover {
        transform: translateY(-2px);
        border-color: var(--sw-accent, #4a7c59);

        .product-image {
            transform: scale(1.06);
        }

        .view-btn {
            background: var(--sw-accent-hover, #3b6648) !important;
        }
    }
}

.visual-section {
    position: relative;
    height: 140px;
    overflow: hidden;
    background: var(--sw-surface, #f1ede5);
    border-bottom: 1px solid var(--sw-border, #e6e1d8);

    .product-image {
        height: 100%;
        width: 100%;
        transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
    }

    .brand-tag {
        position: absolute;
        top: 8px;
        left: 8px;
        background: var(--sw-title, #3a3835);
        color: #ffffff;
        padding: 3px 7px;
        border-radius: 2px;
        font-family: 'JetBrains Mono', monospace;
        font-size: 0.62rem;
        font-weight: 700;
        letter-spacing: 0.08em;
        text-transform: uppercase;
    }

    .discount-badge {
        position: absolute;
        top: 8px;
        right: 8px;
        background: var(--sw-accent, #4a7c59);
        color: #ffffff;
        padding: 3px 6px;
        border-radius: 2px;
        font-family: 'JetBrains Mono', monospace;
        font-variant-numeric: tabular-nums;
        font-size: 0.64rem;
        font-weight: 700;
    }
}

.product-title {
    font-family: 'Be Vietnam Pro', sans-serif;
    font-size: 0.84rem;
    font-weight: 700;
    color: var(--sw-title, #3a3835);
    line-height: 1.3;
    height: 2.2rem;
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
}

.price-wrap {
    display: flex;
    align-items: baseline;
    .current-price {
        font-family: 'JetBrains Mono', monospace;
        font-variant-numeric: tabular-nums;
        font-size: 0.92rem;
        font-weight: 700;
        color: var(--sw-title, #3a3835);
    }
    .old-price {
        font-family: 'JetBrains Mono', monospace;
        font-variant-numeric: tabular-nums;
        font-size: 0.7rem;
        color: #94a3b8;
        text-decoration: line-through;
        font-weight: 500;
    }
}

.attr-chip {
    font-family: 'JetBrains Mono', monospace;
    font-size: 0.62rem;
    background: var(--sw-surface, #f1ede5);
    border: 1px solid var(--sw-border, #e6e1d8);
    color: #475569;
    padding: 2px 6px;
    border-radius: 2px;
    font-weight: 600;

    &.discount-chip {
        background: var(--sw-accent-soft, #edf5f0);
        color: var(--sw-accent, #4a7c59);
        border-color: var(--sw-accent-border, #c5dec9);
        font-weight: 700;
    }

    &.in-stock {
        background: #ecfdf5;
        color: #059669;
        border-color: #a7f3d0;
    }
}

.view-btn {
    height: 34px !important;
    border-radius: 2px !important;
    font-family: 'Be Vietnam Pro', sans-serif !important;
    font-size: 0.72rem !important;
    letter-spacing: 0.06em !important;
    text-transform: uppercase !important;
    background: var(--sw-accent, #4a7c59) !important;
    color: #ffffff !important;
    transition: background-color 0.18s ease;
}
</style>
