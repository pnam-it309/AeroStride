<script setup>
import { ref, onMounted, onUnmounted, computed, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import PromotionBar from '@/components/shared/PromotionBar.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import SizeGuideModal from '@/components/shared/SizeGuideModal.vue';
import { useRecentlyViewed } from '@/composables/useRecentlyViewed';
import { useProductCompare } from '@/composables/useProductCompare';
import { dichVuYeuThich } from '@/services/public/dichVuYeuThich';

import { dichVuSanPhamPublic } from '@/services/public/dichVuSanPhamPublic';
import { dichVuKhachHang } from '@/services/public/dichVuKhachHang';
import api from '@/services/apiService';
import { useCartStore } from '@/stores/cartStore';
import { useToastStore } from '@/stores/toastStore';
import { useAuthStore } from '@/stores/authStore';
import { useSeoMeta } from '@/composables/useSeoMeta';
import { PATH } from '@/router/routePaths';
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

const route = useRoute();
const router = useRouter();
const cartStore = useCartStore();
const toastStore = useToastStore();
const authStore = useAuthStore();
const loading = ref(true);
const product = ref(null);
const userProfile = ref(null);
const selectedColor = ref(null);
const selectedSize = ref(null);
const selectedQuantity = ref(1);
const activeSlide = ref(0);
const isFavorite = ref(false);
const addingToCart = ref(false);
const recommendedProducts = ref([]);
const reviews = ref([]);
const totalReviews = ref(0);
const averageRating = ref(0);
const reviewsLoading = ref(false);
const reviewPreviewImage = ref('');
const showSizeGuide = ref(false);
const { addRecentlyViewed, getOtherRecentlyViewed } = useRecentlyViewed();
const { addCompare } = useProductCompare();

const handleCompareProduct = () => {
    if (!product.value?.id) return;
    const res = addCompare(product.value.id);
    if (res.added) {
        toastStore.success('Đã thêm vào bảng so sánh! Chuyển tới trang So sánh...');
        router.push(PATH.SO_SANH);
    } else if (res.reason === 'exists') {
        router.push(PATH.SO_SANH);
    } else {
        toastStore.warning('Bảng so sánh đã đủ 3 đôi giày. Mở bảng so sánh để chỉnh sửa.');
        router.push(PATH.SO_SANH);
    }
};

const recentlyViewedProducts = computed(() => (product.value?.id ? getOtherRecentlyViewed(product.value.id) : []));

watch(
    () => product.value,
    (p) => {
        if (p?.id) {
            addRecentlyViewed({
                id: p.id,
                tenSanPham: p.tenSanPham,
                tenThuongHieu: p.tenThuongHieu,
                hinhAnh: p.hinhAnh || allImages.value?.[0] || '',
                giaBanThapNhat: p.giaBanThapNhat || activeVariant.value?.giaBan || 0
            });
        }
    }
);

const shareProductLink = async () => {
    const shareUrl = window.location.href;
    const shareTitle = product.value?.tenSanPham || 'AeroStride';
    try {
        if (navigator.share) {
            await navigator.share({ title: shareTitle, url: shareUrl });
            return;
        }
        await navigator.clipboard.writeText(shareUrl);
        toastStore.success('Đã sao chép liên kết sản phẩm!');
    } catch {
        toastStore.info('Bạn có thể sao chép đường dẫn trên thanh địa chỉ.');
    }
};

const handleSelectSizeFromGuide = (size) => {
    selectedSize.value = size;
    toastStore.success(`Đã chọn ${size}`);
};

const notifyEmail = ref(authStore.user?.email || '');
const notifyLoading = ref(false);
const notifySubscribed = ref(false);

const isValidEmail = (val) => {
    const trimmed = String(val || '').trim();
    if (!trimmed || trimmed.length > 254 || /\s/.test(trimmed)) return false;
    const at = trimmed.indexOf('@');
    const dot = trimmed.lastIndexOf('.');
    return at > 0 && trimmed.indexOf('@', at + 1) === -1 && dot > at + 1 && dot < trimmed.length - 1;
};

const submitBackInStock = async () => {
    if (!selectedVariant.value?.id) {
        toastStore.warning('Vui lòng chọn màu sắc và kích cỡ hết hàng.');
        return;
    }
    const email = (notifyEmail.value || '').trim();
    if (!isValidEmail(email)) {
        toastStore.warning('Vui lòng nhập địa chỉ email hợp lệ.');
        return;
    }
    notifyLoading.value = true;
    try {
        const res = await api.post('/customer/back-in-stock/subscribe', {
            email,
            idChiTietSanPham: selectedVariant.value.id
        });
        notifySubscribed.value = true;
        toastStore.success(res.data?.message || 'Đã đăng ký nhận thông báo khi có hàng lại!');
    } catch (error) {
        toastStore.error(error?.response?.data?.message || 'Không thể đăng ký thông báo.');
    } finally {
        notifyLoading.value = false;
    }
};

watch(selectedVariant, () => {
    notifySubscribed.value = false;
});
const ratingCounts = ref({ 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 });
const selectedFilter = ref('all');

const parseReviewImages = (raw) => {
    if (!raw) return [];
    if (Array.isArray(raw)) return raw.filter(Boolean);
    if (typeof raw === 'string') {
        const trimmed = raw.trim();
        if (!trimmed) return [];
        if (trimmed.startsWith('[')) {
            try {
                const parsed = JSON.parse(trimmed);
                return Array.isArray(parsed) ? parsed.filter(Boolean) : [];
            } catch {
                return [];
            }
        }
        return [trimmed];
    }
    return [];
};

const filteredReviews = computed(() => {
    if (selectedFilter.value === 'all') return reviews.value;
    return reviews.value.filter((r) => Math.floor(r.diemDanhGia || r.rating || 5) === Number(selectedFilter.value));
});

// State cho xem chi tiết ảnh / Lightbox modal
const showImageLightbox = ref(false);
const lightboxIndex = ref(0);

const openImageLightbox = (index = activeSlide.value) => {
    if (!allImages.value || allImages.value.length === 0) return;
    lightboxIndex.value = typeof index === 'number' ? index : activeSlide.value;
    showImageLightbox.value = true;
};

const nextLightboxImage = () => {
    if (allImages.value.length <= 1) return;
    lightboxIndex.value = (lightboxIndex.value + 1) % allImages.value.length;
};

const prevLightboxImage = () => {
    if (allImages.value.length <= 1) return;
    lightboxIndex.value = (lightboxIndex.value - 1 + allImages.value.length) % allImages.value.length;
};

const fetchProduct = async () => {
    loading.value = true;
    try {
        const data = await dichVuSanPhamPublic.layChiTietSanPham(route.params.id);
        product.value = data;
    } catch (error) {
        console.error('Error fetching product:', error);
    } finally {
        loading.value = false;
    }
};

const fetchRecommendations = async () => {
    try {
        const data = await dichVuSanPhamPublic.layDanhSachSanPham({ page: 1, size: 4 });
        recommendedProducts.value = data.content || [];
    } catch (error) {
        console.error('Error fetching recommendations:', error);
    }
};

const fetchReviews = async () => {
    reviewsLoading.value = true;
    try {
        const res = await api.get(`/customer/review/product/${route.params.id}`);
        const data = res.data?.data || res.data;
        if (data) {
            const list = data.content || (Array.isArray(data) ? data : []);
            reviews.value = list;
            totalReviews.value = data.totalElements ?? list.length;

            // Tính toán breakdown
            const counts = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
            let sum = 0;

            if (list.length > 0) {
                list.forEach((r) => {
                    const score = Number(r.diemDanhGia || r.rating || 5);
                    if (score >= 1 && score <= 5) {
                        counts[Math.floor(score)] = (counts[Math.floor(score)] || 0) + 1;
                    }
                    sum += score;
                });
                averageRating.value = (sum / list.length).toFixed(1);
            } else {
                averageRating.value = 0;
            }
            ratingCounts.value = counts;
        }
    } catch (error) {
        console.error('Error fetching reviews:', error);
    } finally {
        reviewsLoading.value = false;
    }
};

const { setProductSeo } = useSeoMeta();

const handleRealtimeStockUpdate = (event) => {
    const detail = event.detail;
    if (!detail || !product.value) return;

    const variantId = detail.id;
    const productId = detail.idSanPham;
    const isSameProduct =
        (productId && String(productId) === String(product.value.id)) ||
        (product.value.chiTietSanPhams && product.value.chiTietSanPhams.some((v) => String(v.id) === String(variantId)));

    if (!isSameProduct) return;

    if (product.value.chiTietSanPhams) {
        const found = product.value.chiTietSanPhams.find((v) => String(v.id) === String(variantId));
        if (found) {
            const newStock = Number(detail.soLuongTon) || 0;
            found.soLuong = newStock;

            // Tính lại totalStock
            product.value.totalStock = product.value.chiTietSanPhams.reduce((sum, v) => sum + (v.soLuong || 0), 0);

            // Tính lại stockByColor
            if (found.mauSac?.ten && product.value.stockByColor) {
                product.value.stockByColor[found.mauSac.ten] = product.value.chiTietSanPhams
                    .filter((v) => v.mauSac?.ten === found.mauSac.ten)
                    .reduce((sum, v) => sum + (v.soLuong || 0), 0);
            }

            // Nếu khách đang chọn đúng biến thể này
            if (selectedVariant.value && String(selectedVariant.value.id) === String(variantId)) {
                if (newStock === 0) {
                    showStockAlert(
                        'Sản phẩm vừa hết hàng',
                        `Biến thể bạn đang chọn (${found.mauSac?.ten || ''} - Size ${found.kichThuoc?.ten || ''}) vừa hết hàng trong kho. Vui lòng chọn màu sắc hoặc kích cỡ khác.`
                    );
                } else if (newStock < selectedQuantity.value) {
                    selectedQuantity.value = newStock;
                    showStockAlert(
                        'Số lượng tồn kho vừa cập nhật',
                        `Biến thể bạn đang chọn vừa được cập nhật số lượng tồn kho còn ${newStock} sản phẩm.`
                    );
                }
            }
        }
    }
};

onMounted(() => {
    void fetchProduct();
    void fetchRecommendations();
    void fetchReviews();
    fetchUserProfile();
    window.addEventListener('product-stock-update', handleRealtimeStockUpdate);
});

onUnmounted(() => {
    window.removeEventListener('product-stock-update', handleRealtimeStockUpdate);
});

watch(
    () => route.params.id,
    (newId) => {
        if (newId) {
            selectedColor.value = null;
            selectedSize.value = null;
            selectedQuantity.value = 1;
            activeSlide.value = 0;
            void fetchProduct();
            void fetchRecommendations();
            void fetchReviews();
        }
    }
);

import { isFavorite as checkIsFavorite, toggleFavorite as toggleFavUtil } from '@/utils/favoritesUtil';

// Cập nhật SEO và trạng thái Yêu thích khi product data load xong
watch(product, (newProduct) => {
    if (newProduct) {
        setProductSeo(newProduct);
        isFavorite.value = checkIsFavorite(newProduct.id);
    }
});

const productDescription = computed(() => {
    const desc = product.value?.moTaChiTiet || product.value?.moTa || product.value?.moTaNgan;
    if (desc && typeof desc === 'string' && desc.trim() && desc.trim() !== 'null' && desc.trim() !== 'undefined') {
        return desc.trim();
    }
    return 'Chưa có mô tả chi tiết cho sản phẩm này.';
});

const formatPrice = (price) => {
    if (!price) return '0 ₫';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price);
};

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
    return isPlaceholderImageUrl(v);
};

