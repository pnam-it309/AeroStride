<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/authStore';
import { useUIStore } from '@/stores/ui';
import { PATH } from '@/router/routePaths';
import { APP_ROLES, isRoleStaff } from '@/constants/appConstants';
import { dichVuXacThuc } from '@/services/auth/dichVuXacThuc';
import { getBackendErrorMessage } from '@/utils/errorUtils';
import ForgotPasswordModal from '@/components/auth/ForgotPasswordModal.vue';

const router = useRouter();
const authStore = useAuthStore();
const uiStore = useUIStore();
const checkbox = ref(false);
const loading = ref(false);
const errorMessage = ref('');
const showPassword = ref(false);
const capsLockOn = ref(false);
const shakeError = ref(false);
const showForgotModal = ref(false);

const loginForm = ref({
    username: '',
    password: ''
});

const triggerErrorShake = () => {
    shakeError.value = false;
    setTimeout(() => {
        shakeError.value = true;
    }, 10);
    setTimeout(() => {
        shakeError.value = false;
    }, 520);
};

const checkCapsLock = (event) => {
    if (event && typeof event.getModifierState === 'function') {
        capsLockOn.value = event.getModifierState('CapsLock');
    }
};

const handleLogin = async () => {
    if (!loginForm.value.username || !loginForm.value.password) {
        errorMessage.value = 'Vui lòng nhập tên đăng nhập và mật khẩu';
        triggerErrorShake();
        return;
    }

    loading.value = true;
    errorMessage.value = '';

    try {
        const response = await authStore.login({
            ...loginForm.value,
            loginType: 'ADMIN'
        });

        const user = dichVuXacThuc.layUserHienTai();
        if (isRoleStaff(user?.role)) {
            router.push(PATH.BAN_HANG);
        } else {
            router.push(PATH.DASHBOARD);
        }
    } catch (error) {
        errorMessage.value = getBackendErrorMessage(
            error,
            'Đăng nhập thất bại. Vui lòng kiểm tra lại tài khoản hoặc mật khẩu.',
            'AdminLoginForm'
        );
        triggerErrorShake();
    } finally {
        loading.value = false;
    }
};
</script>

<template>
    <v-form @submit.prevent="handleLogin" class="mt-2" :class="{ 'form-shake': shakeError }">
        <v-alert
            v-if="errorMessage"
            type="error"
            variant="tonal"
            class="mb-5 rounded-xl animate-fade-in"
            closable
            @click:close="errorMessage = ''"
        >
            {{ errorMessage }}
        </v-alert>

        <div class="form-container">
            <v-row class="mb-2">
                <v-col cols="12">
                    <div class="input-group">
                        <v-label class="font-weight-black mb-2 text-uppercase text-caption tracking-wider">Tài khoản</v-label>
                        <v-text-field
                            v-model="loginForm.username"
                            variant="outlined"
                            class="premium-input"
                            hide-details
                            color="primary"
                            placeholder="Nhập số điện thoại hoặc email"
                            prepend-inner-icon="mdi-account-circle-outline"
                            autocomplete="username"
                            :disabled="loading"
                        ></v-text-field>
                    </div>
                </v-col>
                <v-col cols="12">
                    <div class="input-group">
                        <div class="d-flex align-center justify-space-between mb-2">
                            <v-label class="font-weight-black text-uppercase text-caption tracking-wider">Mật khẩu</v-label>
                            <span v-if="capsLockOn" class="caps-badge">
                                <v-icon size="13" class="mr-1">mdi-keyboard-caps</v-icon>
                                Caps Lock đang bật
                            </span>
                        </div>
                        <v-text-field
                            v-model="loginForm.password"
                            variant="outlined"
                            class="premium-input"
                            :type="showPassword ? 'text' : 'password'"
                            hide-details
                            color="primary"
                            placeholder="••••••••"
                            prepend-inner-icon="mdi-lock-outline"
                            :append-inner-icon="showPassword ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
                            autocomplete="current-password"
                            :disabled="loading"
                            @click:append-inner="showPassword = !showPassword"
                            @keyup="checkCapsLock"
                            @keydown="checkCapsLock"
                        ></v-text-field>
                    </div>
                </v-col>
                <v-col cols="12" class="py-0 mt-1">
                    <div class="d-flex flex-wrap align-center justify-space-between w-100">
                        <v-checkbox v-model="checkbox" hide-details color="primary" class="tiny-checkbox" :disabled="loading">
                            <template v-slot:label>
                                <span class="text-caption font-weight-bold">Duy trì đăng nhập</span>
                            </template>
                        </v-checkbox>
                        <button
                            type="button"
                            class="text-caption font-weight-bold text-primary bg-transparent border-0 cursor-pointer"
                            @click="showForgotModal = true"
                        >
                            Quên mật khẩu?
                        </button>
                    </div>
                </v-col>
                <v-col cols="12" class="mt-5">
                    <v-btn
                        size="x-large"
                        rounded="xl"
                        color="primary"
                        class="login-btn emerald-gradient-btn shimmer-btn"
                        block
                        type="submit"
                        :loading="loading"
                        :disabled="loading"
                    >
                        <span>Đăng nhập hệ thống</span>
                        <v-icon end icon="mdi-arrow-right" class="ml-2 btn-arrow"></v-icon>
                    </v-btn>
                </v-col>
            </v-row>
        </div>

        <ForgotPasswordModal v-model="showForgotModal" account-type="ADMIN" />
    </v-form>
