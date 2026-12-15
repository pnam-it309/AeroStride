/**
 * Loyalty Rewards & Point Redemption Screen
 */

import React, { useCallback, useEffect, useState } from 'react';
import { StyleSheet, View, Text, ScrollView, Pressable, ActivityIndicator } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { LinearGradient } from 'expo-linear-gradient';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { loyaltyService, type LoyaltyStatus } from '@/services/loyaltyService';
import { getApiErrorMessage } from '@/services/apiClient';
import { formatCurrency } from '@/utils/format';
import { LoadingSpinner } from '@/components/ui/LoadingSpinner';

export default function LoyaltyScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { isAuthenticated } = useAuth();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [status, setStatus] = useState<LoyaltyStatus | null>(null);
  const [loading, setLoading] = useState(true);
  const [redeemingCode, setRedeemingCode] = useState<string | null>(null);

  const loadLoyalty = useCallback(async () => {
    if (!isAuthenticated) {
      setLoading(false);
      return;
    }
    try {
      const data = await loyaltyService.getMyLoyalty();
      setStatus(data);
    } catch (err: any) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(err, t('common.errorGeneric')),
      });
    } finally {
      setLoading(false);
    }
  }, [isAuthenticated, showToast, t]);

  useEffect(() => {
    void loadLoyalty();
  }, [loadLoyalty]);

  const handleRedeem = async (code: string) => {
    setRedeemingCode(code);
    try {
      const res = await loyaltyService.redeem(code);
      setStatus((prev) => (prev ? { ...prev, diemTichLuy: res.remainingPoints } : prev));
      showToast({
        type: 'success',
        title: t('common.successTitle'),
        message: t('loyalty.redeemSuccess', { code: res.voucherCode }),
        duration: 4500,
      });
    } catch (err: any) {
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(err, t('common.errorGeneric')),
      });
    } finally {
      setRedeemingCode(null);
    }
  };

  return (
    <View style={[styles.container, { backgroundColor: theme.background, paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="arrow-back" size={24} color={theme.text} />
        </Pressable>
        <Text style={[styles.title, { color: theme.text }]}>{t('loyalty.title')}</Text>
        <View style={{ width: 24 }} />
      </View>

      {!isAuthenticated ? (
        <View style={styles.center}>
          <Ionicons name="ribbon-outline" size={52} color={theme.textTertiary} />
          <Text style={[styles.emptyDesc, { color: theme.textSecondary }]}>
            {t('loyalty.loginRequired')}
          </Text>
          <Pressable style={styles.primaryBtn} onPress={() => router.push('/login')}>
            <Text style={styles.primaryBtnText}>{t('auth.login')}</Text>
          </Pressable>
        </View>
      ) : loading ? (
        <LoadingSpinner fullScreen />
      ) : (
        <ScrollView contentContainerStyle={{ padding: Spacing.three, paddingBottom: insets.bottom + 32 }}>
          <LinearGradient colors={['#0F172A', '#1E3A5F']} style={styles.heroCard}>
            <View>
              <Text style={styles.heroLabel}>{t('loyalty.pointsLabel')}</Text>
              <Text style={styles.heroPoints}>{status?.diemTichLuy ?? 0}</Text>
            </View>
            <View style={styles.tierBadge}>
              <Ionicons name="ribbon" size={16} color="#FBBF24" />
              <Text style={styles.tierText}>{status?.hangThanhVien || 'DONG'}</Text>
            </View>
          </LinearGradient>

          <Text style={[styles.sectionTitle, { color: theme.text }]}>
            {t('loyalty.packagesTitle')}
          </Text>

          {!status?.packages?.length ? (
            <View style={[styles.card, { backgroundColor: theme.surface, borderColor: theme.border }]}>
              <Text style={{ color: theme.textSecondary }}>{t('loyalty.emptyPackages')}</Text>
            </View>
          ) : (
            status.packages.map((pkg) => {
              const canAfford = (status?.diemTichLuy ?? 0) >= pkg.pointsCost;
              const isBusy = redeemingCode === pkg.code;
              return (
                <View
                  key={pkg.code}
                  style={[styles.pkgCard, { backgroundColor: theme.surface, borderColor: theme.border }]}
                >
                  <View style={{ flex: 1, gap: 4 }}>
                    <Text style={[styles.pkgName, { color: theme.text }]}>{pkg.name}</Text>
                    <Text style={[styles.pkgDiscount, { color: Brand.primary }]}>
                      {formatCurrency(pkg.discountAmount)}
                    </Text>
                    <Text style={[styles.pkgCost, { color: theme.textSecondary }]}>
                      {t('loyalty.pointsCost', { points: pkg.pointsCost })}
                    </Text>
                  </View>
                  <Pressable
                    style={[
                      styles.redeemBtn,
                      { backgroundColor: canAfford ? Brand.primary : theme.border },
                    ]}
                    disabled={!canAfford || isBusy}
                    onPress={() => void handleRedeem(pkg.code)}
                  >
                    {isBusy ? (
                      <ActivityIndicator size="small" color="#FFFFFF" />
                    ) : (
                      <Text style={styles.redeemBtnText}>{t('loyalty.redeemBtn')}</Text>
                    )}
                  </Pressable>
                </View>
              );
            })
          )}
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two,
  },
  title: { fontSize: FontSizes.lg, fontWeight: FontWeights.bold },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: Spacing.six, gap: Spacing.two },
  emptyDesc: { fontSize: FontSizes.sm, textAlign: 'center' },
  primaryBtn: {
    marginTop: Spacing.two,
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.five,
    paddingVertical: Spacing.two + 4,
    borderRadius: BorderRadius.lg,
  },
  primaryBtnText: { color: '#FFFFFF', fontWeight: FontWeights.bold },
  heroCard: {
    borderRadius: BorderRadius.xl,
    padding: Spacing.five,
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: Spacing.four,
  },
  heroLabel: { color: '#94A3B8', fontSize: FontSizes.sm },
  heroPoints: { color: '#FFFFFF', fontSize: 36, fontWeight: FontWeights.extrabold, marginTop: 4 },
  tierBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: 'rgba(255,255,255,0.12)',
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.one + 2,
    borderRadius: BorderRadius.full,
  },
  tierText: { color: '#FBBF24', fontWeight: FontWeights.bold, fontSize: FontSizes.sm },
  sectionTitle: { fontSize: FontSizes.base, fontWeight: FontWeights.bold, marginBottom: Spacing.three },
  card: { padding: Spacing.four, borderRadius: BorderRadius.lg, borderWidth: 1 },
  pkgCard: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    padding: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    marginBottom: Spacing.two,
    gap: Spacing.three,
  },
  pkgName: { fontSize: FontSizes.base, fontWeight: FontWeights.semibold },
  pkgDiscount: { fontSize: FontSizes.sm, fontWeight: FontWeights.bold },
  pkgCost: { fontSize: FontSizes.xs },
  redeemBtn: {
    paddingHorizontal: Spacing.four,
    paddingVertical: Spacing.two + 2,
    borderRadius: BorderRadius.md,
    minWidth: 92,
    alignItems: 'center',
  },
  redeemBtnText: { color: '#FFFFFF', fontWeight: FontWeights.bold, fontSize: FontSizes.sm },
});