const resolveImg = (v) => {
    if (!v || isInvalidImage(v)) return '';
    if (typeof v !== 'string') return '';
    const clean = v.trim();
    if (isAbsoluteUrl(clean)) return clean;
    return dichVuFile.layUrlFile(clean.replace(/^\/+/, ''));
};

import { optimizeImageUrl, isPlaceholderImageUrl } from '@/utils/imageDisplay';

const getValidImgUrl = (raw, width = 800, quality = 75) => {
    if (!raw) return null;
    let url = typeof raw === 'object' ? raw.duongDanAnh || raw.hinhAnh || raw.url || '' : raw;
    const resolved = resolveImg(url);
    if (!resolved || isInvalidImage(resolved)) return null;
    return optimizeImageUrl(resolved, width, quality);
};

const handleImgError = (e) => {
    if (!e || !e.target) return;
    if (e.target.getAttribute('data-fallback') === 'true') return;
    e.target.setAttribute('data-fallback', 'true');
    e.target.src = getDeterministicFallback(product.value?.id || product.value?.maSanPham);
};

const colors = computed(() => product.value?.availableColors || []);

const sizes = computed(() => {
    if (!product.value?.availableSizesByColor || !selectedColor.value) return [];
    return product.value.availableSizesByColor[selectedColor.value] || [];
});

watch(selectedColor, () => {
    selectedSize.value = null; // Reset size when color changes
});

const colorHexMap = computed(() => {
    const map = {};
    if (product.value?.variants) {
        product.value.variants.forEach((v) => {
            if (v.tenMauSac && v.maMauHex) {
                map[v.tenMauSac] = v.maMauHex;
            }
        });
    }
    const defaultHex = {
        Đen: '#0B1329',
        Trắng: '#FFFFFF',
        Đỏ: '#E53935',
        'Xanh dương': '#1976D2',
        'Xanh lá': '#4CAF50',
        Vàng: '#FFEB3B',
        Xám: '#9E9E9E',
        Hồng: '#E91E63',
        Cam: '#FF9800'
    };
    return { ...defaultHex, ...map };
});

const discountPercent = computed(() => {
    if (selectedVariant.value && selectedVariant.value.phanTramGiam) {
        return Number(selectedVariant.value.phanTramGiam) || 0;
    }
    return 0;
});

const currentPrice = computed(() => {
    if (selectedVariant.value) {
        return selectedVariant.value.giaBan || 0;
    }
    return product.value?.minPrice || 0;
});

const oldPrice = computed(() => {
    if (
        selectedVariant.value &&
        selectedVariant.value.giaGoc &&
        Number(selectedVariant.value.giaGoc) > Number(selectedVariant.value.giaBan)
    ) {
        return selectedVariant.value.giaGoc;
    }
    return null;
});

const activeDiscountName = computed(() => {
    return selectedVariant.value?.tenDotGiamGia || null;
});

const formattedCurrentPrice = computed(() => formatPrice(currentPrice.value));
const formattedOldPrice = computed(() => (oldPrice.value ? formatPrice(oldPrice.value) : null));

const deliveryDateText = computed(() => {
    const today = new Date();
    const fromDate = new Date(today);
    fromDate.setDate(today.getDate() + 2);
    const toDate = new Date(today);
    toDate.setDate(today.getDate() + 4);

    const formatDayMonth = (date) => {
        const d = String(date.getDate()).padStart(2, '0');
        const m = String(date.getMonth() + 1).padStart(2, '0');
        return `${d}/${m}`;
    };

    return `Còn hàng — Giao dự kiến ${formatDayMonth(fromDate)}–${formatDayMonth(toDate)}`;
});

const buyNow = async () => {
    if (!product.value) return;

    if (!selectedColor.value) {
        toastStore.showToast('Vui lòng chọn màu sắc', 'warning');
        return;
    }

    if (!selectedSize.value) {
        toastStore.showToast('Vui lòng chọn kích thước', 'warning');
        return;
    }

    const variant = selectedVariant.value;
    if (!variant || variant.soLuong <= 0) {
        showStockAlert(
            'Sản phẩm đã hết hàng',
            'Phiên bản màu sắc và kích thước này hiện đã hết hàng trong kho. Vui lòng chọn phiên bản khác.'
        );
        return;
    }

    const inCart = cartStore.items.find((i) => i.idChiTietSanPham === variant.id)?.soLuong || 0;
    const availableStock = variant.soLuong || 0;

    if (inCart >= availableStock && availableStock > 0) {
        // Đã có tối đa số lượng trong giỏ hàng, chuyển hướng thẳng đến checkout
        router.push('/checkout');
        return;
    }

    if (inCart + selectedQuantity.value > availableStock && availableStock > 0) {
        const remaining = availableStock - inCart;
        showStockAlert(
            'Không đủ số lượng trong kho',
            `Sản phẩm này hiện chỉ còn ${availableStock} sản phẩm trong kho. Bạn đã có ${inCart} sản phẩm trong giỏ hàng, chỉ có thể mua thêm tối đa ${remaining} sản phẩm nữa.`
        );
        toastStore.showToast(`Số lượng trong kho không đủ (đã có ${inCart} trong giỏ, còn lại ${remaining})`, 'warning');
        return;
    }

    try {
        const result = await cartStore.addToCart({
            idChiTietSanPham: variant.id,
            soLuong: selectedQuantity.value,
            tenSanPham: product.value?.ten || product.value?.tenSanPham || '',
            hinhAnh: variant.images?.[0]?.duongDanAnh || product.value?.hinhAnh || '',
            tenMauSac: variant.tenMauSac || selectedColor.value || '',
            tenKichThuoc: variant.tenKichThuoc || selectedSize.value || '',
            giaBan: currentPrice.value || variant.giaBan || displayPrice.value || 0,
            giaGoc: oldPrice.value || null,
            phanTramGiam: discountPercent.value || null,
            tenDotGiamGia: activeDiscountName.value || null,
            soLuongTonKho: variant.soLuong || 0
        });
        if (result?.success) {
            router.push('/checkout');
        } else {
            toastStore.showToast(result?.message || 'Không thể tiến hành thanh toán', 'warning');
        }
    } catch (e) {
        toastStore.showToast('Có lỗi xảy ra, vui lòng thử lại', 'error');
    }
};

const placeholderAngles = ['Ảnh chính', 'Góc nghiêng', 'Đế giày', 'Góc sau', 'Chi tiết'];

