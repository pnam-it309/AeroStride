<script setup>
import { ref, onMounted } from 'vue';
import ClientRegisterForm from '@/components/auth/client/ClientRegisterForm.vue';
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
        <v-container fluid class="pa-0 h-100vh">
            <v-row no-gutters class="h-100vh">
                <!-- Left Side: Dynamic Visual / Branding -->
                <v-col
                    cols="12"
                    md="6"
                    lg="7"
                    class="d-none d-md-flex position-relative visual-section align-center justify-center overflow-hidden bg-white"
                >
                    <!-- Overlay gradient -->
                    <div class="overlay-gradient-blue"></div>

                    <!-- Decorative Elements -->
                    <div class="geometric-shape shape-1"></div>
                    <div class="geometric-shape shape-2"></div>

                    <div class="content-wrapper text-center z-index-2 w-100 px-10">
                        <div class="mb-8 logo-container">
                            <LogoClient class="mega-logo" />
                        </div>

                        <span class="sw-kicker mb-4">AEROSTRIDE // NEW MEMBER</span>

                        <h1
                            class="text-h2 font-weight-black mb-6 tracking-tight hero-text text-uppercase"
                            style="letter-spacing: -1px; color: var(--sw-title)"
                        >
                            HÀNH TRÌNH<br /><span style="color: var(--sw-accent)">BẮT ĐẦU ĐÂY</span>
                        </h1>
                        <p class="text-body-1 font-weight-medium max-w-md mx-auto mb-8 leading-relaxed" style="color: var(--sw-ink-2)">
                            Tạo tài khoản miễn phí và khám phá bộ sưu tập giày thể thao chính hãng của AeroStride. Trải nghiệm mua sắm cá
                            nhân hóa dành riêng cho bạn.
                        </p>

                        <!-- Benefits list -->
                        <div class="benefits-list d-flex flex-column align-center ga-3">
                            <div
                                v-for="(item, i) in [
                                    { icon: 'mdi-truck-fast-outline', text: 'Giao hàng siêu tốc toàn quốc' },
                                    { icon: 'mdi-tag-heart-outline', text: 'Ưu đãi độc quyền cho thành viên' },
                                    { icon: 'mdi-history', text: 'Theo dõi đơn hàng dễ dàng' }
                                ]"
                                :key="i"
                                class="benefit-item d-flex align-center ga-3"
                            >
                                <v-icon :icon="item.icon" color="#4a7c59" size="22" />
                                <span class="text-body-2 font-weight-medium" style="color: var(--sw-title)">{{ item.text }}</span>
                            </div>
                        </div>

                        <!-- Animated Shoe Slider -->
                        <div class="shoe-showcase mt-6">
                            <div class="slider-wrapper">
                                <transition-group name="fade-slide">
                                    <v-img
                                        v-for="(shoe, index) in shoes"
                                        v-show="currentShoeIndex === index"
                                        :key="shoe"
                                        :src="shoe"
                                        class="mx-auto floating-shoe-premium absolute-shoe"
                                        width="100%"
                                        max-width="420"
                                        cover
                                    />
                                </transition-group>
                            </div>
                        </div>
                    </div>
                </v-col>

                <!-- Right Side: Register Form -->
                <v-col cols="12" md="6" lg="5" class="d-flex align-center justify-center form-section bg-white">
                    <div class="auth-form-container w-100 px-sm-12 px-6 py-8" style="max-width: 520px">
                        <!-- Mobile Logo -->
                        <div class="text-center mb-8 d-md-none">
                            <LogoClient class="mega-logo" />
                        </div>

                        <!-- Header -->
                        <div class="mb-6 text-center">
                            <div class="register-icon-wrapper mx-auto mb-4">
                                <v-icon icon="mdi-account-plus-outline" size="32" color="#4a7c59" />
                            </div>
                            <h2 class="text-h5 font-weight-black mb-2" style="color: var(--sw-title)">Tạo tài khoản mới</h2>
                            <p class="text-body-2" style="color: var(--sw-ink-2)">Điền thông tin bên dưới để bắt đầu hành trình của bạn.</p>
                        </div>

                        <!-- Register Form Component -->
                        <ClientRegisterForm />

                        <!-- Footer: link back to login -->
                        <div class="mt-8 text-center">
                            <p class="text-body-2" style="color: var(--sw-ink-2)">
                                Đã có tài khoản?
                                <RouterLink
                                    :to="PATH.LOGIN"
                                    class="text-decoration-none font-weight-bold ml-1 premium-link pb-px hover-effect"
                                    style="color: var(--sw-accent); border-bottom: 1px solid var(--sw-accent)"
                                >
                                    Đăng nhập ngay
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
    max-width: 580px;
}

.leading-relaxed {
    line-height: 1.6 !important;
}

.hero-text {
    font-family: 'Plus Jakarta Sans', sans-serif !important;
    line-height: 1.06;
    text-shadow: none;
}

.visual-section {
    position: relative;
    background-color: var(--sw-surface) !important;
    background-image:
        linear-gradient(to right, rgba(58, 56, 53, 0.06) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(58, 56, 53, 0.06) 1px, transparent 1px);
    background-size: 40px 40px;
    border-right: 1px solid var(--sw-border);
    color: var(--sw-title);
}

.overlay-gradient-blue,
.geometric-shape {
    display: none;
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
    overflow-y: auto;
}

.register-icon-wrapper {
    width: 64px;
    height: 64px;
    border-radius: 2px;
    background: var(--sw-accent-soft);
    border: 1px solid var(--sw-accent-border);
    display: flex;
    align-items: center;
    justify-content: center;
}

.benefit-item {
    background: #ffffff;
    border: 1px solid var(--sw-border);
    border-radius: 2px;
    padding: 8px 16px;
    width: fit-content;
    transition: all 0.2s ease;
}

.benefit-item:hover {
    transform: translateX(4px);
    border-color: var(--sw-accent);
}

.hover-effect {
    transition: all 0.3s ease;
}

.hover-effect:hover {
    color: var(--sw-accent-hover) !important;
    border-color: var(--sw-accent-hover) !important;
}

.subtle-logo {
    opacity: 1;
    transition: all 0.5s ease;
    mix-blend-mode: darken;
}

.logo-container:hover .subtle-logo {
    opacity: 1;
    filter: brightness(1) contrast(1);
    transform: scale(1.05);
}

.slider-wrapper {
    position: relative;
    height: 300px;
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 30px;
}

.absolute-shoe {
    position: absolute !important;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
}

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
