<script setup>
import { ref, computed, watch, onUnmounted } from 'vue';
import api from '@/services/apiService';
import { getBackendErrorMessage } from '@/utils/errorUtils';

const props = defineProps({
    modelValue: { type: Boolean, default: false },
    accountType: { type: String, default: 'CUSTOMER' } // 'CUSTOMER' | 'ADMIN'
});

const emit = defineEmits(['update:modelValue', 'success']);

const isOpen = computed({
    get: () => props.modelValue,
    set: (v) => emit('update:modelValue', v)
});

const step = ref(1); // 1: Email, 2: OTP, 3: New Password
const email = ref('');
const otpCode = ref('');
const newPassword = ref('');
const confirmPassword = ref('');
const showPassword = ref(false);
const loading = ref(false);
const errorMsg = ref('');
const successMsg = ref('');
const cooldown = ref(0);
let timer = null;

const startCooldown = (seconds = 60) => {
    cooldown.value = seconds;
    if (timer) clearInterval(timer);
    timer = setInterval(() => {
        if (cooldown.value <= 1) {
            cooldown.value = 0;
            clearInterval(timer);
            timer = null;
        } else {
            cooldown.value -= 1;
        }
    }, 1000);
};

watch(isOpen, (val) => {
    if (val) {
        step.value = 1;
        errorMsg.value = '';
        successMsg.value = '';
        otpCode.value = '';
        newPassword.value = '';
        confirmPassword.value = '';
    }
});

onUnmounted(() => {
    if (timer) clearInterval(timer);
});

const isValidEmail = (val) => {
    const trimmed = String(val || '').trim();
    if (!trimmed || trimmed.length > 254 || /\s/.test(trimmed)) return false;
    const at = trimmed.indexOf('@');
    const dot = trimmed.lastIndexOf('.');
    return at > 0 && trimmed.indexOf('@', at + 1) === -1 && dot > at + 1 && dot < trimmed.length - 1;
};

const requestOtp = async () => {
    errorMsg.value = '';
    successMsg.value = '';
    if (!isValidEmail(email.value)) {
        errorMsg.value = 'Vui lòng nhập địa chỉ email hợp lệ.';
        return;
    }
    loading.value = true;
    try {
        const res = await api.post('/auth/forgot-password', {
            email: email.value.trim(),
            accountType: props.accountType
        });
        successMsg.value = res.data?.message || 'Mã OTP đã được gửi tới email của bạn.';
        step.value = 2;
        startCooldown(60);
    } catch (err) {
        errorMsg.value = getBackendErrorMessage(err, 'Không thể gửi mã OTP. Vui lòng kiểm tra lại email.');
    } finally {
        loading.value = false;
    }
};

const verifyOtp = async () => {
    errorMsg.value = '';
    if (!otpCode.value.trim() || otpCode.value.trim().length !== 6) {
        errorMsg.value = 'Vui lòng nhập đúng mã OTP gồm 6 chữ số.';
        return;
    }
    loading.value = true;
    try {
        await api.post('/auth/verify-otp', {
            email: email.value.trim(),
            accountType: props.accountType,
            otpCode: otpCode.value.trim()
        });
        successMsg.value = 'Xác thực OTP thành công. Hãy nhập mật khẩu mới.';
        step.value = 3;
    } catch (err) {
        errorMsg.value = getBackendErrorMessage(err, 'Mã OTP không chính xác hoặc đã hết hạn.');
    } finally {
        loading.value = false;
    }
};

const submitNewPassword = async () => {
    errorMsg.value = '';
    if (newPassword.value.trim().length < 6) {
        errorMsg.value = 'Mật khẩu mới phải có ít nhất 6 ký tự.';
        return;
    }
    if (newPassword.value !== confirmPassword.value) {
        errorMsg.value = 'Mật khẩu xác nhận không khớp.';
        return;
    }
    loading.value = true;
    try {
        const res = await api.post('/auth/reset-password', {
            email: email.value.trim(),
            accountType: props.accountType,
            otpCode: otpCode.value.trim(),
            newPassword: newPassword.value.trim()
        });
        successMsg.value = res.data?.message || 'Đặt lại mật khẩu thành công!';
        emit('success', email.value.trim());
        setTimeout(() => {
            isOpen.value = false;
        }, 1200);
    } catch (err) {
        errorMsg.value = getBackendErrorMessage(err, 'Không thể đặt lại mật khẩu. Vui lòng thử lại.');
    } finally {
        loading.value = false;
    }
};
</script>