const allImages = computed(() => {
    const images = [];
    const addedUrls = new Set();

    const addImg = (url, label) => {
        const resolved = getValidImgUrl(url, 800, 75);
        const thumb = getValidImgUrl(url, 160, 60);
        if (resolved && !addedUrls.has(resolved)) {
            addedUrls.add(resolved);
            images.push({
                duongDanAnh: resolved,
                thumbnailUrl: thumb || resolved,
                label: label || 'Hình ảnh'
            });
        }
    };

    if (selectedColor.value && product.value?.variants) {
        // Khi đã chọn màu sắc: CHỈ hiển thị hình ảnh thuộc biến thể / màu sắc đang chọn
        const colorVariants = product.value.variants.filter((v) => v.tenMauSac === selectedColor.value);

        // 1. Ưu tiên ảnh của biến thể đang chọn nếu có
        if (selectedVariant.value) {
            const v = selectedVariant.value;
            if (v.hinhAnh) addImg(v.hinhAnh, `Màu ${v.tenMauSac}`);
            if (v.images && v.images.length > 0) {
                v.images.forEach((img) => addImg(img.duongDanAnh || img.hinhAnh || img.url, `Màu ${v.tenMauSac}`));
            }
        }

        // 2. Thêm tất cả ảnh của màu sắc này
        colorVariants.forEach((v) => {
            if (v.hinhAnh) addImg(v.hinhAnh, `Màu ${v.tenMauSac}`);
            if (v.images && v.images.length > 0) {
                v.images.forEach((img) => addImg(img.duongDanAnh || img.hinhAnh || img.url, `Màu ${v.tenMauSac}`));
            }
        });

        // 3. Fallback ảnh sản phẩm chính nếu biến thể chưa có ảnh riêng
        if (images.length === 0 && product.value?.hinhAnh) {
            addImg(product.value.hinhAnh, 'Ảnh chính');
        }
    } else {
        // Khi chưa chọn màu sắc:
        // 1. Ảnh chính của sản phẩm
        if (product.value?.hinhAnh) {
            addImg(product.value.hinhAnh, 'Ảnh chính');
        }

        // 2. Mỗi màu sắc chỉ lấy 1 ảnh đại diện
        if (product.value?.variants) {
            const seenColors = new Set();
            product.value.variants.forEach((v) => {
                if (v.tenMauSac && !seenColors.has(v.tenMauSac)) {
                    seenColors.add(v.tenMauSac);
                    const raw = v.hinhAnh || (v.images && v.images.length > 0 ? v.images[0].duongDanAnh || v.images[0].hinhAnh : null);
                    if (raw) {
                        addImg(raw, `Màu ${v.tenMauSac}`);
                    }
                }
            });
        }
    }

    // Nếu sản phẩm hoàn toàn không có ảnh nào -> thêm 1 ảnh mặc định
    if (images.length === 0) {
        const baseFallback = DEFAULT_SHOE_IMAGE;
        addImg(baseFallback, 'Ảnh sản phẩm');
    }

    return images;
});

// Tự động preload các ảnh của sản phẩm để chuyển slide và hiển thị tức thì
watch(
    allImages,
    (imgs) => {
        if (imgs && imgs.length > 0) {
            imgs.forEach((img) => {
                if (img.duongDanAnh) {
                    const imgObj = new Image();
                    imgObj.src = img.duongDanAnh;
                }
                if (img.thumbnailUrl && img.thumbnailUrl !== img.duongDanAnh) {
                    const thumbObj = new Image();
                    thumbObj.src = img.thumbnailUrl;
                }
            });
        }
    },
    { immediate: true }
);

const colorVariantPreviews = computed(() => {
    if (!product.value?.variants) return [];
    const map = new Map();
    product.value.variants.forEach((v) => {
        if (v.tenMauSac && !map.has(v.tenMauSac)) {
            const rawImg = v.hinhAnh || (v.images && v.images.length > 0 ? v.images[0].duongDanAnh || v.images[0].hinhAnh : null);
            const img = getValidImgUrl(rawImg, 160, 60) || DEFAULT_SHOE_IMAGE;
            map.set(v.tenMauSac, { color: v.tenMauSac, img: img });
        }
    });
    return Array.from(map.values());
});

const onSelectColorPreview = (cv) => {
    selectedColor.value = cv.color;
    if (cv.img) {
        const idx = allImages.value.findIndex((img) => img.duongDanAnh === cv.img);
        if (idx !== -1) {
            activeSlide.value = idx;
        }
    }
};

watch(
    allImages,
    (newImages) => {
        if (newImages && newImages.length > 0) {
            activeSlide.value = 0;
        }
    },
    { immediate: true }
);

// Tìm variant phù hợp với color và size đã chọn
const selectedVariant = computed(() => {
    if (!product.value?.variants || !selectedColor.value || !selectedSize.value) return null;
    return product.value.variants.find((v) => v.tenMauSac === selectedColor.value && v.tenKichThuoc === selectedSize.value);
});

const displayPrice = computed(() => {
    if (selectedVariant.value && selectedVariant.value.giaBan) return selectedVariant.value.giaBan;
    return product.value?.minPrice || 0;
});

const formattedDisplayPrice = computed(() => {
    if (selectedVariant.value && selectedVariant.value.giaBan) {
        return formatPrice(selectedVariant.value.giaBan);
    }
    if (product.value?.minPrice && product.value?.maxPrice) {
        if (product.value.minPrice === product.value.maxPrice) {
            return formatPrice(product.value.minPrice);
        }
        return `${formatPrice(product.value.minPrice)} - ${formatPrice(product.value.maxPrice)}`;
    }
    return '0 ₫';
});

const stockAlertModal = ref({
    show: false,
    title: '',
    message: ''
});

const showStockAlert = (title, message) => {
    stockAlertModal.value = {
        show: true,
        title,
        message
    };
};

const maxQuantity = computed(() => {
    if (selectedVariant.value) return selectedVariant.value.soLuong || 0;
    if (selectedColor.value && product.value?.stockByColor) {
        return product.value.stockByColor[selectedColor.value] || 0;
    }
    return product.value?.totalStock || 0;
});

watch(maxQuantity, (newMax) => {
    if (selectedQuantity.value > newMax && newMax > 0) {
        selectedQuantity.value = newMax;
    }
});

const handleQuantityInput = (val) => {
    let num = Number.parseInt(val, 10);
    if (Number.isNaN(num) || num <= 0) {
        selectedQuantity.value = 1;
        return;
    }
    if (maxQuantity.value > 0 && num > maxQuantity.value) {
        showStockAlert(
            'Vượt quá số lượng có sẵn',
            `Sản phẩm này hiện chỉ còn tối đa ${maxQuantity.value} sản phẩm. Bạn không thể chọn số lượng lớn hơn.`
        );
        selectedQuantity.value = maxQuantity.value;
        return;
    }
    selectedQuantity.value = num;
};

const onlyNumbers = (e) => {
    if (!/[0-9]/.test(e.key)) {
        e.preventDefault();
    }
};

const onQuantityInput = (e) => {
    const val = e.target.value.replace(/\D/g, '');
    e.target.value = val;
    if (val !== '') {
        handleQuantityInput(val);
    }
};

const onQuantityBlur = (e) => {
    const val = e.target.value.replace(/\D/g, '');
    if (!val || Number.parseInt(val, 10) < 1) {
        selectedQuantity.value = 1;
        e.target.value = '1';
    } else {
        handleQuantityInput(val);
    }
};

const handleIncrement = () => {
    if (maxQuantity.value > 0 && selectedQuantity.value >= maxQuantity.value) {
        showStockAlert('Vượt quá số lượng có sẵn', `Sản phẩm này hiện chỉ còn tối đa ${maxQuantity.value} sản phẩm.`);
        return;
    }
    selectedQuantity.value++;
};

// Thêm vào giỏ hàng
const addToCart = async () => {
    if (!product.value) return;

    if (!selectedColor.value) {
        toastStore.showToast('Vui lòng chọn màu sắc', 'warning');
        return;
    }

    if (!selectedSize.value) {
        toastStore.showToast('Vui lòng chọn kích thước', 'warning');
        return;
    }

    const variant = selectedVariant.value;
    if (!variant || variant.soLuong <= 0) {
        showStockAlert('Sản phẩm đã hết hàng', 'Phiên bản màu sắc và kích thước này hiện đã hết hàng. Vui lòng chọn phiên bản khác.');
        return;
    }

    const inCart = cartStore.items.find((i) => i.idChiTietSanPham === variant.id)?.soLuong || 0;
    const availableStock = variant.soLuong || 0;

    if (inCart >= availableStock) {
        showStockAlert(
            'Không đủ số lượng trong kho',
            `Sản phẩm này hiện chỉ còn ${availableStock} sản phẩm trong kho và bạn đã thêm đủ ${inCart} sản phẩm vào giỏ hàng. Không thể thêm tiếp.`
        );
        toastStore.showToast(`Sản phẩm trong giỏ đã đạt tối đa số lượng trong kho (${availableStock})`, 'warning');
        return;
    }

    if (inCart + selectedQuantity.value > availableStock) {
        const maxCanAdd = availableStock - inCart;
        showStockAlert(
            'Không đủ số lượng trong kho',
            `Sản phẩm này hiện chỉ còn ${availableStock} sản phẩm trong kho. Bạn đã có ${inCart} sản phẩm trong giỏ hàng, chỉ có thể thêm tối đa ${maxCanAdd} sản phẩm nữa.`
        );
        toastStore.showToast(`Số lượng trong kho không đủ (đã có ${inCart} trong giỏ, còn lại ${maxCanAdd})`, 'warning');
        return;
    }

    if (selectedQuantity.value > availableStock) {
        showStockAlert('Vượt quá số lượng có sẵn', `Phiên bản này hiện chỉ còn tối đa ${availableStock} sản phẩm.`);
        selectedQuantity.value = availableStock;
        return;
    }

    addingToCart.value = true;
    try {
        const result = await cartStore.addToCart({
            idChiTietSanPham: variant.id,
            soLuong: selectedQuantity.value,
            // Truyền metadata để drawer hiển thị ngay (không cần chờ sync)
            tenSanPham: product.value?.ten || product.value?.tenSanPham || '',
            hinhAnh: variant.images?.[0]?.duongDanAnh || product.value?.hinhAnh || '',
            tenMauSac: variant.tenMauSac || selectedColor.value || '',
            giaBan: currentPrice.value || variant.giaBan || displayPrice.value || 0,
            giaGoc: oldPrice.value || null,
            phanTramGiam: discountPercent.value || null,
            tenDotGiamGia: activeDiscountName.value || null,
            soLuongTonKho: variant.soLuong || 0
        });
        if (result?.success) {
            toastStore.showToast('Đã thêm vào giỏ hàng', 'success');
            cartStore.openDrawer();
        } else {
            showStockAlert('Không thể thêm vào giỏ hàng', result?.message || 'Số lượng sản phẩm trong kho không đủ.');
            toastStore.showToast(result?.message || 'Không thể thêm vào giỏ hàng', 'warning');
        }
    } catch (e) {
        toastStore.showToast('Có lỗi xảy ra, vui lòng thử lại', 'error');
    } finally {
        addingToCart.value = false;
    }
};

