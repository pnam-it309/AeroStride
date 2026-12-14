<script setup>
defineProps({
    title: { type: String, default: 'Bộ lọc' },
    loading: { type: Boolean, default: false },
    isRefreshing: { type: Boolean, default: false },
    resetText: { type: String, default: 'Đặt lại' },
    hideReset: { type: Boolean, default: false }
});

const emit = defineEmits(['refresh', 'search']);
</script>

<template>
    <v-card class="filter-card elevation-0" elevation="0">
        <v-card-text class="pa-4 px-5">
            <div v-if="title" class="filter-header d-flex align-center mb-2">
                <v-icon color="primary" class="filter-main-icon" size="18">mdi-filter-variant</v-icon>
                <div class="filter-title">{{ title }}</div>
            </div>

            <v-row dense align="end" class="filter-grid">
                <!-- Các ô filter -->
                <slot></slot>

                <!-- Nút làm mới - quay lại row -->
                <v-col v-if="!hideReset" cols="auto" class="filter-reset-col ml-auto align-self-end pb-0.5">
                    <v-btn
                        variant="outlined"
                        color="primary"
                        class="reset-btn"
                        aria-label="Làm mới bộ lọc"
                        :disabled="loading || isRefreshing"
                        @click="emit('refresh')"
                    >
                        <v-icon size="18">
                            {{ isRefreshing ? 'mdi-loading' : 'mdi-refresh' }}
                        </v-icon>
                        <v-tooltip activator="parent" location="top"> Làm mới bộ lọc </v-tooltip>
                    </v-btn>
                </v-col>
            </v-row>

            <!-- Vùng chứa nội dung phụ bên dưới (như slider) -->
            <slot name="after"></slot>
        </v-card-text>
    </v-card>
</template>

<style scoped>
/* Scoped styles kept minimal; core styles moved to _admin-common.scss */
:deep(.v-field) {
    border-radius: var(--admin-radius-control, 8px) !important;
}

:deep(.reset-btn .mdi-loading) {
    animation: filter-spin 1.2s cubic-bezier(0.4, 0, 0.2, 1) infinite;
}
@keyframes filter-spin {
    from {
        transform: rotate(0deg);
    }
    to {
        transform: rotate(360deg);
    }
}
</style>