<template>
    <v-dialog v-model="isOpen" max-width="460">
        <v-card class="rounded-xl pa-6">
            <div class="d-flex align-center justify-space-between mb-4">
                <div>
                    <div class="text-overline text-primary font-weight-bold" style="line-height: 1.2">
                        {{ accountType === 'ADMIN' ? 'Tài khoản Quản trị / Nhân viên' : 'Tài khoản Khách hàng' }}
                    </div>
                    <h3 class="text-h6 font-weight-bold">Khôi phục mật khẩu</h3>
                </div>
                <v-btn icon="mdi-close" variant="text" size="small" @click="isOpen = false" />
            </div>

            <v-alert
                v-if="errorMsg"
                type="error"
                variant="tonal"
                density="compact"
                class="mb-4 rounded-lg"
                closable
                @click:close="errorMsg = ''"
            >
                {{ errorMsg }}
            </v-alert>
            <v-alert v-if="successMsg" type="success" variant="tonal" density="compact" class="mb-4 rounded-lg">
                {{ successMsg }}
            </v-alert>

            <!-- Step 1: Enter Email -->
            <div v-if="step === 1">
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Nhập địa chỉ email đã đăng ký, chúng tôi sẽ gửi mã xác thực OTP gồm 6 chữ số.
                </p>
                <v-text-field
                    v-model="email"
                    label="Địa chỉ Email"
                    type="email"
                    variant="outlined"
                    prepend-inner-icon="mdi-email-outline"
                    placeholder="example@email.com"
                    :disabled="loading"
                    @keyup.enter="requestOtp"
                />
                <v-btn block color="primary" size="large" class="mt-2 font-weight-bold text-none" :loading="loading" @click="requestOtp">
                    Gửi mã OTP
                </v-btn>
            </div>

            <!-- Step 2: Enter OTP -->
            <div v-else-if="step === 2">
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Nhập mã OTP 6 chữ số đã gửi đến <strong>{{ email }}</strong>.
                </p>
                <v-text-field
                    v-model="otpCode"
                    label="Mã OTP (6 chữ số)"
                    variant="outlined"
                    maxlength="6"
                    prepend-inner-icon="mdi-shield-key-outline"
                    placeholder="000000"
                    :disabled="loading"
                    @keyup.enter="verifyOtp"
                />
                <div class="d-flex justify-space-between align-center mb-3">
                    <v-btn variant="text" size="small" class="text-none" @click="step = 1">Đổi email</v-btn>
                    <v-btn
                        variant="text"
                        size="small"
                        color="primary"
                        class="text-none"
                        :disabled="cooldown > 0 || loading"
                        @click="requestOtp"
                    >
                        {{ cooldown > 0 ? `Gửi lại (${cooldown}s)` : 'Gửi lại mã OTP' }}
                    </v-btn>
                </div>
                <v-btn block color="primary" size="large" class="font-weight-bold text-none" :loading="loading" @click="verifyOtp">
                    Xác thực OTP
                </v-btn>
            </div>

            <!-- Step 3: Set New Password -->
            <div v-else>
                <p class="text-body-2 text-medium-emphasis mb-4">
                    Nhập mật khẩu mới cho tài khoản <strong>{{ email }}</strong>.
                </p>
                <v-text-field
                    v-model="newPassword"
                    label="Mật khẩu mới"
                    :type="showPassword ? 'text' : 'password'"
                    variant="outlined"
                    prepend-inner-icon="mdi-lock-outline"
                    :append-inner-icon="showPassword ? 'mdi-eye-off-outline' : 'mdi-eye-outline'"
                    :disabled="loading"
                    @click:append-inner="showPassword = !showPassword"
                />
                <v-text-field
                    v-model="confirmPassword"
                    label="Xác nhận mật khẩu mới"
                    :type="showPassword ? 'text' : 'password'"
                    variant="outlined"
                    prepend-inner-icon="mdi-lock-check-outline"
                    :disabled="loading"
                    @keyup.enter="submitNewPassword"
                />
                <v-btn
                    block
                    color="primary"
                    size="large"
                    class="mt-2 font-weight-bold text-none"
                    :loading="loading"
                    @click="submitNewPassword"
                >
                    Đặt lại mật khẩu
                </v-btn>
            </div>
        </v-card>
    </v-dialog>
</template>