const toggleFavorite = async () => {
    if (!authStore.isLoggedIn) {
        toastStore.showToast('Vui lòng đăng nhập để thêm vào yêu thích', 'warning');
        router.push(PATH.LOGIN);
        return;
    }
    const wasFavorite = checkIsFavorite(product.value.id);
    toggleFavUtil(product.value.id);
    isFavorite.value = !wasFavorite;
    if (isFavorite.value) {
        await dichVuYeuThich.them(product.value.id).catch(() => {});
        toastStore.showToast('Đã thêm vào danh sách yêu thích', 'success');
    } else {
        await dichVuYeuThich.xoa(product.value.id).catch(() => {});
        toastStore.showToast('Đã huỷ yêu thích', 'info');
    }
};
</script>

<template>
    <div class="product-detail-page sw-page bg-white min-vh-100">
        <MainHeader />

        <div class="sw-header-spacer"></div>
        <PromotionBar />

        <v-container class="mt-2 mt-md-6" v-if="product">
            <nav class="sw-breadcrumbs mb-5" aria-label="Breadcrumb">
                <router-link to="/">Trang chủ</router-link>
                <span class="sw-sep">/</span>
                <router-link to="/shoes">Sản phẩm</router-link>
                <span class="sw-sep">/</span>
                <span class="sw-current">{{ product.tenSanPham }}</span>
            </nav>
            <v-row>
                <!-- Left: Image Gallery -->
                <v-col cols="12" md="6" lg="6" class="image-gallery">
                    <div class="product-gallery-wrapper">
                        <!-- Main Image Box (Vuông & To) -->
                        <div
                            class="bg-grey-lighten-4 mb-4 position-relative overflow-hidden main-image-box-custom"
                            style="border: 1px solid var(--sw-border); border-radius: 2px"
                        >
                            <!-- Floating Zoom Button -->
                            <v-btn
                                icon
                                variant="flat"
                                color="white"
                                class="position-absolute zoom-floating-btn"
                                title="Phóng to xem chi tiết ảnh"
                                @click.stop="openImageLightbox(activeSlide)"
                            >
                                <v-icon color="#4a7c59" size="20">mdi-magnify-plus-outline</v-icon>
                                <v-tooltip activator="parent" location="bottom">Bấm để phóng to ảnh</v-tooltip>
                            </v-btn>

                            <!-- Floating Favorite Button -->
                            <v-btn
                                icon
                                variant="flat"
                                color="white"
                                class="position-absolute favorite-floating-btn"
                                @click="toggleFavorite"
                            >
                                <v-icon :color="isFavorite ? '#4a7c59' : 'grey-darken-1'" size="20">
                                    {{ isFavorite ? 'mdi-heart' : 'mdi-heart-outline' }}
                                </v-icon>
                            </v-btn>

                            <template v-if="allImages.length > 0">
                                <v-carousel v-model="activeSlide" cycle interval="4000" hide-delimiters show-arrows="hover" height="100%">
                                    <v-carousel-item
                                        v-for="(img, i) in allImages"
                                        :key="i"
                                        :src="img.duongDanAnh"
                                        cover
                                        class="cursor-pointer"
                                        @click="openImageLightbox(i)"
                                    >
                                        <template #placeholder>
                                            <div class="d-flex align-center justify-center fill-height bg-grey-lighten-4">
                                                <v-progress-circular indeterminate color="#4a7c59"></v-progress-circular>
                                            </div>
                                        </template>
                                    </v-carousel-item>
                                </v-carousel>
                            </template>

                            <template v-else>
                                <div class="d-flex flex-column align-center justify-center fill-height text-center pa-6">
                                    <div
                                        class="mb-3 pa-4"
                                        style="
                                            background: var(--sw-accent-soft);
                                            border: 1px solid var(--sw-accent-border);
                                            border-radius: 2px;
                                        "
                                    >
                                        <v-icon size="48" color="#4a7c59">mdi-shoe-sneaker</v-icon>
                                    </div>
                                    <h4 class="text-subtitle-1 font-weight-bold mb-1" style="color: var(--sw-title)">
                                        {{ product.tenSanPham }}
                                    </h4>
                                    <p class="text-caption text-grey">Chưa có hình ảnh trực quan</p>
                                </div>
                            </template>
                        </div>

                        <!-- Multi-Slot Thumbnail Strip (To lên ~20px) -->
                        <div class="thumbnail-strip-section mb-4">
                            <div class="d-flex align-center justify-space-between mb-3">
                                <span class="text-caption font-weight-bold" style="color: var(--sw-title)">
                                    <v-icon size="15" class="mr-1" color="#4a7c59">mdi-view-grid-outline</v-icon>
                                    Bộ sưu tập hình ảnh ({{ allImages.length }} hình ảnh)
                                </span>
                                <span class="text-caption font-weight-medium" style="color: var(--sw-muted)">
                                    <v-icon size="13" class="mr-0.5">mdi-cursor-default-click-outline</v-icon>
                                    Bấm vào ảnh để xem chi tiết
                                </span>
                            </div>

                            <div class="d-flex flex-wrap align-center ga-3 thumbnail-strip-container">
                                <template v-if="allImages.length > 0">
                                    <v-card
                                        v-for="(img, i) in allImages"
                                        :key="'img-' + i"
                                        class="thumbnail-card overflow-hidden position-relative"
                                        elevation="0"
                                        :class="{ 'thumbnail-active': activeSlide === i }"
                                        @click="activeSlide = i"
                                    >
                                        <v-img
                                            :src="img.thumbnailUrl || img.duongDanAnh"
                                            cover
                                            class="w-100 h-100"
                                            loading="eager"
                                            decoding="async"
                                        >
                                            <template #placeholder>
                                                <div class="d-flex align-center justify-center fill-height bg-grey-lighten-4">
                                                    <v-icon size="18" color="grey">mdi-image-outline</v-icon>
                                                </div>
                                            </template>
                                        </v-img>
                                        <v-tooltip activator="parent" location="top">Xem ảnh {{ i + 1 }}</v-tooltip>
                                    </v-card>
                                </template>

                                <template v-if="allImages.length < 4">
                                    <v-card
                                        v-for="(angleLabel, idx) in placeholderAngles.slice(allImages.length)"
                                        :key="'angle-' + idx"
                                        class="placeholder-card bg-grey-lighten-5 overflow-hidden d-flex flex-column align-center justify-center text-center pa-1"
                                        elevation="0"
                                        style="opacity: 0.85"
                                    >
                                        <v-icon color="#4a7c59" size="22" class="mb-1">mdi-camera-outline</v-icon>
                                        <span style="font-size: 0.7rem; color: #64748b; font-weight: 600; line-height: 1.1">{{
                                            angleLabel
                                        }}</span>
                                    </v-card>
                                </template>
                            </div>
                        </div>
                    </div>
                </v-col>

                <!-- Right: Product Info -->
                <v-col cols="12" md="6" lg="6">
                    <div class="sticky-info-panel px-md-6">
                        <!-- Brand tag above the title -->
                        <div class="product-brand-tag text-uppercase mb-2">
                            {{ product.tenThuongHieu || 'AEROSTRIDE' }}
                        </div>

                        <!-- Product Title -->
                        <h1 class="product-title-new mb-2">{{ product.tenSanPham }}</h1>

                        <!-- Ratings, Review & Sold Count -->
                        <div class="product-meta-row d-flex align-center gap-2 mb-6">
                            <template v-if="totalReviews > 0">
                                <div class="rating-stars-wrapper d-flex align-center">
                                    <v-icon v-for="star in 5" :key="star" size="14" color="amber" class="mr-0.5">
                                        {{ star <= Math.round(Number(averageRating)) ? 'mdi-star' : 'mdi-star-outline' }}
                                    </v-icon>
                                    <span class="rating-value-text ml-1">{{ averageRating }}</span>
                                </div>
                                <span class="meta-separator text-grey-lighten-1">|</span>
                                <span class="reviews-count-text">({{ totalReviews }} đánh giá)</span>
                            </template>
                            <template v-else>
                                <span class="no-reviews-text text-grey-darken-1 font-weight-medium">Chưa có đánh giá</span>
                            </template>
                            <span class="meta-separator text-grey-lighten-1">|</span>
                            <span class="sold-count-text">Đã bán {{ product.daBan || 0 }}</span>
                            <v-spacer></v-spacer>
                            <v-btn
                                variant="text"
                                size="small"
                                density="compact"
                                color="#3a3835"
                                class="text-none font-weight-bold px-2"
                                @click="handleCompareProduct"
                            >
                                <v-icon size="16" class="mr-1">mdi-scale-balance</v-icon>
                                So sánh
                            </v-btn>
                            <v-btn
                                variant="text"
                                size="small"
                                density="compact"
                                color="#4a7c59"
                                class="text-none font-weight-bold px-2"
                                @click="shareProductLink"
                            >
                                <v-icon size="16" class="mr-1">mdi-share-variant-outline</v-icon>
                                Chia sẻ
                            </v-btn>
                        </div>

                        <!-- Price Section -->
                        <div class="product-price-row d-flex align-center flex-wrap gap-4 mb-6">
                            <span class="current-price-label-new">{{ formattedCurrentPrice }}</span>
                            <span v-if="discountPercent > 0 && formattedOldPrice" class="old-price-label-new">
                                {{ formattedOldPrice }}
                            </span>
                            <span v-if="discountPercent > 0" class="discount-badge-new"> -{{ discountPercent }}% </span>
                            <v-chip
                                v-if="activeDiscountName"
                                color="error"
                                size="small"
                                variant="tonal"
                                prepend-icon="mdi-tag-outline"
                                class="font-weight-bold ml-2"
                            >
                                {{ activeDiscountName }}
                            </v-chip>
                        </div>

                        <!-- Color Selection -->
                        <div class="color-selection-section mb-6" v-if="colors.length > 0">
                            <div class="selection-label-row mb-3">
                                <span class="label-title">Màu sắc:</span>
                                <span class="label-selected-value font-weight-bold ml-1">
                                    {{ selectedColor || 'Chưa chọn' }}
                                </span>
                            </div>
                            <div class="d-flex flex-wrap ga-3">
                                <div
                                    v-for="color in colors"
                                    :key="color"
                                    class="color-dot-wrapper"
                                    :class="{ active: selectedColor === color }"
                                    @click="selectedColor = color"
                                >
                                    <div class="color-dot-inner" :style="{ backgroundColor: colorHexMap[color] || '#CCCCCC' }"></div>
                                </div>
                            </div>
                        </div>

                        <!-- Size Selection -->
                        <div class="size-selection-section mb-6">
                            <div class="d-flex justify-space-between align-center mb-3">
                                <div class="selection-label-row">
                                    <span class="label-title">Chọn kích cỡ</span>
                                    <span v-if="selectedSize" class="label-selected-value font-weight-bold ml-1">
                                        {{ selectedSize.replace('Size ', '') }}
                                    </span>
                                </div>
                                <button type="button" class="size-guide-link" @click="showSizeGuide = true">
                                    <v-icon size="15" class="mr-1">mdi-ruler</v-icon>
                                    Hướng dẫn chọn size
                                </button>
                            </div>

                            <div class="d-flex flex-wrap ga-2" v-if="sizes.length > 0">
                                <div
                                    v-for="size in sizes"
                                    :key="size"
                                    class="size-box-item"
                                    :class="{ active: selectedSize === size }"
                                    @click="selectedSize = size"
                                >
                                    {{ size.replace('Size ', '') }}
                                </div>
                            </div>
                            <p v-else class="text-caption text-grey-darken-1 bg-grey-lighten-4 pa-3 rounded-lg">
                                <v-icon size="16" class="mr-1">mdi-information-outline</v-icon>
                                Vui lòng chọn màu sắc để hiển thị các kích cỡ còn hàng.
                            </p>
                        </div>

                        <!-- Action Buttons and Quantity -->
                        <div class="actions-section-wrapper mb-6">
                            <!-- Quantity + Add to Cart Row -->
                            <div class="quantity-cart-row d-flex align-center gap-4 mb-4">
                                <!-- Modern Rounded Quantity Selector -->
                                <div class="quantity-selector-pill d-flex align-center">
                                    <button class="qty-btn" :disabled="selectedQuantity <= 1" @click="selectedQuantity--">
                                        <v-icon size="14">mdi-minus</v-icon>
                                    </button>
                                    <input
                                        type="text"
                                        inputmode="numeric"
                                        aria-label="Số lượng sản phẩm"
                                        class="qty-input"
                                        :value="selectedQuantity"
                                        maxlength="6"
                                        @keypress="onlyNumbers"
                                        @input="onQuantityInput"
                                        @blur="onQuantityBlur"
                                    />
                                    <button class="qty-btn" @click="handleIncrement">
                                        <v-icon size="14">mdi-plus</v-icon>
                                    </button>
                                </div>

                                <!-- Add to Cart Button -->
                                <v-btn
                                    flat
                                    rounded="0"
                                    color="#4a7c59"
                                    class="add-to-cart-btn-new flex-grow-1 text-white"
                                    :loading="addingToCart"
                                    @click="addToCart"
                                >
                                    THÊM VÀO GIỎ HÀNG
                                </v-btn>
                            </div>

                            <!-- Buy Now Button -->
                            <v-btn flat rounded="0" color="#3a3835" class="buy-now-btn-new block w-100 text-white" @click="buyNow">
                                MUA NGAY
                            </v-btn>

                            <!-- Back-in-Stock Notification Box when chosen variant is out of stock -->
                            <div
                                v-if="selectedVariant && (selectedVariant.soLuong || 0) <= 0"
                                class="mt-4 pa-4"
                                style="background: #f1ede5; border: 1px solid #d5cfc3; border-radius: 2px"
                            >
                                <div class="d-flex align-center ga-2 mb-2">
                                    <v-icon size="18" color="#4a7c59">mdi-bell-ring-outline</v-icon>
                                    <span class="text-body-2 font-weight-bold" style="color: #3a3835">
                                        Phiên bản {{ selectedColor }} / {{ selectedSize }} hiện tạm hết hàng
                                    </span>
                                </div>
                                <div v-if="notifySubscribed" class="text-caption font-weight-bold" style="color: #4a7c59">
                                    ✓ Đã lưu email {{ notifyEmail }}. Chúng tôi sẽ thông báo ngay khi hàng về!
                                </div>
                                <div v-else class="d-flex flex-wrap ga-2 mt-2">
                                    <v-text-field
                                        v-model="notifyEmail"
                                        placeholder="Nhập email để nhận tin khi có hàng..."
                                        type="email"
                                        density="compact"
                                        variant="outlined"
                                        bg-color="white"
                                        color="#4a7c59"
                                        hide-details
                                        class="flex-grow-1"
                                    />
                                    <v-btn
                                        color="#4a7c59"
                                        variant="flat"
                                        rounded="0"
                                        height="40"
                                        class="text-none font-weight-bold text-white px-4"
                                        :loading="notifyLoading"
                                        @click="submitBackInStock"
                                    >
                                        Báo tôi khi có hàng
                                    </v-btn>
                                </div>
                            </div>
                        </div>

                        <!-- Description Details Section -->
                        <div class="product-desc-section mt-8 pt-6 border-top">
                            <h3 class="desc-section-title mb-3">Mô tả sản phẩm</h3>
                            <p class="desc-text-new">{{ productDescription }}</p>
                            <div class="d-flex flex-wrap gap-3 mt-4">
                                <v-chip
                                    size="small"
                                    variant="flat"
                                    color="#F1F5F9"
                                    class="font-weight-medium text-grey-darken-3"
                                    v-if="product.tenXuatXu"
                                >
                                    <v-icon start size="14" color="grey-darken-2">mdi-earth</v-icon> Xuất xứ: {{ product.tenXuatXu }}
                                </v-chip>
                                <v-chip
                                    size="small"
                                    variant="flat"
                                    color="#F1F5F9"
                                    class="font-weight-medium text-grey-darken-3"
                                    v-if="product.maSanPham || product.id"
                                >
                                    <v-icon start size="14" color="grey-darken-2">mdi-barcode</v-icon> Mã:
                                    {{ product.maSanPham || product.id }}
                                </v-chip>
                                <v-chip
                                    size="small"
                                    variant="flat"
                                    color="#F1F5F9"
                                    class="font-weight-medium text-grey-darken-3"
                                    v-if="product.tenChatLieu"
                                >
                                    <v-icon start size="14" color="grey-darken-2">mdi-tshirt-crew-outline</v-icon> Chất liệu:
                                    {{ product.tenChatLieu }}
                                </v-chip>
                                <v-chip
                                    size="small"
                                    variant="flat"
                                    color="#F1F5F9"
                                    class="font-weight-medium text-grey-darken-3"
                                    v-if="product.tenDeGiay"
                                >
                                    <v-icon start size="14" color="grey-darken-2">mdi-shoe-print</v-icon> Đế giày: {{ product.tenDeGiay }}
                                </v-chip>
                                <v-chip
                                    size="small"
                                    variant="flat"
                                    color="#F1F5F9"
                                    class="font-weight-medium text-grey-darken-3"
                                    v-if="product.tenMucDichChay"
                                >
                                    <v-icon start size="14" color="grey-darken-2">mdi-run-fast</v-icon> Mục đích:
                                    {{ product.tenMucDichChay }}
                                </v-chip>
                            </div>
                        </div>
                    </div>
                </v-col>
            </v-row>

            <!-- Reviews Section -->
            <div class="reviews-section mt-16 pt-8 border-top">
                <div class="d-flex align-center justify-space-between flex-wrap ga-4 mb-8">
                    <div>
                        <h2 class="text-h4 font-weight-semibold text-primary mb-1">Đánh Giá Sản Phẩm</h2>
                        <p class="text-caption text-grey mb-0">Ý kiến từ khách hàng đã sử dụng sản phẩm</p>
                    </div>
                </div>

                <div v-if="reviewsLoading" class="text-center py-8">
                    <v-progress-circular indeterminate color="primary"></v-progress-circular>
                </div>
                <div v-else-if="reviews.length > 0">
                    <v-card variant="outlined" class="mb-10 rounded-xl border-grey-lighten-2">
                        <v-row class="ma-0">
                            <v-col cols="12" md="4" class="d-flex align-center justify-center bg-grey-lighten-4 pa-6">
                                <div class="text-center">
                                    <div class="text-h2 font-weight-semibold text-amber-darken-3">{{ averageRating }}</div>
                                    <v-rating
                                        :model-value="Number(averageRating) || 5"
                                        color="amber"
                                        active-color="amber"
                                        half-increments
                                        readonly
                                        size="large"
                                        class="mb-2"
                                    ></v-rating>
                                    <div class="text-body-1 text-grey-darken-1 font-weight-medium">{{ totalReviews }} đánh giá</div>
                                </div>
                            </v-col>

                            <!-- Rating Bars & Filters -->
                            <v-col cols="12" md="8" class="pa-6">
                                <div class="d-flex flex-wrap ga-2 mb-2">
                                    <v-chip
                                        :variant="selectedFilter === 'all' ? 'flat' : 'outlined'"
                                        :color="selectedFilter === 'all' ? 'black' : 'grey-darken-1'"
                                        @click="selectedFilter = 'all'"
                                        class="font-weight-bold px-4"
                                    >
                                        Tất cả ({{ totalReviews }})
                                    </v-chip>
                                    <v-chip
                                        v-for="star in [5, 4, 3, 2, 1]"
                                        :key="star"
                                        :variant="selectedFilter === star ? 'flat' : 'outlined'"
                                        :color="selectedFilter === star ? 'black' : 'grey-darken-1'"
                                        @click="selectedFilter = star"
                                        class="font-weight-bold px-4"
                                    >
                                        {{ star }} Sao ({{ ratingCounts[star] || 0 }})
                                    </v-chip>
                                </div>
                            </v-col>
                        </v-row>
                    </v-card>

                    <v-row>
                        <v-col v-for="review in filteredReviews" :key="review.id" cols="12" md="6">
                            <v-card variant="outlined" class="pa-4 rounded-xl border-grey-lighten-2 h-100 bg-white elevation-1">
                                <div class="d-flex align-center mb-3">
                                    <v-avatar color="grey-lighten-3" size="44" class="mr-3 border border-grey-lighten-2">
                                        <v-img
                                            :src="
                                                review.khachHang?.anhDaiDien ||
                                                review.avatarKhachHang ||
                                                'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?auto=format&fit=crop&w=120&q=80'
                                            "
                                            alt="avatar"
                                            cover
                                        ></v-img>
                                    </v-avatar>
                                    <div class="flex-grow-1">
                                        <div class="d-flex align-center justify-space-between mb-1">
                                            <div class="font-weight-bold text-slate-900">
                                                {{ review.khachHang?.ten || review.tenKhachHang || 'Khách hàng ẩn danh' }}
                                            </div>
                                            <span class="text-caption text-grey-darken-1 font-weight-medium">
                                                {{ review.ngayTao ? new Date(review.ngayTao).toLocaleDateString('vi-VN') : 'Gần đây' }}
                                            </span>
                                        </div>
                                        <v-rating
                                            :model-value="Number(review.diemDanhGia || review.rating || 5)"
                                            color="amber-darken-2"
                                            active-color="amber-darken-2"
                                            density="compact"
                                            size="small"
                                            readonly
                                        ></v-rating>
                                    </div>
                                </div>
                                <div class="text-body-2 text-grey-darken-3 mt-2 px-1 font-weight-medium" style="line-height: 1.6">
                                    {{ review.noiDung || review.comment || 'Khách hàng không để lại bình luận chi tiết.' }}
                                </div>
                                <div v-if="parseReviewImages(review.hinhAnh).length > 0" class="d-flex flex-wrap ga-2 mt-3 px-1">
                                    <div
                                        v-for="(rImg, rIdx) in parseReviewImages(review.hinhAnh)"
                                        :key="rIdx"
                                        class="cursor-pointer overflow-hidden"
                                        style="width: 68px; height: 68px; border: 1px solid var(--sw-border); border-radius: 2px"
                                        @click="reviewPreviewImage = rImg"
                                    >
                                        <v-img :src="rImg" width="68" height="68" cover></v-img>
                                    </div>
                                </div>
                                <div
                                    v-if="review.phanHoiShop"
                                    class="mt-3 pa-3"
                                    style="background: #eef5f0; border-left: 3px solid #4a7c59; border-radius: 2px"
                                >
                                    <div class="d-flex align-center ga-2 mb-1">
                                        <v-icon size="15" color="#4a7c59">mdi-store-check-outline</v-icon>
                                        <span class="text-caption font-weight-bold" style="color: #2f573b">Phản hồi từ AeroStride</span>
                                    </div>
                                    <div class="text-body-2" style="color: #3a3835; line-height: 1.55">{{ review.phanHoiShop }}</div>
                                </div>
                            </v-card>
                        </v-col>
                    </v-row>

                    <v-dialog
                        :model-value="!!reviewPreviewImage"
                        max-width="720"
                        @update:model-value="
                            (v) => {
                                if (!v) reviewPreviewImage = '';
                            }
                        "
                    >
                        <v-card class="bg-white overflow-hidden" style="border-radius: 2px">
                            <div
                                class="d-flex align-center justify-space-between px-4 py-3"
                                style="background: var(--sw-surface); border-bottom: 2px solid var(--sw-accent)"
                            >
                                <span class="text-subtitle-2 font-weight-bold" style="color: var(--sw-title)"
                                    >Ảnh đánh giá từ khách hàng</span
                                >
                                <v-btn
                                    icon="mdi-close"
                                    variant="text"
                                    size="small"
                                    color="#3a3835"
                                    @click="reviewPreviewImage = ''"
                                ></v-btn>
                            </div>
                            <div class="pa-4 d-flex justify-center" style="background: var(--sw-bg)">
                                <v-img :src="reviewPreviewImage" max-height="70vh" contain class="w-100"></v-img>
                            </div>
                        </v-card>
                    </v-dialog>
                </div>

                <div
                    v-else
                    class="text-center py-12 bg-grey-lighten-4 rounded-xl border-dashed border-grey-lighten-1"
                    style="border-width: 2px"
                >
                    <v-icon size="64" color="grey-lighten-1" class="mb-4">mdi-comment-text-outline</v-icon>
                    <h3 class="text-h5 font-weight-bold text-grey-darken-2 mb-2">Chưa có đánh giá nào</h3>
                    <p class="text-body-1 text-grey">Hãy là người đầu tiên trải nghiệm và đánh giá sản phẩm này.</p>
                    <v-btn
                        v-if="authStore.isLoggedIn"
                        color="black"
                        variant="outlined"
                        rounded="pill"
                        class="mt-4 font-weight-bold px-6"
                        @click="handleWriteReview"
                    >
                        Viết đánh giá ngay
                    </v-btn>
                </div>
            </div>

            <!-- Recommended Products Section -->
            <div class="recommended-section mt-10 pt-6 border-top" v-if="recommendedProducts.length > 0">
                <h2 class="text-h5 text-md-h4 font-weight-bold mb-6 text-center text-primary">Có Thể Bạn Cũng Thích</h2>
                <v-row class="products-grid-row">
                    <v-col v-for="p in recommendedProducts" :key="p.id" cols="6" sm="6" md="4" lg="3" class="pa-2 pa-sm-3">
                        <div class="product-card-placeholder" @click="$router.push(`/product/${p.id}`)">
                            <!-- Image Placeholder -->
                            <div class="image-box-placeholder mb-3">
                                <img
                                    :src="getValidImgUrl(p.hinhAnh) || DEFAULT_SHOE_IMAGE"
                                    :alt="p.tenSanPham"
                                    style="width: 100%; height: 100%; object-fit: cover"
                                    referrerpolicy="no-referrer"
                                    @error="(e) => (e.target.src = DEFAULT_SHOE_IMAGE)"
                                />
                            </div>

                            <!-- Content -->
                            <div class="product-info text-left">
                                <span class="promo-label">{{ p.tenThuongHieu || 'AEROSTRIDE' }}</span>
                                <h4 class="product-name text-truncate">{{ p.tenSanPham }}</h4>
                                <p class="product-price font-weight-bold">{{ formatPrice(p.giaBanThapNhat) }}</p>
                            </div>
                        </div>
                    </v-col>
                </v-row>
            </div>
            <!-- Recently Viewed Products Section -->
            <div class="recommended-section mt-10 pt-6 border-top" v-if="recentlyViewedProducts.length > 0">
                <h2 class="text-h5 text-md-h4 font-weight-bold mb-6 text-center text-primary">Sản Phẩm Bạn Vừa Xem</h2>
                <v-row class="products-grid-row">
                    <v-col v-for="p in recentlyViewedProducts" :key="p.id" cols="6" sm="6" md="4" lg="3" class="pa-2 pa-sm-3">
                        <div class="product-card-placeholder" @click="$router.push(`/product/${p.id}`)">
                            <div class="image-box-placeholder mb-3">
                                <img
                                    :src="getValidImgUrl(p.hinhAnh) || DEFAULT_SHOE_IMAGE"
                                    :alt="p.tenSanPham"
                                    style="width: 100%; height: 100%; object-fit: cover"
                                    referrerpolicy="no-referrer"
                                    @error="(e) => (e.target.src = DEFAULT_SHOE_IMAGE)"
                                />
                            </div>
                            <div class="product-info text-left">
                                <span class="promo-label">{{ p.tenThuongHieu || 'AEROSTRIDE' }}</span>
                                <h4 class="product-name text-truncate">{{ p.tenSanPham }}</h4>
                                <p class="product-price font-weight-bold">{{ formatPrice(p.giaBanThapNhat) }}</p>
                            </div>
                        </div>
                    </v-col>
                </v-row>
            </div>
        </v-container>
        <v-container v-else-if="loading" class="text-center py-16">
            <v-progress-circular indeterminate color="primary"></v-progress-circular>
        </v-container>

        <v-container v-else class="text-center py-16 my-12">
            <v-icon size="80" color="grey-lighten-1" class="mb-4">mdi-shoe-sneaker</v-icon>
            <h2 class="text-h5 font-weight-bold mb-2">Sản phẩm không tồn tại hoặc đã bị gỡ bỏ</h2>
            <p class="text-body-1 text-grey-darken-1 mb-6">Rất tiếc, mẫu giày bạn đang tìm kiếm không có sẵn trong hệ thống.</p>
            <v-btn
                color="#4a7c59"
                variant="flat"
                rounded="0"
                class="px-8 text-none font-weight-bold text-white"
                height="48"
                @click="router.push(PATH.SHOES)"
            >
                Khám phá danh sách giày
            </v-btn>
        </v-container>

        <!-- Interactive Shoe Size Guide Modal -->
        <SizeGuideModal v-model="showSizeGuide" :available-sizes="sizes" @select-size="handleSelectSizeFromGuide" />

        <!-- Global Chat System -->
        <CustomerChat />

        <!-- Stock Alert Modal -->
        <v-dialog v-model="stockAlertModal.show" max-width="450">
            <v-card class="rounded-xl pa-4 text-center">
                <div class="d-flex justify-center mt-2 mb-3">
                    <v-avatar color="amber-lighten-4" size="64">
                        <v-icon color="amber-darken-3" size="36">mdi-alert-circle-outline</v-icon>
                    </v-avatar>
                </div>
                <v-card-title class="text-h6 font-weight-semibold pt-0 pb-2">{{ stockAlertModal.title }}</v-card-title>
                <v-card-text class="text-body-2 text-grey-darken-2 px-4 pb-4">
                    {{ stockAlertModal.message }}
                </v-card-text>
                <v-card-actions class="justify-center pb-2">
                    <v-btn
                        color="primary"
                        variant="flat"
                        rounded="pill"
                        class="px-8 font-weight-medium text-none"
                        @click="stockAlertModal.show = false"
                    >
                        Đã hiểu
                    </v-btn>
                </v-card-actions>
            </v-card>
        </v-dialog>

        <!-- Image Detail / Lightbox Modal -->
        <v-dialog v-model="showImageLightbox" max-width="1000" class="image-lightbox-dialog">
            <v-card
                class="bg-white overflow-hidden elevation-24 position-relative"
                style="border-radius: 2px; border: 1px solid var(--sw-border)"
            >
                <!-- Header Toolbar -->
                <div
                    class="d-flex align-center justify-space-between px-4 py-3"
                    style="background: var(--sw-surface); border-bottom: 2px solid var(--sw-accent)"
                >
                    <div class="d-flex align-center ga-2">
                        <v-icon color="#4a7c59" size="22">mdi-image-search-outline</v-icon>
                        <span class="text-subtitle-2 font-weight-bold text-truncate" style="max-width: 500px; color: var(--sw-title)">
                            {{ product?.tenSanPham || 'Chi tiết hình ảnh' }}
                        </span>
                        <v-chip size="x-small" color="#4a7c59" variant="flat" rounded="0" class="font-weight-bold ml-2 text-white">
                            {{ lightboxIndex + 1 }} / {{ allImages.length }}
                        </v-chip>
                    </div>
                    <v-btn icon="mdi-close" variant="text" color="#3a3835" size="small" @click="showImageLightbox = false"></v-btn>
                </div>

                <!-- Main Preview Area -->
                <div
                    class="position-relative d-flex align-center justify-center pa-4"
                    style="min-height: 520px; max-height: 72vh; background: var(--sw-surface)"
                >
                    <v-img
                        v-if="allImages[lightboxIndex]"
                        :src="allImages[lightboxIndex].duongDanAnh"
                        contain
                        max-height="68vh"
                        class="w-100"
                    >
                        <template #placeholder>
                            <div class="d-flex align-center justify-center fill-height">
                                <v-progress-circular indeterminate color="#4a7c59"></v-progress-circular>
                            </div>
                        </template>
                    </v-img>

                    <!-- Prev/Next Controls -->
                    <template v-if="allImages.length > 1">
                        <v-btn
                            icon="mdi-chevron-left"
                            variant="flat"
                            color="white"
                            class="position-absolute"
                            style="
                                left: 16px;
                                top: 50%;
                                transform: translateY(-50%);
                                border: 1px solid var(--sw-border);
                                color: var(--sw-title);
                            "
                            size="large"
                            @click="prevLightboxImage"
                        ></v-btn>
                        <v-btn
                            icon="mdi-chevron-right"
                            variant="flat"
                            color="white"
                            class="position-absolute"
                            style="
                                right: 16px;
                                top: 50%;
                                transform: translateY(-50%);
                                border: 1px solid var(--sw-border);
                                color: var(--sw-title);
                            "
                            size="large"
                            @click="nextLightboxImage"
                        ></v-btn>
                    </template>
                </div>

                <!-- Footer Strip of Thumbnails -->
                <div
                    v-if="allImages.length > 1"
                    class="px-4 py-3 d-flex justify-center ga-3 overflow-x-auto"
                    style="background: #ffffff; border-top: 1px solid var(--sw-border)"
                >
                    <div
                        v-for="(img, idx) in allImages"
                        :key="'lb-thumb-' + idx"
                        class="lightbox-thumb-item overflow-hidden cursor-pointer"
                        :class="{ 'lightbox-thumb-active': lightboxIndex === idx }"
                        @click="lightboxIndex = idx"
                    >
                        <v-img :src="img.thumbnailUrl || img.duongDanAnh" cover width="64" height="64"></v-img>
                    </div>
                </div>
            </v-card>
        </v-dialog>

        <!-- Main Footer -->
        <MainFooter />
    </div>
