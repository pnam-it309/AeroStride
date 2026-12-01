<script setup>
import { RouterLink } from 'vue-router';
import logo from '@/assets/images/logos/logoclient.jpg';

defineProps({
    dark: {
        type: Boolean,
        default: false
    },
    hideText: {
        type: Boolean,
        default: false
    }
});
</script>

<template>
    <div class="logo-client-container">
        <RouterLink to="/" class="logo-link d-flex align-center ga-3 text-decoration-none">
            <div class="logo-img-box">
                <img :src="logo" alt="AeroStride Logo" class="logo-img" />
            </div>
            <div v-if="!hideText" class="logo-text-block d-flex align-center">
                <span class="brand-text-italic" :class="{ 'is-dark': dark }">AERO<span class="brand-accent">STRIDE</span></span>
            </div>
        </RouterLink>
    </div>
</template>

<style scoped lang="scss">
.logo-client-container {
    display: inline-flex;
    align-items: center;
}

.logo-link {
    cursor: pointer;
    transition: opacity 0.18s ease;

    &:hover {
        .brand-accent {
            color: var(--sw-accent-hover, #3b6648);
        }

        .logo-img {
            transform: scale(1.04);
        }
    }
}

.logo-img-box {
    width: 38px;
    height: 38px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 2px;
    background: transparent;
    overflow: hidden;
    flex-shrink: 0;
}

.logo-img {
    width: 100%;
    height: 100%;
    object-fit: contain;
    mix-blend-mode: multiply;
    filter: grayscale(100%) contrast(1.1);
    transition: transform 0.25s ease;
}

.logo-text-block {
    line-height: 1;
    padding-right: 4px;
}

/* Swiss Modernism 2.0 Warm Graphite + Terracotta wordmark */
.brand-text-italic {
    font-size: 1.38rem;
    font-weight: 900;
    font-style: italic;
    letter-spacing: -0.02em;
    text-transform: uppercase;
    font-family: 'Be Vietnam Pro', 'Inter', sans-serif;
    color: var(--sw-title, #3a3835);
    display: block;
    line-height: 1;
    padding-right: 4px;
    white-space: nowrap;

    &.is-dark {
        color: var(--sw-title, #3a3835);
    }
}

.brand-accent {
    color: var(--sw-accent, #4a7c59);
    transition: color 0.18s ease;
}

@media (max-width: 600px) {
    .logo-img-box {
        width: 32px;
        height: 32px;
    }

    .brand-text-italic {
        font-size: 1.2rem;
    }
}
</style>
