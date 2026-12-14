<script setup>
import { ref, onMounted } from 'vue';
import ClientLoginForm from '@/components/auth/client/ClientLoginForm.vue';
import LogoClient from '@/layouts/full/logo/LogoClient.vue';
import { PATH } from '@/router/routePaths';

const currentShoeIndex = ref(0);

import s4 from '@/assets/images/products/s4.jpg';
import catTraining from '@/assets/images/products/cat_training.jpg';
import s7 from '@/assets/images/products/s7.jpg';
import s11 from '@/assets/images/products/s11.jpg';

const shoes = [s4, catTraining, s7, s11];

onMounted(() => {
    setInterval(() => {
        currentShoeIndex.value = (currentShoeIndex.value + 1) % shoes.length;
    }, 3000);
});
</script>
<template>
    <div class="client-auth-wrapper bg-white min-h-screen d-flex align-center justify-center">
        <!-- Main Container -->
        <v-container fluid class="pa-0 h-100vh">
            <v-row no-gutters class="h-100vh">
                <!-- Left Side: Swiss Architectural Warm Stone Studio -->
                <v-col
                    cols="12"
                    md="6"
                    lg="7"
                    class="d-none d-md-flex position-relative visual-section align-center justify-center overflow-hidden"
                >
                    <div class="content-wrapper text-left z-index-2 w-100 px-12" style="max-width: 640px">
                        <div class="mb-10 logo-container">
                            <LogoClient class="mega-logo" />
                        </div>

                        <span class="sw-kicker mb-4">AEROSTRIDE // MEMBER ACCESS</span>

                        <h1
                            class="text-h2 font-weight-black mb-5 tracking-tight hero-text text-uppercase"
                            style="letter-spacing: -0.03em; color: var(--sw-title)"
                        >
                            BƯỚC ĐI<br /><span style="color: var(--sw-accent)">ĐỘT PHÁ.</span>
                        </h1>
                        <p class="text-body-1 max-w-md mb-8 leading-relaxed" style="color: var(--sw-ink-2)">
                            Khám phá bộ sưu tập giày thể thao chính hãng chuẩn hiệu năng. Quản lý đơn hàng, lưu yêu thích và nhận ưu đãi
                            thành viên.
                        </p>

                        <!-- Architectural Shoe Frame -->
                        <div class="shoe-showcase mt-4">
                            <div class="slider-wrapper">
                                <transition-group name="fade-slide">
                                    <v-img
                                        v-for="(shoe, index) in shoes"
                                        v-show="currentShoeIndex === index"
                                        :key="shoe"
                                        :src="shoe"
                                        class="floating-shoe-premium absolute-shoe"
                                        width="100%"
                                        max-width="500"
                                        cover
                                    ></v-img>
                                </transition-group>
                            </div>
                        </div>
                    </div>
                </v-col>

                <!-- Right Side: Login Form -->
                <v-col cols="12" md="6" lg="5" class="d-flex align-center justify-center form-section bg-white">
                    <div class="auth-form-container w-100 px-sm-12 px-6 py-10" style="max-width: 500px">
                        <!-- Mobile Logo -->
                        <div class="text-center mb-10 d-md-none transform-zoom">
                            <LogoClient class="mega-logo" />
                        </div>

                        <!-- Header -->
                        <div class="mb-10 text-center">
                            <h2 class="text-h4 font-weight-black mb-3" style="color: var(--sw-title)">Chào mừng trở lại</h2>
                            <p class="text-body-1" style="color: var(--sw-ink-2)">
                                Đăng nhập để tiếp tục mua sắm và quản lý đơn hàng của bạn.
                            </p>
                        </div>

                        <!-- Form Component -->
                        <ClientLoginForm />

                        <!-- Footer -->
                        <div class="mt-12 text-center">
                            <p class="text-body-1" style="color: var(--sw-ink-2)">
                                Bạn chưa có tài khoản?
                                <RouterLink
                                    :to="PATH.REGISTER"
                                    class="text-decoration-none font-weight-bold ml-2 premium-link pb-1 hover-effect"
                                    style="color: var(--sw-accent); border-bottom: 2px solid var(--sw-accent)"
                                >
                                    Đăng ký ngay
                                </RouterLink>
                            </p>
                        </div>
                    </div>
                </v-col>
            </v-row>
        </v-container>
    </div>
</template>

<style scoped>
.h-100vh {
    height: 100vh;
}

.min-h-screen {
    min-height: 100vh;
}

.z-index-2 {
    z-index: 2;
}

.max-w-md {
    max-width: 600px;
}

.leading-relaxed {
    line-height: 1.6 !important;
}

.text-primary-accent {
    color: var(--sw-accent);
}

.hero-text {
    font-family: 'Plus Jakarta Sans', sans-serif !important;
    line-height: 1.06;
    text-shadow: none;
}

.visual-section {
    position: relative;
    background-color: var(--sw-surface);
    background-image:
        linear-gradient(to right, rgba(58, 56, 53, 0.06) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(58, 56, 53, 0.06) 1px, transparent 1px);
    background-size: 40px 40px;
    border-right: 1px solid var(--sw-border);
}

.floating-shoe-premium {
    border-radius: 2px !important;
    border: 1px solid var(--sw-border);
    box-shadow: none !important;
}

.form-section {
    position: relative;
    z-index: 10;
    box-shadow: none;
}

.hover-effect {
    transition: all 0.3s ease;
}

.hover-effect:hover {
    color: var(--sw-accent-hover) !important;
    border-color: var(--sw-accent-hover) !important;
}

/* New Styles for Slider and Logo */
.subtle-logo {
    opacity: 1;
    transition: all 0.5s ease;
    mix-blend-mode: darken;
    /* Darken hoạt động tốt hơn để triệt tiêu nền trắng trên nền sáng */
}

.logo-container:hover .subtle-logo {
    opacity: 1;
    filter: brightness(1) contrast(1);
    transform: scale(1.05);
}

.slider-wrapper {
    position: relative;
    height: 420px;
    /* Điều chỉnh chiều cao hợp lý */
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-top: -10px;
    /* Kéo lên trên một chút so với văn bản */
    margin-bottom: 50px;
    /* Thêm khoảng trống ở dưới để không dính đáy */
}

.absolute-shoe {
    position: absolute !important;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
}

/* Fade Slide Transition */
.fade-slide-enter-active,
.fade-slide-leave-active {
    transition: all 1s cubic-bezier(0.4, 0, 0.2, 1);
}

.fade-slide-enter-from {
    opacity: 0;
    transform: translate(-50%, -40%) rotate(5deg) scale(0.8);
}

.fade-slide-leave-to {
    opacity: 0;
    transform: translate(-50%, -60%) rotate(-5deg) scale(1.2);
}

.shoe-showcase {
    perspective: 1000px;
}
</style>
