<script setup>
import { ref, watch, computed } from 'vue';
import { useToastStore } from '@/stores/toastStore';
import { useAuthStore } from '@/stores/authStore';
import { dichVuFile } from '@/services/core/dichVuFile';
import api from '@/services/apiService';

const props = defineProps({
    show: { type: Boolean, default: false },
    order: { type: Object, default: () => null }
});

const emit = defineEmits(['update:show', 'review-success']);
const notification = useToastStore();
const authStore = useAuthStore();

const showModal = computed({
    get: () => props.show,
    set: (val) => emit('update:show', val)
});

const MAX_REVIEW_IMAGES = 3;
const MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024;

const selectedItem = ref(null);
const rating = ref(5);
const comment = ref('');
const reviewImages = ref([]);
const isUploadingImage = ref(false);
const reviewImageInput = ref(null);
const isSubmitting = ref(false);

watch(
    () => props.show,
    (newVal) => {
        if (newVal) {
            rating.value = 5;
            comment.value = '';
            reviewImages.value = [];
            selectedItem.value = props.order?.items?.[0] || null;
        }
    }
);

const triggerImagePicker = () => {
    if (reviewImages.value.length >= MAX_REVIEW_IMAGES || isUploadingImage.value) return;
    reviewImageInput.value?.click();
};

const handleReviewImageUpload = async (event) => {
    const files = Array.from(event.target?.files || []);
    if (!files.length) return;

    const remainingSlots = MAX_REVIEW_IMAGES - reviewImages.value.length;
    const filesToProcess = files.slice(0, remainingSlots);
    if (files.length > remainingSlots) {
        notification.showWarning(`Tối đa ${MAX_REVIEW_IMAGES} ảnh cho mỗi đánh giá.`);
    }

    isUploadingImage.value = true;
    try {
        for (const file of filesToProcess) {
            if (!file.type.startsWith('image/')) {
                notification.showError(`"${file.name}" không phải là tệp hình ảnh hợp lệ.`);
                continue;
            }
            if (file.size > MAX_IMAGE_SIZE_BYTES) {
                notification.showError(`"${file.name}" vượt quá dung lượng tối đa 5MB.`);
                continue;
            }
            const compressed = await dichVuFile.nenAnh(file, 900, 900, 0.72);
            const dataUrl = await dichVuFile.fileToDataUrl(compressed);
            reviewImages.value.push(dataUrl);
        }
    } catch (error) {
        console.error('Lỗi tải ảnh đánh giá:', error);
        notification.showError('Không thể xử lý ảnh. Vui lòng thử ảnh khác.');
    } finally {
        isUploadingImage.value = false;
        if (event.target) event.target.value = '';
    }
};

const removeReviewImage = (idx) => {
    reviewImages.value.splice(idx, 1);
};

const submitReview = async () => {
    if (!selectedItem.value) {
        notification.showError('Vui lòng chọn sản phẩm để đánh giá');
        return;
    }
    const trimmedComment = comment.value.trim();
    if (!trimmedComment) {
        notification.showError('Vui lòng nhập nội dung đánh giá');
        return;
    }
    if (trimmedComment.length < 5) {
        notification.showError('Nội dung đánh giá phải từ 5 đến 1000 ký tự');
        return;
    }

    isSubmitting.value = true;
    try {
        const item = selectedItem.value || {};
        const payload = {
            idHoaDon: props.order?.id || null,
            idSanPham: item.idSanPham || item.sanPhamId || item.idChiTietSanPham || item.chiTietSanPhamId || item.id || null,
            idKhachHang: authStore.user?.id || props.order?.idKhachHang || props.order?.khachHang?.id || null,
            diemDanhGia: rating.value,
            noiDung: trimmedComment,
            hinhAnh: reviewImages.value.length > 0 ? JSON.stringify(reviewImages.value) : null
        };

        const response = await api.post('/customer/review/submit', payload);
        if (response.data?.success || response.status === 200) {
            const serverMsg = response.data?.message || 'Cảm ơn bạn đã đánh giá sản phẩm!';
            notification.showSuccess(serverMsg);
            emit('review-success');
            showModal.value = false;
        } else {
            notification.showError(response.data?.message || 'Có lỗi xảy ra');
        }
    } catch (error) {
        console.error('Lỗi khi gửi đánh giá:', error);
        notification.showError(error.response?.data?.message || 'Có lỗi xảy ra khi gửi đánh giá');
    } finally {
        isSubmitting.value = false;
    }
};
</script>

