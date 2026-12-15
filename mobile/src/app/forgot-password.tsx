/**
 * Forgot Password Screen - 3-step OTP password reset flow
 * Connects to BE PasswordResetService (/auth/forgot-password, /auth/verify-otp, /auth/reset-password)
 */

import React, { useState } from 'react';
import {
  StyleSheet,
  View,
  Text,
  TextInput,
  Pressable,
  KeyboardAvoidingView,
  Platform,
  ScrollView,
} from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { LinearGradient } from 'expo-linear-gradient';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { authService } from '@/services/authService';
import { getApiErrorMessage } from '@/services/apiClient';

type Step = 'EMAIL' | 'OTP' | 'RESET';

export default function ForgotPasswordScreen() {
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [step, setStep] = useState<Step>('EMAIL');
  const [email, setEmail] = useState('');
  const [otpCode, setOtpCode] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleRequestOtp = async () => {
    const trimmed = email.trim();
    if (!trimmed || !trimmed.includes('@')) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: t('forgotPasswordScreen.errInvalidEmail'),
      });
      return;
    }

    setLoading(true);
    try {
      await authService.forgotPassword(trimmed);
      showToast({
        type: 'success',
        title: t('common.successTitle'),
        message: t('forgotPasswordScreen.otpSentMsg'),
      });
      setStep('OTP');
    } catch (error: any) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(error),
      });
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async () => {
    const code = otpCode.trim();
    if (code.length !== 6) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: t('forgotPasswordScreen.errInvalidOtp'),
      });
      return;
    }

    setLoading(true);
    try {
      await authService.verifyOtp(email.trim(), code);
      showToast({
        type: 'success',
        title: t('common.successTitle'),
        message: t('forgotPasswordScreen.otpVerifiedMsg'),
      });
      setStep('RESET');
    } catch (error: any) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(error),
      });
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async () => {
    if (newPassword.trim().length < 6) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: t('forgotPasswordScreen.errPasswordShort'),
      });
      return;
    }
    if (newPassword.trim() !== confirmPassword.trim()) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: t('forgotPasswordScreen.errPasswordMismatch'),
      });
      return;
    }

    setLoading(true);
    try {
      await authService.resetPassword(email.trim(), otpCode.trim(), newPassword.trim());
      showToast({
        type: 'success',
        title: t('common.successTitle'),
        message: t('forgotPasswordScreen.resetSuccessMsg'),
      });
      router.replace('/login');
    } catch (error: any) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(error),
      });
    } finally {
      setLoading(false);
    }
  };

  const subtitle =
    step === 'EMAIL'
      ? t('forgotPasswordScreen.subtitleEmail')
      : step === 'OTP'
      ? t('forgotPasswordScreen.subtitleOtp', { email: email.trim() })
      : t('forgotPasswordScreen.subtitleReset');

  return (
    <LinearGradient colors={['#0B1120', '#152238', '#0B1120']} style={styles.gradient}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={styles.keyboardView}
      >
        <ScrollView
          contentContainerStyle={[
            styles.scrollContent,
            {
              paddingTop: insets.top + Spacing.four,
              paddingBottom: Math.max(insets.bottom, 16) + Spacing.four,
            },
          ]}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          <Pressable
            style={styles.closeButton}
            onPress={() => router.back()}
            hitSlop={16}
          >
            <Ionicons name="arrow-back" size={22} color="#94A3B8" />
          </Pressable>

          <View style={styles.brandSection}>
            <View style={styles.iconCircle}>
              <Ionicons name="key-outline" size={30} color="#3B82F6" />
            </View>
            <Text style={styles.title}>{t('forgotPasswordScreen.title')}</Text>
            <Text style={styles.subtitle}>{subtitle}</Text>
          </View>

          <View style={styles.form}>
            {step === 'EMAIL' && (
              <>
                <View style={styles.inputGroup}>
                  <Text style={styles.label}>{t('forgotPasswordScreen.emailLabel')}</Text>
                  <View style={styles.inputContainer}>
                    <Ionicons name="mail-outline" size={18} color="#64748B" />
                    <TextInput
                      style={styles.input}
                      placeholder={t('forgotPasswordScreen.emailPlaceholder')}
                      placeholderTextColor="#475569"
                      value={email}
                      onChangeText={setEmail}
                      autoCapitalize="none"
                      keyboardType="email-address"
                    />
                  </View>
                </View>

                <Pressable
                  style={({ pressed }) => [styles.submitBtn, { opacity: loading || pressed ? 0.8 : 1 }]}
                  onPress={() => void handleRequestOtp()}
                  disabled={loading}
                >
                  <LinearGradient
                    colors={[Brand.primary, Brand.primaryDark]}
                    style={styles.submitGradient}
                    start={{ x: 0, y: 0 }}
                    end={{ x: 1, y: 0 }}
                  >
                    <Text style={styles.submitText}>
                      {loading ? t('common.processing') : t('forgotPasswordScreen.sendOtpBtn')}
                    </Text>
                  </LinearGradient>
                </Pressable>
              </>
            )}

            {step === 'OTP' && (
              <>
                <View style={styles.inputGroup}>
                  <Text style={styles.label}>{t('forgotPasswordScreen.otpLabel')}</Text>
                  <View style={styles.inputContainer}>
                    <Ionicons name="shield-checkmark-outline" size={18} color="#64748B" />
                    <TextInput
                      style={styles.input}
                      placeholder={t('forgotPasswordScreen.otpPlaceholder')}
                      placeholderTextColor="#475569"
                      value={otpCode}
                      onChangeText={setOtpCode}
                      keyboardType="number-pad"
                      maxLength={6}
                    />
                  </View>
                </View>

                <Pressable
                  style={({ pressed }) => [styles.submitBtn, { opacity: loading || pressed ? 0.8 : 1 }]}
                  onPress={() => void handleVerifyOtp()}
                  disabled={loading}
                >
                  <LinearGradient
                    colors={[Brand.primary, Brand.primaryDark]}
                    style={styles.submitGradient}
                    start={{ x: 0, y: 0 }}
                    end={{ x: 1, y: 0 }}
                  >
                    <Text style={styles.submitText}>
                      {loading ? t('common.processing') : t('forgotPasswordScreen.verifyOtpBtn')}
                    </Text>
                  </LinearGradient>
                </Pressable>

                <Pressable
                  style={styles.secondaryAction}
                  onPress={() => void handleRequestOtp()}
                  disabled={loading}
                >
                  <Text style={styles.secondaryActionText}>{t('forgotPasswordScreen.resendOtp')}</Text>
                </Pressable>
              </>
            )}

            {step === 'RESET' && (
              <>
                <View style={styles.inputGroup}>
                  <Text style={styles.label}>{t('forgotPasswordScreen.newPasswordLabel')}</Text>
                  <View style={styles.inputContainer}>
                    <Ionicons name="lock-closed-outline" size={18} color="#64748B" />
                    <TextInput
                      style={styles.input}
                      placeholder={t('forgotPasswordScreen.newPasswordPlaceholder')}
                      placeholderTextColor="#475569"
                      value={newPassword}
                      onChangeText={setNewPassword}
                      secureTextEntry={!showPassword}
                    />
                    <Pressable onPress={() => setShowPassword(!showPassword)} hitSlop={8}>
                      <Ionicons
                        name={showPassword ? 'eye-off-outline' : 'eye-outline'}
                        size={18}
                        color="#64748B"
                      />
                    </Pressable>
                  </View>
                </View>

                <View style={styles.inputGroup}>
                  <Text style={styles.label}>{t('forgotPasswordScreen.confirmPasswordLabel')}</Text>
                  <View style={styles.inputContainer}>
                    <Ionicons name="lock-closed-outline" size={18} color="#64748B" />
                    <TextInput
                      style={styles.input}
                      placeholder={t('forgotPasswordScreen.confirmPasswordPlaceholder')}
                      placeholderTextColor="#475569"
                      value={confirmPassword}
                      onChangeText={setConfirmPassword}
                      secureTextEntry={!showPassword}
                    />
                  </View>
                </View>

                <Pressable
                  style={({ pressed }) => [styles.submitBtn, { opacity: loading || pressed ? 0.8 : 1 }]}
                  onPress={() => void handleResetPassword()}
                  disabled={loading}
                >
                  <LinearGradient
                    colors={[Brand.primary, Brand.primaryDark]}
                    style={styles.submitGradient}
                    start={{ x: 0, y: 0 }}
                    end={{ x: 1, y: 0 }}
                  >
                    <Text style={styles.submitText}>
                      {loading ? t('common.processing') : t('forgotPasswordScreen.resetBtn')}
                    </Text>
                  </LinearGradient>
                </Pressable>
              </>
            )}
          </View>

          <Pressable
            style={styles.backToLoginBtn}
            onPress={() => router.back()}
          >
            <Text style={styles.backToLoginText}>{t('forgotPasswordScreen.backToLogin')}</Text>
          </Pressable>
        </ScrollView>
      </KeyboardAvoidingView>
    </LinearGradient>
  );
}

