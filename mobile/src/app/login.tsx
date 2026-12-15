/**
 * Login Screen - Premium dark UI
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

export default function LoginScreen() {
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { login } = useAuth();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleLogin = async () => {
    if (!username.trim() || !password.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('auth.missingCredentials') });
      return;
    }

    setLoading(true);
    try {
      await login({
        username: username.trim(),
        password: password.trim(),
        loginType: 'CLIENT',
      });
      router.back();
    } catch (error: any) {
      const message = getApiErrorMessage(error, t('auth.loginFailedDefault'));
      showToast({ type: 'error', title: t('auth.loginFailedTitle'), message });
    } finally {
      setLoading(false);
    }
  };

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
          {/* Close button */}
          <Pressable
            style={styles.closeButton}
            onPress={() => router.back()}
            hitSlop={16}
          >
            <Ionicons name="close" size={24} color="#94A3B8" />
          </Pressable>

          {/* Brand */}
          <Animated.View entering={FadeInDown.duration(500)} style={styles.brandSection}>
            <Ionicons name="footsteps-outline" size={44} color="#3B82F6" />
            <Text style={styles.brandName}>{t('common.appName')}</Text>
            <Text style={styles.brandTagline}>{t('auth.loginSubtitle')}</Text>
          </Animated.View>

          {/* Form */}
          <Animated.View entering={FadeInDown.delay(200).duration(500)} style={styles.form}>
            <View style={styles.inputGroup}>
              <Text style={styles.label}>{t('auth.username')}</Text>
              <View style={styles.inputContainer}>
                <Ionicons name="person-outline" size={18} color="#64748B" />
                <TextInput
                  style={styles.input}
                  placeholder={t('auth.username')}
                  placeholderTextColor="#475569"
                  value={username}
                  onChangeText={setUsername}
                  autoCapitalize="none"
                  autoCorrect={false}
                />
              </View>
            </View>

            <View style={styles.inputGroup}>
              <Text style={styles.label}>{t('auth.password')}</Text>
              <View style={styles.inputContainer}>
                <Ionicons name="lock-closed-outline" size={18} color="#64748B" />
                <TextInput
                  style={styles.input}
                  placeholder={t('auth.password')}
                  placeholderTextColor="#475569"
                  value={password}
                  onChangeText={setPassword}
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

            <Pressable
              style={styles.forgotLinkWrap}
              onPress={() => router.push('/forgot-password' as any)}
              hitSlop={8}
            >
              <Text style={styles.forgotLinkText}>{t('auth.forgotPassword')}</Text>
            </Pressable>

            <Pressable
              style={({ pressed }) => [
                styles.loginBtn,
                { opacity: loading || pressed ? 0.8 : 1 },
              ]}
              onPress={handleLogin}
              disabled={loading}
            >
              <LinearGradient
                colors={[Brand.primary, Brand.primaryDark]}
                style={styles.loginGradient}
                start={{ x: 0, y: 0 }}
                end={{ x: 1, y: 0 }}
              >
                {loading ? (
                  <Text style={styles.loginText}>{t('common.processing')}</Text>
                ) : (
                  <>
                    <Text style={styles.loginText}>{t('auth.login')}</Text>
                    <Ionicons name="arrow-forward" size={18} color="#FFFFFF" />
                  </>
                )}
              </LinearGradient>
            </Pressable>

            {/* Social Divider */}
            <View style={styles.socialDivider}>
              <View style={styles.dividerLine} />
              <Text style={styles.dividerText}>{t('auth.orLoginWith')}</Text>
              <View style={styles.dividerLine} />
            </View>

            {/* Social Buttons with Official Colors */}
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

          {/* Register link */}
          <Animated.View entering={FadeInDown.delay(300).duration(500)} style={styles.registerRow}>
            <Text style={styles.registerHint}>{t('auth.noAccount')}</Text>
            <Pressable onPress={() => router.push('/register' as any)} hitSlop={8}>
              <Text style={styles.registerLink}>{t('auth.registerNow')}</Text>
            </Pressable>
          </Animated.View>

          {/* Skip */}
          <Animated.View entering={FadeInDown.delay(400).duration(500)}>
            <Pressable
              style={({ pressed }) => [styles.skipButton, { opacity: pressed ? 0.6 : 1 }]}
              onPress={() => router.back()}
            >
              <Text style={styles.skipText}>{t('auth.skipContinue')}</Text>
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
    position: 'absolute',
    top: 0,
    right: 0,
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(255,255,255,0.06)',
    justifyContent: 'center',
    alignItems: 'center',
  },
  brandSection: {
    alignItems: 'center',
    marginBottom: Spacing.six,
    gap: Spacing.two,
  },
  logo: {
    fontSize: 56,
  },
  brandName: {
    color: '#FFFFFF',
    fontSize: FontSizes['3xl'],
    fontWeight: FontWeights.extrabold,
    letterSpacing: -1,
  },
  brandTagline: {
    color: '#64748B',
    fontSize: FontSizes.base,
  },
  form: {
    gap: Spacing.three,
  },
  inputGroup: {
    gap: Spacing.one + 2,
  },
  label: {
    color: '#94A3B8',
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
    paddingLeft: Spacing.one,
  },
  forgotLinkWrap: {
    alignSelf: 'flex-end',
    marginTop: -Spacing.one,
  },
  forgotLinkText: {
    color: '#60A5FA',
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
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
  loginBtn: {
    borderRadius: BorderRadius.lg,
    overflow: 'hidden',
    marginTop: Spacing.two,
  },
  loginGradient: {
    flexDirection: 'row',
    paddingVertical: Spacing.three,
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.two,
  },
  loginText: {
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
  registerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.one + 2,
    marginTop: Spacing.four,
  },
  registerHint: {
    color: '#64748B',
    fontSize: FontSizes.sm,
  },
  registerLink: {
    color: Brand.primaryLight,
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.bold,
  },
  skipButton: {
    alignItems: 'center',
    paddingVertical: Spacing.three,
  },
  skipText: {
    color: '#64748B',
    fontSize: FontSizes.sm,
  },
});
