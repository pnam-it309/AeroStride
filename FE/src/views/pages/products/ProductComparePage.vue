<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import MainHeader from '@/components/shared/MainHeader.vue';
import StorePageHeader from '@/components/shared/StorePageHeader.vue';
import MainFooter from '@/components/shared/MainFooter.vue';
import CustomerChat from '@/components/shared/CustomerChat.vue';
import { dichVuSanPhamPublic } from '@/services/public/dichVuSanPhamPublic';
import { useProductCompare } from '@/composables/useProductCompare';
import { useToastStore } from '@/stores/toastStore';
import { getDisplayImageUrl } from '@/utils/imageDisplay';
import defaultShoeImg from '@/assets/images/products/s4.jpg';

const router = useRouter();
const toastStore = useToastStore();
const { compareIds, addCompare, removeCompare, clearCompare } = useProductCompare();

const loading = ref(false);
const catalog = ref([]);
const selectedToAdd = ref(null);
const comparedProducts = ref([]);

const formatPrice = (val) => {
    if (!val && val !== 0) return 'Liên hệ';
    return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val);
};

const loadCatalog = async () => {
    try {
        const res = await dichVuSanPhamPublic.layDanhSach({ page: 0, size: 50 });
        const content = res?.data?.content || res?.content || res?.data || [];
        catalog.value = Array.isArray(content) ? content : [];
    } catch {
        catalog.value = [];
    }
};

const loadComparedDetails = async () => {
    loading.value = true;
    try {
        const results = [];
        for (const id of compareIds.value) {
            try {
                const res = await dichVuSanPhamPublic.layChiTiet(id);
                const data = res?.data || res;
                if (data?.id) results.push(data);
            } catch {
                // Skip deleted products
            }
        }
        comparedProducts.value = results;
    } finally {
        loading.value = false;
    }
};

const handleAddProduct = async () => {
    if (!selectedToAdd.value) return;
    const res = addCompare(selectedToAdd.value);
    if (res.added) {
        selectedToAdd.value = null;
        await loadComparedDetails();
    } else if (res.reason === 'full') {
        toastStore.warning('Chỉ có thể so sánh tối đa 3 đôi giày cùng lúc.');
    } else if (res.reason === 'exists') {
        toastStore.info('Sản phẩm này đã có trong bảng so sánh.');
    }
};

const handleRemove = (id) => {
    removeCompare(id);
    comparedProducts.value = comparedProducts.value.filter((p) => String(p.id) !== String(id));
};

const getMinPrice = (p) => {
    if (p.giaBanThapNhat) return p.giaBanThapNhat;
    const variants = p.variants || p.chiTietSanPhams || [];
    const prices = variants.map((v) => v.giaBan).filter((x) => x > 0);
    return prices.length ? Math.min(...prices) : 0;
};

const specRows = [
    { label: 'Thương hiệu', getter: (p) => p.tenThuongHieu || p.thuongHieu?.ten || 'AeroStride' },
    { label: 'Giá bán từ', getter: (p) => formatPrice(getMinPrice(p)), highlight: true },
    { label: 'Trọng lượng', getter: (p) => (p.trongLuong ? `${p.trongLuong} g` : 'Đang cập nhật') },
    { label: 'Đế giày', getter: (p) => p.tenDeGiay || p.deGiay?.ten || 'Đế cao su đàn hồi' },
    { label: 'Chất liệu', getter: (p) => p.tenChatLieu || p.chatLieu?.ten || 'Vải Mesh thoáng khí' },
    { label: 'Cổ giày', getter: (p) => p.tenCoGiay || p.coGiay?.ten || 'Cổ thấp linh hoạt' },
    { label: 'Mục đích chạy', getter: (p) => p.tenMucDichChay || p.mucDichChay?.ten || 'Đa năng / Tập luyện' },
    { label: 'Xuất xứ', getter: (p) => p.tenXuatXu || p.xuatXu?.ten || 'Chính hãng' }
];

onMounted(async () => {
    await Promise.all([loadCatalog(), loadComparedDetails()]);
});
</script>

