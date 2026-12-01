<script setup>
import { ref, onMounted, onUnmounted } from 'vue';

const messages = [
    { text: 'Miễn phí Giao hàng & Đổi trả trong 30 ngày', linkText: 'Xem chính sách', link: '/help' },
    { text: 'Giảm thêm ưu đãi cho thành viên AeroStride', linkText: 'Săn voucher', link: '/vouchers' },
    { text: 'Khám phá bộ sưu tập giày thể thao mới nhất', linkText: 'Mua ngay', link: '/shoes' }
];

const currentIndex = ref(0);
let interval = null;

onMounted(() => {
    interval = setInterval(() => {
        currentIndex.value = (currentIndex.value + 1) % messages.length;
    }, 5000);
});

onUnmounted(() => {
    if (interval) clearInterval(interval);
});
</script>

<template>
    <div class="promotion-bar-wrapper bg-grey-lighten-4">
        <transition name="fade-slide" mode="out-in">
            <div :key="currentIndex" class="promo-content py-2 text-center">
                <span class="promo-text">{{ messages[currentIndex].text }}</span>
                <router-link :to="messages[currentIndex].link" class="promo-link ml-2">{{ messages[currentIndex].linkText }}</router-link>
                <router-link to="/vouchers" class="promo-details ml-4">Kho ưu đãi</router-link>
            </div>
        </transition>
    </div>
</template>

<style scoped lang="scss">
.promotion-bar-wrapper {
    width: 100%;
    border-bottom: 1px solid #e5e5e5;
    position: relative;
    overflow: hidden;
    min-height: 44px;
    display: flex;
    align-items: center;
    justify-content: center;
}

.promo-content {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 100%;
}

.promo-text {
    font-size: 0.85rem;
    font-weight: 700;
    color: #3a3835;
}

.promo-link,
.promo-details {
    font-size: 0.85rem;
    font-weight: 800;
    color: #4a7c59;
    text-decoration: underline;
    &:hover {
        opacity: 0.8;
    }
}

.promo-details {
    text-decoration: none;
    border-bottom: 1px solid #4a7c59;
    padding-bottom: 1px;
}

/* Slide Transition */
.fade-slide-enter-active,
.fade-slide-leave-active {
    transition: all 0.5s ease;
}
.fade-slide-enter-from {
    opacity: 0;
    transform: translateY(10px);
}
.fade-slide-leave-to {
    opacity: 0;
    transform: translateY(-10px);
}
</style>
