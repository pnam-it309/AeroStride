<script setup>
import { computed, nextTick } from 'vue';

const props = defineProps({
    modelValue: { type: Number, default: 1 },
    pageSize: { type: Number, default: 10 },
    totalPages: { type: Number, default: 1 },
    totalElements: { type: Number, default: 0 },
    currentSize: { type: Number, default: 0 }
});

const emit = defineEmits(['update:modelValue', 'update:pageSize', 'update:page-size', 'change']);

const page = computed({
    get: () => props.modelValue,
    set: async (val) => {
        emit('update:modelValue', val);
        await nextTick();
        emit('change');
    }
});

const size = computed({
    get: () => props.pageSize,
    set: async (val) => {
        emit('update:pageSize', val);
        emit('update:page-size', val);
        emit('update:modelValue', 1);
        await nextTick();
        emit('change');
    }
});

const pageSizes = [10, 20, 50, 100];

const computedTotalPages = computed(() => {
    if (props.totalElements > 0 && props.pageSize > 0) {
        return Math.max(1, Math.ceil(props.totalElements / props.pageSize));
    }
    return Math.max(1, props.totalPages || 1);
});

const startItem = computed(() => (page.value - 1) * props.pageSize + 1);
const endItem = computed(() => Math.min(startItem.value + props.currentSize - 1, props.totalElements));
const shouldShowPagination = computed(() => props.totalElements > 0);
const hasPrev = computed(() => page.value > 1);
const hasNext = computed(() => page.value < computedTotalPages.value);

const visiblePages = computed(() => {
    const total = computedTotalPages.value;
    const current = page.value;
    const maxVisible = 5;
    let start = Math.max(1, current - Math.floor(maxVisible / 2));
    let end = Math.min(total, start + maxVisible - 1);
    if (end - start + 1 < maxVisible) start = Math.max(1, end - maxVisible + 1);
    start = Math.max(1, start);
    end = Math.min(total, end);
    const pages = [];
    for (let i = start; i <= end; i++) pages.push(i);
    return pages;
});

const goPrev = async () => {
    if (hasPrev.value) page.value--;
};
const goNext = async () => {
    if (hasNext.value) page.value++;
};
const goToPage = async (p) => {
    if (p >= 1 && p <= computedTotalPages.value) page.value = p;
};

const handleJump = (e) => {
    const val = e.target.value;
    if (!val) return;
    const p = Number.parseInt(val, 10);
    if (!Number.isNaN(p)) {
        void goToPage(p);
    }
    e.target.value = '';
};
</script>

<template>
    <div class="pagination-shell d-flex align-center justify-space-between">
        <div class="pagination-summary text-medium-emphasis">
            Đang hiển thị <strong>{{ startItem }}-{{ endItem }}</strong> trong tổng số <strong>{{ totalElements }}</strong> kết quả
        </div>

        <div v-if="shouldShowPagination" class="d-flex align-center flex-wrap justify-end ga-2">
            <div class="d-flex align-center mr-2">
                <span class="pagination-label mr-2">Hiển thị</span>
                <select v-model.number="size" aria-label="Số dòng hiển thị mỗi trang" class="page-size-select">
                    <option v-for="s in pageSizes" :key="s" :value="s">{{ s }} dòng</option>
                </select>
            </div>

            <div class="mini-pager" aria-label="Pagination">
                <button type="button" class="pager-btn" :disabled="!hasPrev" @click="goPrev">&lt;</button>
                <template v-if="visiblePages[0] > 1">
                    <button type="button" class="pager-btn" @click="goToPage(1)">1</button>
                    <input
                        v-if="visiblePages[0] > 2"
                        type="text"
                        inputmode="numeric"
                        aria-label="Chuyển đến trang"
                        class="pager-ellipsis pager-jump-input"
                        placeholder="..."
                        @keyup.enter="handleJump"
                        @blur="handleJump"
                        title="Nhập trang và ấn Enter"
                    />
                </template>
                <button
                    v-for="p in visiblePages"
                    :key="p"
                    type="button"
                    :class="['pager-btn', { 'pager-active': p === page }]"
                    @click="goToPage(p)"
                >
                    {{ p }}
                </button>
                <template v-if="visiblePages[visiblePages.length - 1] < computedTotalPages">
                    <input
                        v-if="visiblePages[visiblePages.length - 1] < computedTotalPages - 1"
                        type="text"
                        inputmode="numeric"
                        aria-label="Chuyển đến trang"
                        class="pager-ellipsis pager-jump-input"
                        placeholder="..."
                        @keyup.enter="handleJump"
                        @blur="handleJump"
                        title="Nhập trang và ấn Enter"
                    />
                    <button type="button" class="pager-btn" @click="goToPage(computedTotalPages)">{{ computedTotalPages }}</button>
                </template>
                <button type="button" class="pager-btn" :disabled="!hasNext" @click="goNext">&gt;</button>
            </div>
        </div>
    </div>
</template>

<style scoped>
.pagination-shell {
    width: 100%;
    gap: 12px;
    flex-wrap: wrap;
}

.pagination-summary {
    font-size: 12px !important;
    line-height: 1.3;
}
.pagination-summary strong {
    color: #000;
    font-weight: 700;
}
.pagination-label {
    font-size: 12px !important;
    color: #000;
    font-weight: 500;
}
.page-size-select {
    border: 1px solid #cbd5e1;
    padding: 2px 6px;
    border-radius: 6px;
    font-size: 12px;
    font-weight: 600;
    line-height: 1.2;
    outline: none;
    cursor: pointer;
    background: #ffffff;
    color: #000;
    appearance: auto;
}
.mini-pager {
    display: inline-flex;
    align-items: center;
    gap: 3px;
    flex-wrap: wrap;
}
.pager-btn {
    min-width: 26px;
    height: 26px;
    border-radius: 6px;
    border: 1px solid #dbe4ef;
    font-size: 12px !important;
    font-weight: 700;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    background: #ffffff;
    color: #000;
    cursor: pointer;
}
.pager-active {
    border-color: #1e3a8a;
    background-color: #1e3a8a;
    color: #ffffff !important;
}
.pager-btn:disabled {
    color: #cbd5e1;
    cursor: not-allowed;
    background: #f8fafc;
}
.pager-ellipsis {
    color: #94a3b8;
    font-size: 12px;
    padding: 0;
}
.pager-jump-input {
    width: 26px;
    height: 26px;
    text-align: center;
    border: 1px solid transparent;
    background: transparent;
    cursor: text;
    border-radius: 6px;
    outline: none;
    transition: all 0.2s ease;
    font-size: 12px;
}
.pager-jump-input:focus,
.pager-jump-input:hover {
    border: 1px solid #dbe4ef;
    background: #ffffff;
    color: #000;
}
.pager-jump-input::placeholder {
    color: #94a3b8;
    text-align: center;
    letter-spacing: 2px;
}
</style>
