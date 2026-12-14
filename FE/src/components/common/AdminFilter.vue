<script setup>
import { computed } from 'vue';
import { useI18n } from '@/i18n';

const props = defineProps({
    title: { type: String, default: '' },
    loading: { type: Boolean, default: false },
    isRefreshing: { type: Boolean, default: false },
    resetText: { type: String, default: '' },
    hideReset: { type: Boolean, default: false }
});

const emit = defineEmits(['refresh', 'search']);
const { t } = useI18n();

const resolvedTitle = computed(() => {
    if (!props.title || props.title === 'Bộ lọc') return t('common.filter');
    return props.title;
});
const resolvedRefreshLabel = computed(() => t('common.refreshFilter'));
</script>

<template>
    <v-card class="filter-card elevation-0" elevation="0">
        <v-card-text class="pa-4 px-5">
            <div v-if="resolvedTitle" class="filter-header d-flex align-center mb-2">
                <v-icon color="primary" class="filter-main-icon" size="18">mdi-filter-variant</v-icon>
                <div class="filter-title">{{ resolvedTitle }}</div>
            </div>

            <v-row dense align="end" class="filter-grid">
                <slot></slot>

                <v-col v-if="!hideReset" cols="auto" class="filter-reset-col ml-auto align-self-end">
                    <v-btn
                        variant="outlined"
                        color="primary"
                        class="reset-btn"
                        :aria-label="resolvedRefreshLabel"
                        :disabled="loading || isRefreshing"
                        @click="emit('refresh')"
                    >
                        <v-icon size="18">
                            {{ isRefreshing ? 'mdi-loading' : 'mdi-refresh' }}
                        </v-icon>
                        <v-tooltip activator="parent" location="top">{{ resolvedRefreshLabel }}</v-tooltip>
                    </v-btn>
                </v-col>
            </v-row>

            <slot name="after"></slot>
        </v-card-text>
    </v-card>
</template>

<style scoped>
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