<template>
    <div class="compare-page sw-page min-h-screen" style="background: #f7f5f0">
        <MainHeader />
        <div class="sw-header-spacer"></div>

        <StorePageHeader
            kicker="SO SÁNH SẢN PHẨM"
            title="So sánh 2–3 đôi giày song song"
            subtitle="Đối chiếu nhanh trọng lượng, đế giày, chất liệu, mục đích chạy và giá bán để chọn đôi giày phù hợp nhất."
            :breadcrumbs="[{ label: 'So sánh giày' }]"
        />

        <v-container class="py-8" style="max-width: 1200px">
            <!-- Selector Bar -->
            <v-card class="pa-5 mb-6" elevation="0" style="background: #ffffff; border: 1px solid #e2ddd3; border-radius: 2px">
                <div class="d-flex flex-wrap align-center ga-3">
                    <v-autocomplete
                        v-model="selectedToAdd"
                        :items="catalog"
                        item-title="tenSanPham"
                        item-value="id"
                        label="Chọn thêm giày vào bảng so sánh (tối đa 3 đôi)"
                        variant="outlined"
                        density="comfortable"
                        color="#4a7c59"
                        hide-details
                        class="flex-grow-1"
                        style="min-width: 280px"
                    />
                    <v-btn
                        color="#4a7c59"
                        variant="flat"
                        rounded="0"
                        height="48"
                        class="text-none font-weight-bold text-white px-6"
                        :disabled="!selectedToAdd || compareIds.length >= 3"
                        @click="handleAddProduct"
                    >
                        <v-icon start>mdi-plus</v-icon>
                        Thêm so sánh
                    </v-btn>
                    <v-btn
                        v-if="comparedProducts.length > 0"
                        variant="outlined"
                        color="#3a3835"
                        rounded="0"
                        height="48"
                        class="text-none"
                        @click="
                            clearCompare();
                            comparedProducts = [];
                        "
                    >
                        Xóa tất cả
                    </v-btn>
                </div>
            </v-card>

            <div v-if="loading" class="text-center py-12">
                <v-progress-circular indeterminate color="#4a7c59" />
            </div>

            <v-card
                v-else-if="comparedProducts.length === 0"
                class="pa-12 text-center"
                elevation="0"
                style="background: #ffffff; border: 1px solid #e2ddd3; border-radius: 2px"
            >
                <v-icon size="56" color="#94a3b8" class="mb-3">mdi-scale-balance</v-icon>
                <h3 class="text-h6 font-weight-bold mb-2" style="color: #3a3835">Chưa có đôi giày nào để so sánh</h3>
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Hãy chọn 2–3 mẫu giày từ ô tìm kiếm phía trên hoặc bấm nút "So sánh" trên trang chi tiết sản phẩm.
                </p>
            </v-card>

            <v-card v-else elevation="0" style="background: #ffffff; border: 1px solid #e2ddd3; border-radius: 2px; overflow-x: auto">
                <v-table>
                    <thead>
                        <tr>
                            <th scope="col" style="width: 180px; background: #f1ede5; color: #3a3835; font-weight: 700">Thông số</th>
                            <th
                                v-for="p in comparedProducts"
                                :key="p.id"
                                scope="col"
                                class="pa-4 text-center"
                                style="min-width: 240px; vertical-align: top"
                            >
                                <div class="d-flex justify-end mb-2">
                                    <v-btn icon="mdi-close" size="x-small" variant="text" @click="handleRemove(p.id)" />
                                </div>
                                <img
                                    :src="getDisplayImageUrl(p.hinhAnh) || defaultShoeImg"
                                    :alt="p.tenSanPham"
                                    style="width: 150px; height: 120px; object-fit: cover; border: 1px solid #e2ddd3"
                                    class="mb-3"
                                />
                                <div class="font-weight-bold text-body-1 mb-2" style="color: #3a3835">{{ p.tenSanPham }}</div>
                                <v-btn
                                    size="small"
                                    color="#4a7c59"
                                    variant="flat"
                                    rounded="0"
                                    class="text-none text-white font-weight-bold"
                                    @click="router.push(`/product/${p.id}`)"
                                >
                                    Xem chi tiết
                                </v-btn>
                            </th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-for="row in specRows" :key="row.label">
                            <td class="font-weight-bold" style="background: #faf8f4; color: #3a3835">{{ row.label }}</td>
                            <td
                                v-for="p in comparedProducts"
                                :key="p.id"
                                class="text-center"
                                :style="row.highlight ? 'color: #4a7c59; font-weight: 800; font-size: 16px' : 'color: #3a3835'"
                            >
                                {{ row.getter(p) }}
                            </td>
                        </tr>
                    </tbody>
                </v-table>
            </v-card>
        </v-container>

        <MainFooter />
        <CustomerChat />
    </div>
</template>