</template>

<style scoped lang="scss">
.product-detail-page {
    padding-top: 0;
}

.image-placeholder-large {
    width: 100%;
    aspect-ratio: 1;
    background: var(--sw-surface);
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    border-radius: 2px;

    .index-label {
        position: absolute;
        bottom: 20px;
        left: 20px;
        font-size: 0.65rem;
        font-weight: 900;
        color: #ccc;
        letter-spacing: 2px;
    }
}

.sticky-info-panel {
    position: sticky;
    top: 140px;
}

.product-title {
    font-family: 'Plus Jakarta Sans', sans-serif !important;
    font-size: clamp(1.75rem, 2.8vw, 2.35rem) !important;
    font-weight: 800 !important;
    letter-spacing: -0.03em;
    color: var(--sw-title);
}

.product-cat {
    font-family: 'JetBrains Mono', monospace;
    font-size: 11.5px;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--sw-muted);
}

.product-price {
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    color: var(--sw-title);
}

.size-guide {
    font-family: 'JetBrains Mono', monospace;
    font-size: 0.8rem;
    color: var(--sw-ink-2);
    text-decoration: none;
    font-weight: 600;
    border-bottom: 1px solid var(--sw-border-strong);

    &:hover {
        border-bottom-color: var(--sw-accent);
        color: var(--sw-accent);
    }
}

