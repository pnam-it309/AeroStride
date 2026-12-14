<script setup>
import { ref, computed } from 'vue';
import Logo from '@/layouts/full/logo/Logo.vue';
import LoginForm from '@/components/auth/admin/LoginForm.vue';
import { PATH } from '@/router/routePaths';

const cardRef = ref(null);
const tiltX = ref(0);
const tiltY = ref(0);
const spotX = ref(50);
const spotY = ref(50);
const isHoveringVisual = ref(false);

const handleVisualMouseMove = (e) => {
    const el = e.currentTarget;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const x = (e.clientX - rect.left) / rect.width;
    const y = (e.clientY - rect.top) / rect.height;
    spotX.value = Math.round(x * 100);
    spotY.value = Math.round(y * 100);
    tiltX.value = (0.5 - y) * 14;
    tiltY.value = (x - 0.5) * 16;
    isHoveringVisual.value = true;
};

const handleVisualMouseLeave = () => {
    tiltX.value = 0;
    tiltY.value = 0;
    spotX.value = 50;
    spotY.value = 50;
    isHoveringVisual.value = false;
};

const shoeParallaxStyle = computed(() => ({
    transform: `perspective(1000px) rotateX(${tiltX.value.toFixed(2)}deg) rotateY(${tiltY.value.toFixed(2)}deg) scale(${isHoveringVisual.value ? 1.04 : 1})`,
    transition: isHoveringVisual.value ? 'transform 0.12s ease-out' : 'transform 0.6s cubic-bezier(0.22, 1, 0.36, 1)'
}));

const spotlightStyle = computed(() => ({
    '--spot-x': `${spotX.value}%`,
    '--spot-y': `${spotY.value}%`
}));

const particles = Array.from({ length: 14 }, (_, i) => ({
    id: i,
    left: `${(i * 7.3 + 4) % 94}%`,
    size: `${4 + (i % 4) * 3}px`,
    duration: `${8 + (i % 5) * 3}s`,
    delay: `${(i % 6) * -1.8}s`
}));
</script>