const styles = StyleSheet.create({
  gradient: { flex: 1 },
  keyboardView: { flex: 1 },
  scrollContent: {
    flexGrow: 1,
    paddingHorizontal: Spacing.four,
    justifyContent: 'center',
  },
  closeButton: {
    position: 'absolute',
    top: Spacing.four,
    left: Spacing.three,
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.06)',
    justifyContent: 'center',
    alignItems: 'center',
  },
  brandSection: {
    alignItems: 'center',
    marginBottom: Spacing.five,
    gap: Spacing.two,
  },
  iconCircle: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: 'rgba(59, 130, 246, 0.14)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: Spacing.one,
  },
  title: {
    color: '#F8FAFC',
    fontSize: FontSizes['2xl'],
    fontWeight: FontWeights.bold,
    textAlign: 'center',
  },
  subtitle: {
    color: '#94A3B8',
    fontSize: FontSizes.sm,
    textAlign: 'center',
    paddingHorizontal: Spacing.three,
    lineHeight: 20,
  },
  form: {
    gap: Spacing.three,
  },
  inputGroup: {
    gap: Spacing.one + 2,
  },
  label: {
    color: '#CBD5E1',
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
  },
  inputContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderRadius: BorderRadius.md,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.12)',
    paddingHorizontal: Spacing.three,
    gap: Spacing.two,
  },
  input: {
    flex: 1,
    color: '#F8FAFC',
    fontSize: FontSizes.base,
    paddingVertical: Spacing.three,
  },
  submitBtn: {
    borderRadius: BorderRadius.md,
    overflow: 'hidden',
    marginTop: Spacing.one,
  },
  submitGradient: {
    paddingVertical: Spacing.three + 2,
    alignItems: 'center',
    justifyContent: 'center',
  },
  submitText: {
    color: '#FFFFFF',
    fontSize: FontSizes.base,
    fontWeight: FontWeights.bold,
  },
  secondaryAction: {
    alignItems: 'center',
    paddingVertical: Spacing.two,
  },
  secondaryActionText: {
    color: '#60A5FA',
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.semibold,
  },
  backToLoginBtn: {
    marginTop: Spacing.five,
    alignItems: 'center',
    paddingVertical: Spacing.two,
  },
  backToLoginText: {
    color: '#94A3B8',
    fontSize: FontSizes.sm,
  },
});