.size-box {
    border: 1px solid var(--sw-border-strong);
    border-radius: 2px;
    padding: 11px;
    text-align: center;
    font-family: 'JetBrains Mono', monospace;
    font-variant-numeric: tabular-nums;
    font-size: 0.9rem;
    font-weight: 600;
    color: var(--sw-title);
    background: #ffffff;
    cursor: pointer;
    transition: all 0.16s ease;

    &:hover {
        border-color: var(--sw-accent);
        background: var(--sw-accent-soft);
    }

    &.active {
        border-color: var(--sw-accent);
        background: var(--sw-accent);
        color: #ffffff;
    }
}

.desc-text {
    font-size: 1.05rem;
    line-height: 1.8;
    color: var(--sw-ink-2);
}

.spec-list {
    list-style: disc;

    li {
        font-size: 0.9rem;
        margin-bottom: 8px;
        color: var(--sw-ink-2);
        font-weight: 500;
    }
}

:deep(.v-expansion-panel-title) {
    font-weight: 600;
    font-size: 1.1rem;
    padding: 24px 0;
    color: var(--sw-title);
}

:deep(.v-expansion-panel-text__wrapper) {
    padding: 0 0 24px 0;
}

.gap-4 {
    gap: 16px;
}

.aspect-square {
    aspect-ratio: 1;
}

