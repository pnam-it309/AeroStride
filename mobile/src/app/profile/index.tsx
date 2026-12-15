/**
 * Profile Screen - view & edit customer profile
 */

import React, { useCallback, useEffect, useState } from 'react';
import {
  StyleSheet,
  View,
  Text,
  ScrollView,
  Pressable,
  KeyboardAvoidingView,
  Modal,
  Platform,
} from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { LinearGradient } from 'expo-linear-gradient';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { profileService, type CustomerAddress, type CustomerProfile } from '@/services/profileService';
import { getApiErrorMessage } from '@/services/apiClient';
import { LoadingSpinner } from '@/components/ui/LoadingSpinner';
import { FormField } from '@/components/ui/FormField';
import { PrimaryButton } from '@/components/ui/PrimaryButton';
import { AddressInputGroup, type AddressData } from '@/components/ui/AddressInputGroup';

export default function ProfileScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { isAuthenticated } = useAuth();
  const { showToast, confirm } = useFeedback();
  const { t } = useLanguage();

  const [profile, setProfile] = useState<CustomerProfile | null>(null);
  const [addresses, setAddresses] = useState<CustomerAddress[]>([]);
  const [loading, setLoading] = useState(true);
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);

  const [ten, setTen] = useState('');
  const [sdt, setSdt] = useState('');

  const [addressModalVisible, setAddressModalVisible] = useState(false);
  const [editingAddress, setEditingAddress] = useState<CustomerAddress | null>(null);
  const [addressForm, setAddressForm] = useState<AddressData>({
    tinhThanh: '',
    quanHuyen: '',
    phuongXa: '',
    diaChiChiTiet: '',
    fullAddress: '',
  });
  const [savingAddress, setSavingAddress] = useState(false);

  const loadAddresses = useCallback(async () => {
    try {
      const list = await profileService.getAddresses();
      setAddresses(list);
    } catch {
      setAddresses([]);
    }
  }, []);

  useEffect(() => {
    if (!isAuthenticated) {
      router.replace('/login');
      return;
    }
    Promise.all([profileService.getMyProfile(), loadAddresses()])
      .then(([data]) => {
        setProfile(data);
        setTen(data.ten || '');
        setSdt(data.sdt || '');
      })
      .catch((err) => {
        console.warn('Failed to load profile:', err);
        showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('common.errorGeneric')) });
      })
      .finally(() => setLoading(false));
  }, [isAuthenticated, router, showToast, loadAddresses, t]);

  const openAddAddressModal = () => {
    setEditingAddress(null);
    setAddressForm({ tinhThanh: '', quanHuyen: '', phuongXa: '', diaChiChiTiet: '', fullAddress: '' });
    setAddressModalVisible(true);
  };

  const openEditAddressModal = (addr: CustomerAddress) => {
    setEditingAddress(addr);
    setAddressForm({
      tinhThanh: addr.tinhThanh || '',
      quanHuyen: addr.quanHuyen || '',
      phuongXa: addr.phuongXa || '',
      diaChiChiTiet: addr.diaChiChiTiet || '',
      fullAddress: [addr.diaChiChiTiet, addr.phuongXa, addr.quanHuyen, addr.tinhThanh].filter(Boolean).join(', '),
    });
    setAddressModalVisible(true);
  };

  const handleSaveAddress = async () => {
    if (!addressForm.tinhThanh || !addressForm.quanHuyen || !addressForm.phuongXa || !addressForm.diaChiChiTiet.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errStreet') });
      return;
    }
    setSavingAddress(true);
    try {
      const payload = {
        tinhThanh: addressForm.tinhThanh,
        quanHuyen: addressForm.quanHuyen,
        phuongXa: addressForm.phuongXa,
        diaChiChiTiet: addressForm.diaChiChiTiet.trim(),
        laMacDinh: editingAddress ? editingAddress.laMacDinh : addresses.length === 0,
      };
      if (editingAddress) {
        await profileService.updateAddress(editingAddress.id, payload);
      } else {
        await profileService.addAddress(payload);
      }
      await loadAddresses();
      setAddressModalVisible(false);
      showToast({ type: 'success', title: t('common.successTitle'), message: t('profile.addressSaved') });
    } catch (err: any) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('common.errorGeneric')) });
    } finally {
      setSavingAddress(false);
    }
  };

  const handleDeleteAddress = async (addrId: string) => {
    const ok = await confirm({
      title: t('profile.deleteAddressTitle'),
      message: t('profile.deleteAddressConfirm'),
      confirmText: t('common.delete'),
      cancelText: t('common.cancel'),
      destructive: true,
    });
    if (!ok) return;
    try {
      await profileService.deleteAddress(addrId);
      await loadAddresses();
      showToast({ type: 'info', message: t('profile.addressDeleted') });
    } catch (err: any) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('common.errorGeneric')) });
    }
  };

  const handleSetDefaultAddress = async (addrId: string) => {
    try {
      await profileService.setDefaultAddress(addrId);
      await loadAddresses();
    } catch (err: any) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('common.errorGeneric')) });
    }
  };

  const handleSave = async () => {
    if (!ten.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('profile.enterFullName') });
      return;
    }
    if (!sdt.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('profile.enterPhone') });
      return;
    }
    setSaving(true);
    try {
      await profileService.updateProfile({ ten: ten.trim(), sdt: sdt.trim() });
      setProfile((prev) => (prev ? { ...prev, ten: ten.trim(), sdt: sdt.trim() } : prev));
      setEditing(false);
      showToast({ type: 'success', title: t('common.successTitle'), message: t('profile.profileUpdated') });
    } catch (err: any) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: getApiErrorMessage(err, t('profile.profileUpdateFailed')) });
    } finally {
      setSaving(false);
    }
  };

  const handleCancelEdit = () => {
    setTen(profile?.ten || '');
    setSdt(profile?.sdt || '');
    setEditing(false);
  };

  if (loading) {
    return (
      <View style={[styles.container, { backgroundColor: theme.background }]}>
        <LoadingSpinner fullScreen />
      </View>
    );
  }

  if (!profile) return null;

  const fullAddress = [
    profile.diaChiChiTiet,
    profile.phuongXa,
    profile.quanHuyen,
    profile.tinhThanh,
  ]
    .filter(Boolean)
    .join(', ');

  return (
    <View style={[styles.container, { backgroundColor: theme.background }]}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={{ flex: 1 }}
      >
        <ScrollView
          showsVerticalScrollIndicator={false}
          contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}
        >
          {/* Header */}
          <LinearGradient
            colors={['#0B1120', '#152238', '#1E3A5F']}
            style={[styles.header, { paddingTop: insets.top + Spacing.two }]}
          >
            <View style={styles.headerBar}>
              <Pressable onPress={() => router.back()} hitSlop={12}>
                <Ionicons name="arrow-back" size={24} color="#FFFFFF" />
              </Pressable>
              <Text style={styles.headerTitle}>{t('profile.title')}</Text>
              <View style={{ width: 24 }} />
            </View>

            <View style={styles.avatarWrap}>
              <LinearGradient colors={[Brand.primary, Brand.primaryDark]} style={styles.avatar}>
                <Text style={styles.avatarText}>
                  {(profile.ten || profile.tenTaiKhoan || '?').charAt(0).toUpperCase()}
                </Text>
              </LinearGradient>
            </View>
            <Text style={styles.name}>{profile.ten || profile.tenTaiKhoan}</Text>
            <Text style={styles.account}>@{profile.tenTaiKhoan}</Text>
          </LinearGradient>

          {/* Personal info */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.sectionHeader}>
              <Text style={[styles.sectionTitle, { color: theme.text }]}>{t('profile.personalInfoSection')}</Text>
              {!editing && (
                <Pressable onPress={() => setEditing(true)} hitSlop={8} style={styles.editLink}>
                  <Ionicons name="create-outline" size={16} color={Brand.primary} />
                  <Text style={[styles.editLinkText, { color: Brand.primary }]}>{t('common.edit')}</Text>
                </Pressable>
              )}
            </View>

            {editing ? (
              <>
                <FormField
                  label={t('profile.fullNameRequired')}
                  icon="person-outline"
                  value={ten}
                  onChangeText={setTen}
                  placeholder={t('profile.fullNamePlaceholder')}
                />
                <FormField
                  label={t('profile.phoneRequired')}
                  icon="call-outline"
                  value={sdt}
                  onChangeText={setSdt}
                  keyboardType="phone-pad"
                  placeholder="0901234567"
                />
                <View style={styles.editActions}>
                  <Pressable
                    style={({ pressed }) => [styles.btnSecondary, { borderColor: theme.border, opacity: pressed ? 0.7 : 1 }]}
                    onPress={handleCancelEdit}
                    disabled={saving}
                  >
                    <Text style={[styles.btnSecondaryText, { color: theme.textSecondary }]}>{t('common.cancel')}</Text>
                  </Pressable>
                  <PrimaryButton
                    label={t('common.save')}
                    onPress={handleSave}
                    loading={saving}
                    style={styles.btnPrimary}
                  />
                </View>
              </>
            ) : (
              <>
                <InfoRow icon="person-outline" label={t('auth.fullName')} value={profile.ten} theme={theme} />
                <InfoRow icon="at-outline" label={t('auth.email')} value={profile.email} theme={theme} />
                <InfoRow icon="call-outline" label={t('auth.phone')} value={profile.sdt} theme={theme} />
                <InfoRow
                  icon="location-outline"
                  label={t('profile.defaultAddressLabel')}
                  value={fullAddress || t('profile.notUpdatedYet')}
                  theme={theme}
                  last
                />
              </>
            )}
          </View>

          {/* Address Book */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.sectionHeader}>
              <Text style={[styles.sectionTitle, { color: theme.text, marginBottom: 0 }]}>
                {t('profile.addressBook')}
              </Text>
              <Pressable onPress={openAddAddressModal} hitSlop={8} style={styles.editLink}>
                <Ionicons name="add-circle-outline" size={16} color={Brand.primary} />
                <Text style={[styles.editLinkText, { color: Brand.primary }]}>
                  {t('profile.addAddress')}
                </Text>
              </Pressable>
            </View>

            {addresses.length === 0 ? (
              <Text style={{ color: theme.textSecondary, fontSize: FontSizes.sm }}>
                {t('profile.noAddresses')}
              </Text>
            ) : (
              addresses.map((addr) => (
                <View
                  key={addr.id}
                  style={[styles.addrCard, { borderColor: addr.laMacDinh ? Brand.primary : theme.borderLight }]}
                >
                  <Text style={[styles.addrText, { color: theme.text }]}>
                    {[addr.diaChiChiTiet, addr.phuongXa, addr.quanHuyen, addr.tinhThanh].filter(Boolean).join(', ')}
                  </Text>
                  <View style={styles.addrActions}>
                    {addr.laMacDinh ? (
                      <View style={styles.defaultBadge}>
                        <Text style={styles.defaultBadgeText}>{t('profile.defaultAddress')}</Text>
                      </View>
                    ) : (
                      <Pressable onPress={() => void handleSetDefaultAddress(addr.id)}>
                        <Text style={[styles.addrActionLink, { color: Brand.primary }]}>
                          {t('profile.setDefault')}
                        </Text>
                      </Pressable>
                    )}
                    <View style={{ flexDirection: 'row', gap: Spacing.three }}>
                      <Pressable onPress={() => openEditAddressModal(addr)}>
                        <Text style={[styles.addrActionLink, { color: theme.textSecondary }]}>
                          {t('common.edit')}
                        </Text>
                      </Pressable>
                      <Pressable onPress={() => void handleDeleteAddress(addr.id)}>
                        <Text style={[styles.addrActionLink, { color: '#EF4444' }]}>
                          {t('common.delete')}
                        </Text>
                      </Pressable>
                    </View>
                  </View>
                </View>
              ))
            )}
          </View>

          {/* Security */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <Text style={[styles.sectionTitle, { color: theme.text }]}>{t('profile.security')}</Text>
            <Pressable
              style={({ pressed }) => [styles.menuRow, { opacity: pressed ? 0.7 : 1 }]}
              onPress={() => router.push('/profile/change-password' as any)}
            >
              <View style={[styles.menuIcon, { backgroundColor: Brand.info + '15' }]}>
                <Ionicons name="lock-closed-outline" size={18} color={Brand.info} />
              </View>
              <Text style={[styles.menuLabel, { color: theme.text }]}>{t('auth.changePassword')}</Text>
              <Ionicons name="chevron-forward" size={18} color={theme.textTertiary} />
            </Pressable>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>

      <Modal
        visible={addressModalVisible}
        transparent
        animationType="slide"
        onRequestClose={() => setAddressModalVisible(false)}
      >
        <Pressable style={styles.modalOverlay} onPress={() => setAddressModalVisible(false)}>
          <Pressable
            style={[styles.modalSheet, { backgroundColor: theme.surfaceElevated, paddingBottom: insets.bottom + 20 }]}
            onPress={(e) => e.stopPropagation()}
          >
            <View style={styles.sectionHeader}>
              <Text style={[styles.sectionTitle, { color: theme.text, marginBottom: 0 }]}>
                {editingAddress ? t('profile.editAddress') : t('profile.addAddress')}
              </Text>
              <Pressable onPress={() => setAddressModalVisible(false)} hitSlop={10}>
                <Ionicons name="close" size={22} color={theme.textSecondary} />
              </Pressable>
            </View>
            <ScrollView style={{ maxHeight: 420 }} keyboardShouldPersistTaps="handled">
              <AddressInputGroup
                key={editingAddress?.id || 'new'}
                initialTinhThanh={editingAddress?.tinhThanh}
                initialQuanHuyen={editingAddress?.quanHuyen}
                initialPhuongXa={editingAddress?.phuongXa}
                initialDiaChiChiTiet={editingAddress?.diaChiChiTiet}
                onChange={setAddressForm}
              />
            </ScrollView>
            <PrimaryButton
              label={t('common.save')}
              onPress={() => void handleSaveAddress()}
              loading={savingAddress}
              style={{ marginTop: Spacing.three }}
            />
          </Pressable>
        </Pressable>
      </Modal>
    </View>
  );
}