</template>

<style scoped>
.form-container {
    perspective: 1000px;
}

.input-group {
    transition: transform 0.25s ease;
}

.input-group:focus-within {
    transform: translateY(-2px);
}

.premium-input :deep(.v-field) {
    border-radius: 14px !important;
    background: rgba(248, 250, 252, 0.85) !important;
    transition: all 0.28s cubic-bezier(0.22, 1, 0.36, 1);
    border-color: rgba(15, 23, 42, 0.08) !important;
}

.premium-input :deep(.v-field:hover) {
    background: #ffffff !important;
    box-shadow: 0 6px 16px rgba(15, 23, 42, 0.06);
}

.premium-input :deep(.v-field--focused) {
    background: #ffffff !important;
    box-shadow:
        0 0 0 4px rgba(30, 58, 138, 0.12),
        0 8px 20px rgba(30, 58, 138, 0.12);
}

.caps-badge {
    display: inline-flex;
    align-items: center;
    font-size: 11px;
    font-weight: 700;
    color: #b45309;
    background: #fef3c7;
    padding: 2px 8px;
    border-radius: 999px;
}

.login-btn {
    height: 54px !important;
    font-weight: 900 !important;
    color: white !important;
    letter-spacing: 0.8px !important;
    position: relative;
    overflow: hidden;
    transition:
        transform 0.25s cubic-bezier(0.22, 1, 0.36, 1),
        box-shadow 0.25s ease !important;
}

.login-btn:hover {
    transform: translateY(-2px);
    box-shadow: 0 14px 28px rgba(30, 58, 138, 0.35) !important;
}

.login-btn:hover .btn-arrow {
    transform: translateX(4px);
}

.btn-arrow {
    transition: transform 0.25s ease;
}

.emerald-gradient-btn {
    background: linear-gradient(135deg, #1e3a8a 0%, #2563eb 55%, #0f172a 100%) !important;
    background-size: 200% 200% !important;
    color: white !important;
    animation: gradient-shift 6s ease infinite;
}

.shimmer-btn::after {
    content: '';
    position: absolute;
    top: 0;
    left: -120%;
    width: 60%;
    height: 100%;
    background: linear-gradient(110deg, transparent 20%, rgba(255, 255, 255, 0.32) 50%, transparent 80%);
    transform: skewX(-20deg);
    transition: left 0.65s ease;
    pointer-events: none;
}

.shimmer-btn:hover::after {
    left: 140%;
}

@keyframes gradient-shift {
    0% {
        background-position: 0% 50%;
    }
    50% {
        background-position: 100% 50%;
    }
    100% {
        background-position: 0% 50%;
    }
}

.form-shake {
    animation: error-shake 0.45s cubic-bezier(0.36, 0.07, 0.19, 0.97);
}

@keyframes error-shake {
    10%,
    90% {
        transform: translateX(-2px);
    }
    20%,
    80% {
        transform: translateX(4px);
    }
    30%,
    50%,
    70% {
        transform: translateX(-6px);
    }
    40%,
    60% {
        transform: translateX(6px);
    }
}

.animate-fade-in {
    animation: fadeIn 0.35s ease;
}

@keyframes fadeIn {
    from {
        opacity: 0;
        transform: translateY(-8px);
    }
    to {
        opacity: 1;
        transform: translateY(0);
    }
}

.tiny-checkbox :deep(.v-selection-control) {
    min-height: 30px;
}
</style>