<template>
    <v-dialog v-model="showModal" max-width="600" persistent>
        <v-card class="overflow-hidden" style="border-radius: 2px !important; border: 1px solid #e6e1d8">
            <v-card-title
                class="d-flex align-center py-3 px-5"
                style="background: #f1ede5; color: #3a3835; border-bottom: 2px solid #4a7c59"
            >
                <v-icon icon="mdi-star-circle-outline" color="#4a7c59" class="mr-2"></v-icon>
                <span class="font-weight-bold">Đánh giá sản phẩm</span>
                <v-spacer></v-spacer>
                <v-btn
                    icon="mdi-close"
                    variant="text"
                    color="#3a3835"
                    @click="showModal = false"
                    density="compact"
                    :disabled="isSubmitting"
                ></v-btn>
            </v-card-title>

            <v-card-text class="pa-4">
                <div v-if="order" class="mb-4">
                    <p class="text-subtitle-2 mb-2">Chọn sản phẩm cần đánh giá:</p>
                    <v-item-group v-model="selectedItem" mandatory>
                        <v-row dense>
                            <v-col cols="12" v-for="item in order.items" :key="item.idChiTietSanPham">
                                <v-item v-slot="{ isSelected, toggle }" :value="item">
                                    <v-card
                                        :color="isSelected ? '#edf5f0' : ''"
                                        :style="isSelected ? 'border: 1px solid #4a7c59;' : 'border: 1px solid #e6e1d8;'"
                                        class="d-flex align-center pa-2 cursor-pointer"
                                        flat
                                        @click="toggle"
                                    >
                                        <v-img
                                            :src="item.hinhAnh"
                                            width="48"
                                            height="48"
                                            cover
                                            class="mr-3"
                                            style="flex: none; border-radius: 2px"
                                        ></v-img>
                                        <div class="flex-grow-1">
                                            <div class="text-body-2 font-weight-bold text-truncate" style="max-width: 300px">
                                                {{ item.tenSanPham }}
                                            </div>
                                            <div class="text-caption text-grey">{{ item.tenMauSac }} / {{ item.tenKichThuoc }}</div>
                                        </div>
                                        <v-icon v-if="isSelected" color="#4a7c59">mdi-check-circle</v-icon>
                                    </v-card>
                                </v-item>
                            </v-col>
                        </v-row>
                    </v-item-group>
                </div>

                <div class="text-center mb-4">
                    <p class="text-subtitle-2 mb-1">Chất lượng sản phẩm</p>
                    <v-rating v-model="rating" color="amber" active-color="amber" hover size="x-large"></v-rating>
                </div>

                <v-textarea
                    v-model="comment"
                    label="Nhận xét của bạn *"
                    placeholder="Hãy chia sẻ cảm nhận của bạn về sản phẩm này nhé (chất liệu, màu sắc, form dáng...)"
                    variant="outlined"
                    rows="4"
                    auto-grow
                    hide-details="auto"
                    maxlength="1000"
                    counter="1000"
                    :rules="[
                        (v) => !!v?.trim() || 'Vui lòng nhập nhận xét',
                        (v) => (v && v.trim().length >= 5) || 'Nhận xét tối thiểu 5 ký tự'
                    ]"
                ></v-textarea>

                <div class="mt-4">
                    <div class="d-flex align-center justify-space-between mb-2">
                        <span class="text-subtitle-2 font-weight-medium" style="color: #3a3835">
                            Thêm ảnh thực tế (tối đa {{ MAX_REVIEW_IMAGES }} ảnh)
                        </span>
                        <span class="text-caption" style="color: #757069"> {{ reviewImages.length }}/{{ MAX_REVIEW_IMAGES }} </span>
                    </div>
                    <label for="review-image-upload" class="d-none">Tải ảnh đánh giá sản phẩm</label>
                    <input
                        id="review-image-upload"
                        ref="reviewImageInput"
                        type="file"
                        accept="image/*"
                        multiple
                        class="d-none"
                        @change="handleReviewImageUpload"
                    />
                    <div class="d-flex flex-wrap ga-3 align-center">
                        <div
                            v-for="(imgSrc, idx) in reviewImages"
                            :key="idx"
                            class="position-relative"
                            style="width: 76px; height: 76px; border: 1px solid #e6e1d8; border-radius: 2px; overflow: hidden"
                        >
                            <v-img :src="imgSrc" width="76" height="76" cover></v-img>
                            <v-btn
                                icon
                                size="x-small"
                                color="#3a3835"
                                variant="flat"
                                class="position-absolute"
                                style="top: 2px; right: 2px; width: 20px; height: 20px; min-width: 20px"
                                @click="removeReviewImage(idx)"
                            >
                                <v-icon size="12" color="white">mdi-close</v-icon>
                            </v-btn>
                        </div>
                        <v-btn
                            v-if="reviewImages.length < MAX_REVIEW_IMAGES"
                            variant="outlined"
                            color="#4a7c59"
                            rounded="0"
                            height="76"
                            width="76"
                            class="d-flex flex-column align-center justify-center"
                            style="border-style: dashed"
                            :loading="isUploadingImage"
                            :disabled="isSubmitting"
                            @click="triggerImagePicker"
                        >
                            <v-icon size="22">mdi-camera-plus-outline</v-icon>
                            <span style="font-size: 10px; margin-top: 4px">Thêm ảnh</span>
                        </v-btn>
                    </div>
                </div>
            </v-card-text>

            <v-card-actions class="pa-4 pt-0">
                <v-spacer></v-spacer>
                <v-btn variant="text" class="text-none font-weight-bold" @click="showModal = false" :disabled="isSubmitting">Hủy</v-btn>
                <v-btn
                    color="#4a7c59"
                    variant="flat"
                    class="text-none font-weight-bold px-6 text-white"
                    :loading="isSubmitting"
                    @click="submitReview"
                >
                    Gửi đánh giá
                </v-btn>
            </v-card-actions>
        </v-card>
    </v-dialog>
</template>
