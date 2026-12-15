/**
 * Change Password Screen
 */

import React, { useState } from 'react';
import { StyleSheet, View, Pressable, Text, ScrollView, KeyboardAvoidingView, Platform } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { profileService } from '@/services/profileService';
import { getApiErrorMessage } from '@/services/apiClient';
import { ScreenHeader } from '@/components/ui/ScreenHeader';
import { FormField } from '@/components/ui/FormField';
import { PrimaryButton } from '@/components/ui/PrimaryButton';

export default function ChangePasswordScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [matKhauCu, setMatKhauCu] = useState('');
  const [matKhauMoi, setMatKhauMoi] = useState('');
  const [xacNhanMatKhau, setXacNhanMatKhau] = useState('');
  const [show, setShow] = useState(false);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async () => {
    if (!matKhauCu || !matKhauMoi || !xacNhanMatKhau) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('changePasswordScreen.missingFields') });
      return;
    }
    if (matKhauMoi.length < 6) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('changePasswordScreen.minLengthErr') });
      return;
    }
    if (matKhauMoi !== xacNhanMatKhau) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('changePasswordScreen.mismatchErr') });
      return;
    }
    setSaving(true);
    try {
      await profileService.changePassword({ matKhauCu, matKhauMoi, xacNhanMatKhau });
      showToast({ type: 'success', title: t('common.successTitle'), message: t('changePasswordScreen.successMsg') });
    } catch (err: any) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('changePasswordScreen.errorMsg')) });
    } finally {
      setSaving(false);
    }
  };

  return (
    <View style={[styles.container, { backgroundColor: theme.background }]}>
      <ScreenHeader title={t('changePasswordScreen.title')} />
      <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={{ flex: 1 }}>
        <ScrollView
          showsVerticalScrollIndicator={false}
          contentContainerStyle={[styles.content, { paddingBottom: insets.bottom + 40 }]}
          keyboardShouldPersistTaps="handled"
        >
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <FormField
              label={t('changePasswordScreen.currentLabel')}
              icon="lock-closed-outline"
              value={matKhauCu}
              onChangeText={setMatKhauCu}
              placeholder={t('changePasswordScreen.currentPlaceholder')}
              secureTextEntry={!show}
              autoCapitalize="none"
            />
            <FormField
              label={t('changePasswordScreen.newLabel')}
              icon="lock-closed-outline"
              value={matKhauMoi}
              onChangeText={setMatKhauMoi}
              placeholder={t('changePasswordScreen.newPlaceholder')}
              secureTextEntry={!show}
              autoCapitalize="none"
            />
            <FormField
              label={t('changePasswordScreen.confirmLabel')}
              icon="lock-closed-outline"
              value={xacNhanMatKhau}
              onChangeText={setXacNhanMatKhau}
              placeholder={t('changePasswordScreen.confirmPlaceholder')}
              secureTextEntry={!show}
              autoCapitalize="none"
            />

            <Pressable style={styles.showToggle} onPress={() => setShow((s) => !s)} hitSlop={8}>
              <Ionicons
                name={show ? 'eye-off-outline' : 'eye-outline'}
                size={16}
                color={theme.textSecondary}
              />
              <Text style={[styles.showToggleText, { color: theme.textSecondary }]}>
                {show ? t('changePasswordScreen.hidePassword') : t('changePasswordScreen.showPassword')}
              </Text>
            </Pressable>

            <PrimaryButton
              label={t('changePasswordScreen.submitBtn')}
              onPress={handleSubmit}
              loading={saving}
            />
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  content: { padding: Spacing.three },
  section: {
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.three,
  },
  showToggle: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    marginBottom: Spacing.three,
  },
  showToggleText: { fontSize: 13 },
});