<template>
    <div class="auth-wrapper mesh-bg h-100vh overflow-hidden">
        <!-- Animated Grid & Floating Ambient Particles -->
        <div class="auth-grid-overlay"></div>
        <div class="auth-particles" aria-hidden="true">
            <span
                v-for="p in particles"
                :key="p.id"
                class="auth-particle"
                :style="{
                    left: p.left,
                    width: p.size,
                    height: p.size,
                    animationDuration: p.duration,
                    animationDelay: p.delay
                }"
            ></span>
        </div>

        <v-container fluid class="pa-0 h-100">
            <v-row no-gutters class="h-100 align-center justify-center">
                <!-- Main Login Card -->
                <v-col cols="11" sm="10" md="10" lg="10" xl="8" class="position-relative z-index-2">
                    <v-card ref="cardRef" class="glass-container auth-card-enter overflow-hidden elevation-24">
                        <v-row no-gutters>
                            <!-- Visual Branding Side -->
                            <v-col
                                cols="12"
                                lg="7"
                                class="d-none d-lg-flex flex-column align-center justify-center visual-side pa-10 text-center position-relative overflow-hidden"
                                :style="spotlightStyle"
                                @mousemove="handleVisualMouseMove"
                                @mouseleave="handleVisualMouseLeave"
                            >
                                <!-- Interactive Mouse Spotlight -->
                                <div class="visual-spotlight"></div>

                                <!-- Animated Geometric Shapes -->
                                <div class="floating-elements" aria-hidden="true">
                                    <div class="shape s1"></div>
                                    <div class="shape s2"></div>
                                    <div class="shape s3"></div>
                                    <div class="orbit-ring r1"></div>
                                    <div class="orbit-ring r2"></div>
                                </div>

                                <div class="content-up position-relative z-index-2 w-100">
                                    <!-- Live Portal Status Pill -->
                                    <div class="d-flex justify-center mb-5 stagger-1">
                                        <div class="portal-status-pill">
                                            <span class="status-ping-dot"></span>
                                            <span>AEROSTRIDE ADMIN PORTAL • LIVE</span>
                                        </div>
                                    </div>

                                    <div class="mb-4 transform-zoom stagger-2">
                                        <Logo class="mega-logo" />
                                    </div>

                                    <h1 class="text-h3 font-weight-black mb-2 text-white gradient-shimmer-text stagger-2">
                                        SẢI BƯỚC CÙNG AEROSTRIDE
                                    </h1>
                                    <p class="text-body-2 visual-subtitle mb-6 mx-auto stagger-3">
                                        Trung tâm điều hành bán hàng POS, tồn kho thông minh và chăm sóc khách hàng thời gian thực.
                                    </p>

                                    <!-- Interactive 3D Floating Shoe Showcase -->
                                    <div class="shoe-stage position-relative mx-auto stagger-3" :style="shoeParallaxStyle">
                                        <div class="shoe-aura"></div>
                                        <v-img
                                            src="https://images.unsplash.com/photo-1542291026-7eec264c27ff?q=80&w=1200&auto=format&fit=crop"
                                            width="390"
                                            class="mx-auto floating-shoe-3d reflect-shoe"
                                            alt="AeroStride Showcase"
                                        ></v-img>

                                        <!-- Floating Feature Badges -->
                                        <div class="floating-kpi-chip chip-1">
                                            <v-icon size="16" color="#38bdf8" class="mr-1">mdi-point-of-sale</v-icon>
                                            <span>POS Realtime</span>
                                        </div>
                                        <div class="floating-kpi-chip chip-2">
                                            <v-icon size="16" color="#34d399" class="mr-1">mdi-shield-check-outline</v-icon>
                                            <span>Bảo mật JWT</span>
                                        </div>
                                        <div class="floating-kpi-chip chip-3">
                                            <v-icon size="16" color="#c084fc" class="mr-1">mdi-robot-excited-outline</v-icon>
                                            <span>AI Tư vấn 24/7</span>
                                        </div>
                                    </div>
                                </div>
                            </v-col>

                            <!-- Auth Form Side -->
                            <v-col
                                cols="12"
                                lg="5"
                                class="d-flex align-center justify-center bg-white-op-90 pa-sm-10 pa-6 position-relative form-side"
                            >
                                <div class="auth-form-wrap w-100" style="max-width: 400px">
                                    <div class="text-center mb-6 d-lg-none transform-zoom">
                                        <Logo class="mega-logo" />
                                    </div>

                                    <div class="mb-6 stagger-1">
                                        <div class="d-inline-flex align-center gap-2 admin-badge-chip mb-3">
                                            <v-icon size="14" color="primary">mdi-shield-account-outline</v-icon>
                                            <span>Cổng Quản Trị & Nhân Viên</span>
                                        </div>
                                        <h2 class="text-h4 font-weight-black mb-2 text-primary">Chào mừng trở lại</h2>
                                        <p class="text-body-2 text-medium-emphasis mb-3">
                                            Đăng nhập để tiếp tục quản lý đơn hàng, sản phẩm và ca làm việc.
                                        </p>
                                        <div class="d-flex align-center">
                                            <div class="h-line animated-line mr-2"></div>
                                        </div>
                                    </div>

                                    <LoginForm />

                                    <div class="text-center mt-6 pt-4 border-t">
                                        <router-link
                                            :to="PATH.HOME"
                                            class="back-store-link text-caption font-weight-bold text-decoration-none"
                                        >
                                            <v-icon size="15" class="mr-1">mdi-arrow-left</v-icon>
                                            Quay về trang cửa hàng AeroStride
                                        </router-link>
                                    </div>
                                </div>
                            </v-col>
                        </v-row>
                    </v-card>
                </v-col>
            </v-row>
        </v-container>

        <!-- Dynamic Animated Background Orbs -->
        <div class="orb o1"></div>
        <div class="orb o2"></div>
        <div class="orb o3"></div>
    </div>
</template>

<style scoped lang="scss">
@use '@/scss/pages/_auth-layout.scss' as *;
</style>