function InfoRow({
  icon,
  label,
  value,
  theme,
  last,
}: {
  icon: React.ComponentProps<typeof Ionicons>['name'];
  label: string;
  value?: string;
  theme: ReturnType<typeof useTheme>;
  last?: boolean;
}) {
  return (
    <View style={[styles.infoRow, !last && { borderBottomColor: theme.borderLight, borderBottomWidth: 1 }]}>
      <Ionicons name={icon} size={18} color={theme.textTertiary} />
      <View style={{ flex: 1 }}>
        <Text style={[styles.infoLabel, { color: theme.textTertiary }]}>{label}</Text>
        <Text style={[styles.infoValue, { color: theme.text }]}>{value || '—'}</Text>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  header: {
    alignItems: 'center',
    paddingBottom: Spacing.four,
    gap: Spacing.one,
  },
  headerBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    width: '100%',
    paddingHorizontal: Spacing.three,
    marginBottom: Spacing.three,
  },
  headerTitle: {
    color: '#FFFFFF',
    fontSize: FontSizes.lg,
    fontWeight: FontWeights.bold,
  },
  avatarWrap: { marginBottom: Spacing.one },
  avatar: {
    width: 80,
    height: 80,
    borderRadius: 40,
    justifyContent: 'center',
    alignItems: 'center',
  },
  avatarText: {
    color: '#FFFFFF',
    fontSize: FontSizes['2xl'],
    fontWeight: FontWeights.bold,
  },
  name: {
    color: '#FFFFFF',
    fontSize: FontSizes.xl,
    fontWeight: FontWeights.bold,
  },
  account: {
    color: '#94A3B8',
    fontSize: FontSizes.sm,
  },
  section: {
    marginHorizontal: Spacing.three,
    marginTop: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.three,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: Spacing.two,
  },
  sectionTitle: {
    fontSize: FontSizes.base,
    fontWeight: FontWeights.bold,
    marginBottom: Spacing.two,
  },
  editLink: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  editLinkText: { fontSize: FontSizes.sm, fontWeight: FontWeights.semibold },
  infoRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.three,
    paddingVertical: Spacing.two + 2,
  },
  infoLabel: { fontSize: FontSizes.xs },
  infoValue: { fontSize: FontSizes.base, fontWeight: FontWeights.medium, marginTop: 2 },
  inputGroup: { marginBottom: Spacing.three, gap: Spacing.one + 2 },
  label: { fontSize: FontSizes.sm, fontWeight: FontWeights.medium },
  input: {
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two + 2,
    fontSize: FontSizes.base,
  },
  editActions: { flexDirection: 'row', gap: Spacing.two, marginTop: Spacing.one },
  btnSecondary: {
    flex: 1,
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    paddingVertical: Spacing.three,
    alignItems: 'center',
  },
  btnSecondaryText: { fontSize: FontSizes.base, fontWeight: FontWeights.semibold },
  btnPrimary: {
    flex: 1,
    backgroundColor: Brand.primary,
    borderRadius: BorderRadius.md,
    paddingVertical: Spacing.three,
    alignItems: 'center',
  },
  btnPrimaryText: { color: '#FFFFFF', fontSize: FontSizes.base, fontWeight: FontWeights.bold },
  menuRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.three,
    paddingVertical: Spacing.two,
  },
  menuIcon: {
    width: 36,
    height: 36,
    borderRadius: BorderRadius.md,
    justifyContent: 'center',
    alignItems: 'center',
  },
  menuLabel: { flex: 1, fontSize: FontSizes.base, fontWeight: FontWeights.medium },
  addrCard: {
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    padding: Spacing.three,
    marginTop: Spacing.two,
    gap: Spacing.two,
  },
  addrText: { fontSize: FontSizes.sm, lineHeight: 20 },
  addrActions: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  defaultBadge: {
    backgroundColor: Brand.primary + '15',
    paddingHorizontal: Spacing.two,
    paddingVertical: 2,
    borderRadius: BorderRadius.sm,
  },
  defaultBadgeText: { color: Brand.primary, fontSize: FontSizes.xs, fontWeight: FontWeights.bold },
  addrActionLink: { fontSize: FontSizes.xs, fontWeight: FontWeights.semibold },
  modalOverlay: { flex: 1, backgroundColor: 'rgba(0,0,0,0.45)', justifyContent: 'flex-end' },
  modalSheet: {
    borderTopLeftRadius: BorderRadius.xl,
    borderTopRightRadius: BorderRadius.xl,
    padding: Spacing.four,
  },
});
