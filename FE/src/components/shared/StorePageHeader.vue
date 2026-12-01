<script setup>
import { useRouter } from 'vue-router';
import { PATH } from '@/router/routePaths';

const router = useRouter();

defineProps({
    kicker: {
        type: String,
        default: '01 // AEROSTRIDE'
    },
    title: {
        type: String,
        required: true
    },
    subtitle: {
        type: String,
        default: ''
    },
    breadcrumbs: {
        type: Array,
        default: () => []
    }
});

const navigateCrumb = (to) => {
    if (!to) return;
    router.push(to);
};
</script>

<template>
    <section class="sw-page-header">
        <div class="sw-container">
            <nav v-if="breadcrumbs.length > 0" class="sw-breadcrumbs" aria-label="Breadcrumb">
                <span class="sw-crumb-link" @click="navigateCrumb(PATH.LANDING)">Trang chủ</span>
                <template v-for="(crumb, idx) in breadcrumbs" :key="idx">
                    <span class="sw-crumb-sep">/</span>
                    <span
                        v-if="crumb.to && idx < breadcrumbs.length - 1"
                        class="sw-crumb-link"
                        @click="navigateCrumb(crumb.to)"
                    >
                        {{ crumb.label }}
                    </span>
                    <span v-else class="sw-crumb-active">{{ crumb.label }}</span>
                </template>
            </nav>

            <div class="sw-page-header-grid">
                <div>
                    <span v-if="kicker" class="sw-kicker">{{ kicker }}</span>
                    <h1 class="sw-page-title">{{ title }}<span class="sw-title-dot">.</span></h1>
                    <p v-if="subtitle" class="sw-page-subtitle">{{ subtitle }}</p>
                </div>

                <div v-if="$slots.right" class="sw-page-header-right">
                    <slot name="right" />
                </div>
            </div>
        </div>
    </section>
</template>

<style scoped>
.sw-page-header-right {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
}
</style>
