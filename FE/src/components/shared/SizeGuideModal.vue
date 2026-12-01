<script setup>
import { ref, computed } from 'vue';

const props = defineProps({
    modelValue: {
        type: Boolean,
        default: false
    },
    availableSizes: {
        type: Array,
        default: () => []
    }
});

const emit = defineEmits(['update:modelValue', 'select-size']);

const isOpen = computed({
    get: () => props.modelValue,
    set: (val) => emit('update:modelValue', val)
});

const footLengthCm = ref(25.5);
const footShape = ref('normal'); // 'narrow' | 'normal' | 'wide'

const sizeChart = [
    { eu: 36, us: 4.5, uk: 3.5, cm: 22.5 },
    { eu: 37, us: 5.5, uk: 4.5, cm: 23.2 },
    { eu: 38, us: 6.0, uk: 5.0, cm: 24.0 },
    { eu: 39, us: 6.5, uk: 5.5, cm: 24.5 },
    { eu: 40, us: 7.0, uk: 6.0, cm: 25.0 },
    { eu: 41, us: 8.0, uk: 7.0, cm: 26.0 },
    { eu: 42, us: 8.5, uk: 7.5, cm: 26.5 },
    { eu: 43, us: 9.5, uk: 8.5, cm: 27.5 },
    { eu: 44, us: 10.0, uk: 9.0, cm: 28.0 },
    { eu: 45, us: 11.0, uk: 10.0, cm: 29.0 },
    { eu: 46, us: 12.0, uk: 11.0, cm: 30.0 }
];

const recommendedRow = computed(() => {
    const adjustedCm = footLengthCm.value + (footShape.value === 'wide' ? 0.5 : footShape.value === 'narrow' ? -0.2 : 0.2);
    const match = sizeChart.find((row) => row.cm >= adjustedCm);
    return match || sizeChart[sizeChart.length - 1];
});

const matchedAvailableSize = computed(() => {
    const targetEu = String(recommendedRow.value.eu);
    return props.availableSizes.find((s) => String(s).replace(/[^0-9.]/g, '') === targetEu) || null;
});

const applyRecommendedSize = () => {
    if (matchedAvailableSize.value) {
        emit('select-size', matchedAvailableSize.value);
        isOpen.value = false;
    }
};
</script>