.main-image-box-custom {
    aspect-ratio: 1 / 1 !important;
    width: 100%;
    min-height: 400px;
    max-height: 580px;
    border: 1px solid #e2e8f0;
    margin: 0 auto;
    cursor: pointer;
    background: #f8fafc;
}

@media (max-width: 960px) {
    .main-image-box-custom {
        min-height: 340px !important;
        max-height: 480px !important;
        aspect-ratio: 1 / 1 !important;
    }
    .sticky-info-panel {
        position: relative;
        top: 0;
        padding: 0;
        margin-top: 24px !important;
    }
}

@media (max-width: 600px) {
    .main-image-box-custom {
        min-height: 280px !important;
        max-height: 360px !important;
        aspect-ratio: 1 / 1 !important;
    }
}

.zoom-floating-btn {
    top: 16px;
    right: 68px;
    z-index: 10;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1) !important;
    border-radius: 50% !important;
    width: 44px !important;
    height: 44px !important;
    transition: all 0.2s ease;

    &:hover {
        transform: scale(1.08);
        box-shadow: 0 6px 16px rgba(30, 37, 124, 0.2) !important;
    }
}

.thumbnail-card {
    width: 84px;
    height: 84px;
    aspect-ratio: 1;
    border: 2px solid var(--sw-border);
    border-radius: 2px;
    cursor: pointer;
    transition: all 0.2s ease;
    flex-shrink: 0;
    background: #ffffff;

    &:hover {
        border-color: var(--sw-accent);
        transform: translateY(-2px);
    }

    &.thumbnail-active {
        border-color: var(--sw-accent) !important;
        box-shadow: 0 4px 12px rgba(74, 124, 89, 0.2) !important;
    }
}

