/**
 * Register Screen - new customer sign up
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
import { Ionicons } from '@expo/vector-icons';
import Animated, { FadeInDown } from 'react-native-reanimated';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { getApiErrorMessage } from '@/services/apiClient';

interface FieldConfig {
  key: 'ten' | 'tenTaiKhoan' | 'email' | 'sdt' | 'matKhau' | 'xacNhan';
  labelKey:
    | 'auth.fullName'
    | 'auth.accountName'
    | 'auth.email'
    | 'auth.phone'
    | 'auth.password'
    | 'auth.confirmPassword';
  placeholder: string;
  icon: keyof typeof Ionicons.glyphMap;
  keyboardType?: 'default' | 'email-address' | 'phone-pad';
  secure?: boolean;
}

const FIELDS: FieldConfig[] = [
  { key: 'ten', labelKey: 'auth.fullName', placeholder: 'Nguyen Van A', icon: 'person-outline' },
  { key: 'tenTaiKhoan', labelKey: 'auth.accountName', placeholder: '>= 4 chars', icon: 'at-outline' },
  { key: 'email', labelKey: 'auth.email', placeholder: 'email@aerostride.me', icon: 'mail-outline', keyboardType: 'email-address' },
  { key: 'sdt', labelKey: 'auth.phone', placeholder: '0901234567', icon: 'call-outline', keyboardType: 'phone-pad' },
  { key: 'matKhau', labelKey: 'auth.password', placeholder: '>= 6 chars', icon: 'lock-closed-outline', secure: true },
  { key: 'xacNhan', labelKey: 'auth.confirmPassword', placeholder: '******', icon: 'lock-closed-outline', secure: true },
];

export default function RegisterScreen() {
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { register } = useAuth();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [form, setForm] = useState({
    ten: '',
    tenTaiKhoan: '',
    email: '',
    sdt: '',
    matKhau: '',
    xacNhan: '',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);

  const setField = (key: FieldConfig['key'], value: string) =>
    setForm((prev) => ({ ...prev, [key]: value }));

  const handleSocialLogin = (provider: 'GOOGLE' | 'FACEBOOK') => {
    showToast({
      type: 'warning',
      title: t('auth.socialUnavailableTitle'),
      message: t('auth.socialUnavailableMessage', {
        provider: provider === 'GOOGLE' ? 'Google' : 'Facebook',
      }),
      duration: 4000,
    });
  };

  const handleRegister = async () => {
    if (!form.ten.trim() || !form.tenTaiKhoan.trim() || !form.email.trim() || !form.sdt.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('auth.missingCredentials') });
      return;
    }
    if (form.tenTaiKhoan.trim().length < 4) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('auth.accountName') });
      return;
    }
    if (form.matKhau.length < 6) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('auth.password') });
      return;
    }
    if (form.matKhau !== form.xacNhan) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('auth.confirmPassword') });
      return;
    }

    setLoading(true);
    try {
      await register({
        ten: form.ten.trim(),
        tenTaiKhoan: form.tenTaiKhoan.trim(),
        email: form.email.trim(),
        sdt: form.sdt.trim(),
        matKhau: form.matKhau,
      });
      router.back();
    } catch (error: any) {
      const message = getApiErrorMessage(error, t('auth.registerFailedTitle'));
      showToast({ type: 'error', title: t('auth.registerFailedTitle'), message });
    } finally {
      setLoading(false);
    }
  };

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
              paddingBottom: Math.max(insets.bottom, Platform.OS === 'android' ? 14 : 8) + Spacing.four,
            },
          ]}
          keyboardShouldPersistTaps="handled"
          showsVerticalScrollIndicator={false}
        >
          <Pressable style={styles.closeButton} onPress={() => router.back()} hitSlop={16}>
            <Ionicons name="arrow-back" size={24} color="#94A3B8" />
          </Pressable>

          <Animated.View entering={FadeInDown.duration(500)} style={styles.brandSection}>
            <Ionicons name="footsteps-outline" size={40} color="#3B82F6" />
            <Text style={styles.brandName}>{t('auth.registerTitle')}</Text>
            <Text style={styles.brandTagline}>{t('auth.registerSubtitle')}</Text>
          </Animated.View>

          <Animated.View entering={FadeInDown.delay(150).duration(500)} style={styles.form}>
            {FIELDS.map((field) => (
              <View key={field.key} style={styles.inputGroup}>
                <Text style={styles.label}>{t(field.labelKey)}</Text>
                <View style={styles.inputContainer}>
                  <Ionicons name={field.icon} size={18} color="#64748B" />
                  <TextInput
                    style={styles.input}
                    placeholder={field.placeholder}
                    placeholderTextColor="#475569"
                    value={form[field.key]}
                    onChangeText={(txt) => setField(field.key, txt)}
                    autoCapitalize={field.key === 'ten' ? 'words' : 'none'}
                    autoCorrect={false}
                    keyboardType={field.keyboardType ?? 'default'}
                    secureTextEntry={field.secure && !showPassword}
                  />
                  {field.secure && (
                    <Pressable onPress={() => setShowPassword((s) => !s)} hitSlop={8}>
                      <Ionicons
                        name={showPassword ? 'eye-off-outline' : 'eye-outline'}
                        size={18}
                        color="#64748B"
                      />
                    </Pressable>
                  )}
                </View>
              </View>
            ))}

            <Pressable
              style={({ pressed }) => [styles.registerBtn, { opacity: loading || pressed ? 0.8 : 1 }]}
              onPress={handleRegister}
              disabled={loading}
            >
              <LinearGradient
                colors={[Brand.primary, Brand.primaryDark]}
                style={styles.registerGradient}
                start={{ x: 0, y: 0 }}
                end={{ x: 1, y: 0 }}
              >
                {loading ? (
                  <Text style={styles.registerText}>{t('common.processing')}</Text>
                ) : (
                  <>
                    <Text style={styles.registerText}>{t('auth.register')}</Text>
                    <Ionicons name="arrow-forward" size={18} color="#FFFFFF" />
                  </>
                )}
              </LinearGradient>
            </Pressable>

            <View style={styles.socialDivider}>
              <View style={styles.dividerLine} />
              <Text style={styles.dividerText}>{t('auth.orRegisterWith')}</Text>
              <View style={styles.dividerLine} />
            </View>

            <View style={styles.socialRow}>
              <Pressable
                style={({ pressed }) => [
                  styles.socialBtn,
                  styles.googleBtn,
                  { opacity: pressed ? 0.75 : 0.6 },
                ]}
                onPress={() => handleSocialLogin('GOOGLE')}
                disabled={loading}
              >
                <Ionicons name="logo-google" size={20} color="#EA4335" />
                <Text style={styles.socialBtnText}>Google</Text>
              </Pressable>

              <Pressable
                style={({ pressed }) => [
                  styles.socialBtn,
                  styles.facebookBtn,
                  { opacity: pressed ? 0.75 : 0.6 },
                ]}
                onPress={() => handleSocialLogin('FACEBOOK')}
                disabled={loading}
              >
                <Ionicons name="logo-facebook" size={20} color="#1877F2" />
                <Text style={styles.socialBtnText}>Facebook</Text>
              </Pressable>
            </View>
          </Animated.View>

          <Animated.View entering={FadeInDown.delay(300).duration(500)} style={styles.loginRow}>
            <Text style={styles.loginHint}>{t('auth.haveAccount')}</Text>
            <Pressable onPress={() => router.back()} hitSlop={8}>
              <Text style={styles.loginLink}>{t('auth.login')}</Text>
            </Pressable>
          </Animated.View>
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
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.06)',
    justifyContent: 'center',
    alignItems: 'center',
    alignSelf: 'flex-end',
    marginBottom: Spacing.two,
  },
  brandSection: {
    alignItems: 'center',
    marginBottom: Spacing.four,
    gap: Spacing.one,
  },
  brandName: {
    color: '#FFFFFF',
    fontSize: FontSizes['2xl'],
    fontWeight: FontWeights.extrabold,
    letterSpacing: -0.5,
  },
  brandTagline: {
    color: '#64748B',
    fontSize: FontSizes.sm,
  },
  form: {
    gap: Spacing.two + 2,
  },
  inputGroup: {
    gap: Spacing.one,
  },
  label: {
    color: '#94A3B8',
    fontSize: FontSizes.xs + 1,
    fontWeight: FontWeights.medium,
    paddingLeft: Spacing.one,
  },
  inputContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(255,255,255,0.06)',
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.08)',
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two + 4,
    gap: Spacing.two,
  },
  input: {
    flex: 1,
    color: '#F1F5F9',
    fontSize: FontSizes.base,
  },
  registerBtn: {
    borderRadius: BorderRadius.lg,
    overflow: 'hidden',
    marginTop: Spacing.two,
  },
  registerGradient: {
    flexDirection: 'row',
    paddingVertical: Spacing.three,
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.two,
  },
  registerText: {
    color: '#FFFFFF',
    fontSize: FontSizes.md,
    fontWeight: FontWeights.bold,
  },
  socialDivider: {
    flexDirection: 'row',
    alignItems: 'center',
    marginVertical: Spacing.two,
    gap: Spacing.three,
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: 'rgba(255,255,255,0.1)',
  },
  dividerText: {
    color: '#94A3B8',
    fontSize: FontSizes.xs,
    textTransform: 'uppercase',
    letterSpacing: 0.8,
  },
  socialRow: {
    flexDirection: 'row',
    gap: Spacing.three,
  },
  socialBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: Spacing.two,
    paddingVertical: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    backgroundColor: 'rgba(255,255,255,0.05)',
  },
  googleBtn: {
    borderColor: 'rgba(234, 67, 53, 0.3)',
    backgroundColor: 'rgba(234, 67, 53, 0.06)',
  },
  facebookBtn: {
    borderColor: 'rgba(24, 119, 242, 0.3)',
    backgroundColor: 'rgba(24, 119, 242, 0.06)',
  },
  socialBtnText: {
    color: '#FFFFFF',
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.semibold,
  },
  loginRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.one + 2,
    marginTop: Spacing.four,
  },
  loginHint: { color: '#64748B', fontSize: FontSizes.sm },
  loginLink: {
    color: Brand.primaryLight,
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.bold,
  },
});