<template>
    <v-dialog v-model="isOpen" max-width="760" scrollable>
        <v-card class="size-guide-card" rounded="0">
            <!-- Header -->
            <div class="sg-header d-flex align-center justify-space-between px-6 py-4">
                <div>
                    <span class="sg-kicker">AEROSTRIDE FIT GUIDE</span>
                    <h3 class="text-h6 font-weight-bold text-charcoal mt-1">Hướng Dẫn Chọn Size Giày Chạy Bộ</h3>
                </div>
                <v-btn icon="mdi-close" variant="text" size="small" @click="isOpen = false"></v-btn>
            </div>

            <v-card-text class="pa-6">
                <!-- Interactive Calculator -->
                <div class="sg-calc-box pa-5 mb-6">
                    <div class="d-flex flex-wrap align-center justify-space-between ga-4 mb-4">
                        <div>
                            <div class="text-subtitle-2 font-weight-bold text-charcoal">
                                Tính nhanh size phù hợp theo chiều dài bàn chân
                            </div>
                            <div class="text-caption text-muted">
                                Kéo thanh trượt theo chiều dài đo từ gót chân đến đầu ngón chân dài nhất.
                            </div>
                        </div>
                        <div class="sg-result-pill">
                            <span class="text-caption mr-2">Gợi ý:</span>
                            <strong>EU {{ recommendedRow.eu }}</strong>
                            <span class="text-caption ml-2">(US {{ recommendedRow.us }} / UK {{ recommendedRow.uk }})</span>
                        </div>
                    </div>

                    <div class="d-flex align-center ga-4 mb-4">
                        <span class="text-caption font-weight-bold text-charcoal" style="min-width: 72px">
                            {{ footLengthCm.toFixed(1) }} cm
                        </span>
                        <v-slider
                            v-model="footLengthCm"
                            :min="22"
                            :max="30"
                            :step="0.5"
                            color="#4a7c59"
                            track-color="#d8d2c7"
                            hide-details
                            thumb-label
                        ></v-slider>
                    </div>

                    <div class="d-flex flex-wrap align-center justify-space-between ga-3">
                        <div class="d-flex align-center flex-wrap ga-2">
                            <span class="text-caption font-weight-bold text-charcoal mr-1">Form bàn chân:</span>
                            <v-btn
                                size="small"
                                rounded="0"
                                :variant="footShape === 'narrow' ? 'flat' : 'outlined'"
                                :color="footShape === 'narrow' ? '#4a7c59' : '#3a3835'"
                                class="text-none"
                                @click="footShape = 'narrow'"
                            >
                                Chân thon
                            </v-btn>
                            <v-btn
                                size="small"
                                rounded="0"
                                :variant="footShape === 'normal' ? 'flat' : 'outlined'"
                                :color="footShape === 'normal' ? '#4a7c59' : '#3a3835'"
                                class="text-none"
                                @click="footShape = 'normal'"
                            >
                                Bình thường
                            </v-btn>
                            <v-btn
                                size="small"
                                rounded="0"
                                :variant="footShape === 'wide' ? 'flat' : 'outlined'"
                                :color="footShape === 'wide' ? '#4a7c59' : '#3a3835'"
                                class="text-none"
                                @click="footShape = 'wide'"
                            >
                                Chân bè / Mu cao
                            </v-btn>
                        </div>

                        <v-btn
                            v-if="matchedAvailableSize"
                            size="small"
                            rounded="0"
                            color="#4a7c59"
                            variant="flat"
                            class="text-none font-weight-bold text-white px-4"
                            @click="applyRecommendedSize"
                        >
                            <v-icon size="16" class="mr-1">mdi-check</v-icon>
                            Chọn size EU {{ recommendedRow.eu }}
                        </v-btn>
                        <span v-else-if="availableSizes.length > 0" class="text-caption text-muted">
                            Size EU {{ recommendedRow.eu }} hiện hết hàng ở màu đang chọn
                        </span>
                    </div>
                </div>

                <!-- Conversion Table -->
                <div class="mb-6">
                    <div class="text-subtitle-2 font-weight-bold text-charcoal mb-3">Bảng quy đổi kích cỡ chuẩn</div>
                    <v-table density="compact" class="sg-table">
                        <thead>
                            <tr>
                                <th scope="col">Size EU</th>
                                <th scope="col">Size US</th>
                                <th scope="col">Size UK</th>
                                <th scope="col">Chiều dài chân (cm)</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr
                                v-for="row in sizeChart"
                                :key="row.eu"
                                :class="{ 'sg-row-active': row.eu === recommendedRow.eu }"
                            >
                                <td class="font-weight-bold">{{ row.eu }}</td>
                                <td>{{ row.us }}</td>
                                <td>{{ row.uk }}</td>
                                <td>{{ row.cm.toFixed(1) }} cm</td>
                            </tr>
                        </tbody>
                    </v-table>
                </div>

                <!-- 3-step measuring guide -->
                <div class="sg-steps pa-4">
                    <div class="text-subtitle-2 font-weight-bold text-charcoal mb-3">3 bước tự đo chân chính xác tại nhà</div>
                    <v-row dense>
                        <v-col cols="12" sm="4">
                            <div class="sg-step-item">
                                <span class="sg-step-num">01</span>
                                <div class="text-caption font-weight-bold text-charcoal mb-1">Đặt gót sát tường</div>
                                <p class="text-caption text-muted mb-0">
                                    Đặt tờ giấy trắng sát chân tường, đứng thẳng để gót chân chạm nhẹ vào tường.
                                </p>
                            </div>
                        </v-col>
                        <v-col cols="12" sm="4">
                            <div class="sg-step-item">
                                <span class="sg-step-num">02</span>
                                <div class="text-caption font-weight-bold text-charcoal mb-1">Đánh dấu đầu ngón chân</div>
                                <p class="text-caption text-muted mb-0">
                                    Dùng bút đánh dấu điểm dài nhất của ngón chân, đo cả hai bàn chân và lấy số lớn hơn.
                                </p>
                            </div>
                        </v-col>
                        <v-col cols="12" sm="4">
                            <div class="sg-step-item">
                                <span class="sg-step-num">03</span>
                                <div class="text-caption font-weight-bold text-charcoal mb-1">Cộng dư mũi giày chạy</div>
                                <p class="text-caption text-muted mb-0">
                                    Giày chạy bộ nên dư 0.5 cm ở mũi để tránh đau móng khi chạy đường dài.
                                </p>
                            </div>
                        </v-col>
                    </v-row>
                </div>
            </v-card-text>
        </v-card>
    </v-dialog>
</template>

<style scoped>
.size-guide-card {
    background: #f7f5f0 !important;
    border: 1px solid #e2ddd3;
}

.sg-header {
    background: #f1ede5;
    border-bottom: 1px solid #e2ddd3;
}

.sg-kicker {
    font-size: 11px;
    font-weight: 800;
    letter-spacing: 0.12em;
    color: #4a7c59;
}

.text-charcoal {
    color: #3a3835;
}

.text-muted {
    color: #6b6760;
}

.sg-calc-box {
    background: #ffffff;
    border: 1px solid #e2ddd3;
    border-radius: 2px;
}

.sg-result-pill {
    background: #eef5f0;
    border: 1px solid #4a7c59;
    color: #2f573b;
    padding: 6px 14px;
    border-radius: 2px;
    font-size: 14px;
}

.sg-table {
    background: #ffffff !important;
    border: 1px solid #e2ddd3;
}

.sg-table th {
    background: #f1ede5 !important;
    color: #3a3835 !important;
    font-weight: 700 !important;
    font-size: 12px !important;
    text-transform: uppercase;
}

.sg-row-active {
    background: #eef5f0 !important;
    color: #2f573b !important;
}

.sg-steps {
    background: #f1ede5;
    border: 1px solid #e2ddd3;
    border-radius: 2px;
}

.sg-step-num {
    display: inline-block;
    font-size: 11px;
    font-weight: 800;
    color: #4a7c59;
    letter-spacing: 0.08em;
    margin-bottom: 4px;
}
</style>