.placeholder-card {
    width: 84px;
    height: 84px;
    aspect-ratio: 1;
    border: 1px dashed var(--sw-border-strong);
    border-radius: 2px;
    flex-shrink: 0;
}

.lightbox-thumb-item {
    border: 2px solid var(--sw-border);
    border-radius: 2px;
    opacity: 0.7;
    transition: all 0.2s ease;

    &:hover {
        opacity: 1;
    }

    &.lightbox-thumb-active {
        border-color: var(--sw-accent) !important;
        opacity: 1 !important;
        transform: scale(1.04);
    }
}

.quantity-input {
    width: 60px;
    border: none;
    outline: none;
    background: transparent;
    appearance: textfield;
    -moz-appearance: textfield;
}

.quantity-input::-webkit-outer-spin-button,
.quantity-input::-webkit-inner-spin-button {
    -webkit-appearance: none;
    margin: 0;
}

.product-badge-chip {
    border: 1px solid rgba(30, 37, 124, 0.25) !important;
}

.shipping-returns-alert {
    background-color: #fffbeb !important;
    /* Pastel yellow background (amber-50) */
    border-color: #f59e0b !important;
    /* Warm yellow/amber border (amber-500) */
    color: #78350f !important;
    /* Elegant deep warm amber-brown text (amber-900) */

    :deep(.v-alert__prepend .v-icon) {
        color: #f59e0b !important;
    }

    .title-text {
        color: #78350f !important;
        font-weight: 600 !important;
    }

    .desc-text {
        color: #92400e !important;
        /* Slightly lighter body text (amber-800) */
        opacity: 0.95;
    }
}

.product-card-placeholder {
    cursor: pointer;
    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
    border-radius: 16px;
    padding: 8px;
    background: #ffffff;
    border: 1px solid #e2e8f0;

    &:hover {
        background: var(--sw-surface);
        transform: translateY(-4px);

        .product-name {
            color: var(--sw-accent);
        }
    }
}

.image-box-placeholder {
    width: 100%;
    height: 180px;
    background: var(--sw-surface);
    border-radius: 2px;
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    overflow: hidden;

    @media (max-width: 600px) {
        height: 125px !important;
    }
}

.product-info {
    padding: 6px 2px 0;

    .promo-label {
        color: var(--sw-accent);
        font-size: 0.75rem;
        font-weight: 800;
        display: block;
        margin-bottom: 2px;
        text-transform: uppercase;
        letter-spacing: 0.5px;
    }

    .product-name {
        font-size: 0.925rem;
        font-weight: 700;
        color: var(--sw-title);
        margin-bottom: 4px;
        transition: color 0.3s ease;

        @media (max-width: 600px) {
            font-size: 0.8rem;
        }
    }

    .product-price {
        font-size: 0.95rem;
        font-weight: 800;
        color: var(--sw-accent);

        @media (max-width: 600px) {
            font-size: 0.85rem;
        }
    }
}

/* Modern Product Detail Design Overrides */
.product-brand-tag {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 13px;
    font-weight: 700;
    color: var(--sw-accent);
    letter-spacing: 1.5px;
    text-transform: uppercase;
}

.product-title-new {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: clamp(1.35rem, 3vw, 2rem);
    font-weight: 800;
    line-height: 1.25;
    color: var(--sw-title);
}

.product-meta-row {
    font-size: 13px;
    color: var(--sw-muted);
    font-weight: 500;

    .rating-value-text {
        font-weight: 700;
        color: var(--sw-title);
    }

    .reviews-count-text,
    .sold-count-text {
        color: #64748b;
    }

    .meta-separator {
        margin: 0 4px;
    }
}

.product-price-row {
    display: flex;
    align-items: center;
    gap: 12px;

    .current-price-label-new {
        font-size: clamp(1.4rem, 3vw, 1.875rem);
        font-weight: 800;
        color: #e53935;
        font-family: 'Plus Jakarta Sans', sans-serif;
    }

    .old-price-label-new {
        font-size: 18px;
        font-weight: 500;
        color: #94a3b8;
        text-decoration: line-through;
    }

    .discount-badge-new {
        background-color: #fee2e2;
        color: #ef4444;
        font-size: 13px;
        font-weight: 700;
        padding: 4px 8px;
        border-radius: 6px;
    }
}

.selection-label-row {
    font-size: 14px;
    color: var(--sw-title);

    .label-title {
        font-weight: 600;
    }

    .label-selected-value {
        color: var(--sw-muted);
        font-weight: 500;
    }
}

/* Color Dot Selectors */
.color-dot-wrapper {
    width: 44px;
    height: 44px;
    border-radius: 50%;
    border: 2px solid transparent;
    padding: 2px;
    cursor: pointer;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);

    .color-dot-inner {
        width: 100%;
        height: 100%;
        border-radius: 50%;
        border: 1px solid rgba(0, 0, 0, 0.08);
        transition: transform 0.2s;
    }

    &:hover {
        transform: scale(1.05);
        .color-dot-inner {
            transform: scale(0.95);
        }
    }

    &.active {
        border-color: var(--sw-accent);
        box-shadow: 0 4px 12px rgba(74, 124, 89, 0.24);
    }
}

/* Size Box Selectors */
.size-guide-link {
    font-size: 13px;
    color: var(--sw-accent);
    font-weight: 600;
    text-decoration: none;
    transition: opacity 0.2s;

    &:hover {
        opacity: 0.8;
        text-decoration: underline;
    }
}

.size-box-item {
    min-width: 48px;
    height: 48px;
    padding: 0 12px;
    border-radius: 2px;
    background-color: var(--sw-surface);
    border: 1px solid var(--sw-border);
    color: var(--sw-title);
    font-size: 14px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);

    &:hover {
        border-color: var(--sw-accent);
        color: var(--sw-accent);
        background-color: var(--sw-accent-soft);
    }

    &.active {
        background-color: var(--sw-accent) !important;
        border-color: var(--sw-accent) !important;
        color: #ffffff !important;
    }
}

/* Availability Status */
.availability-status-row {
    font-size: 14px;
    font-weight: 600;
    color: #10b981;
}

/* Action Section */
.quantity-cart-row {
    display: flex;
    align-items: center;
    width: 100%;
}

.quantity-selector-pill {
    height: 48px;
    background-color: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
    padding: 0 8px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    width: 130px;

    .qty-btn {
        width: 32px;
        height: 32px;
        border-radius: 8px;
        border: none;
        background: transparent;
        color: var(--sw-title);
        display: flex;
        align-items: center;
        justify-content: center;
        cursor: pointer;
        transition: background-color 0.2s;

        &:hover:not(:disabled) {
            background-color: var(--sw-surface-2);
        }

        &:disabled {
            opacity: 0.35;
            cursor: not-allowed;
        }
    }

    .qty-number,
    .qty-input {
        font-size: 16px;
        font-weight: 700;
        color: var(--sw-title);
        width: 48px;
        text-align: center;
        border: none;
        outline: none;
        background: transparent;
        appearance: textfield;
        -moz-appearance: textfield;
    }

    .qty-input::-webkit-outer-spin-button,
    .qty-input::-webkit-inner-spin-button {
        -webkit-appearance: none;
        margin: 0;
    }
}

.add-to-cart-btn-new {
    height: 48px !important;
    border-radius: 2px !important;
    font-size: 14px !important;
    font-weight: 700 !important;
    letter-spacing: 0.5px !important;
    color: #ffffff !important;
    transition: transform 0.2s !important;

    &:hover {
        transform: translateY(-2px);
    }
}

.buy-now-btn-new {
    height: 48px !important;
    border-radius: 2px !important;
    font-size: 14px !important;
    font-weight: 700 !important;
    letter-spacing: 0.5px !important;
    color: #ffffff !important;
    transition: transform 0.2s !important;

    &:hover {
        transform: translateY(-2px);
    }
}

.favorite-floating-btn {
    top: 16px;
    right: 16px;
    z-index: 10;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1) !important;
    border-radius: 2px !important;
    width: 44px !important;
    height: 44px !important;

    &:hover {
        transform: scale(1.05);
    }
}

.desc-section-title {
    font-size: 16px;
    font-weight: 700;
    color: var(--sw-title);
}

.desc-text-new {
    font-size: 14px;
    line-height: 1.7;
    color: #475569;
    white-space: pre-line;
    word-break: break-word;
}
</style>
