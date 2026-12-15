/**
 * Public Guest Order Lookup Screen
 */

import React, { useState } from 'react';
import { StyleSheet, View, Text, ScrollView, Pressable, TextInput, ActivityIndicator } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { orderService, type Order } from '@/services/orderService';
import { getApiErrorMessage } from '@/services/apiClient';
import { formatCurrency, formatDate, getOrderStatusColor } from '@/utils/format';
import { StatusBadge } from '@/components/ui/Badge';

export default function TrackOrderScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [maHoaDon, setMaHoaDon] = useState('');
  const [soDienThoai, setSoDienThoai] = useState('');
  const [loading, setLoading] = useState(false);
  const [results, setResults] = useState<Order[] | null>(null);

  const handleSearch = async () => {
    if (!maHoaDon.trim() && !soDienThoai.trim()) {
      showToast({ type: 'warning', title: t('common.warningTitle'), message: t('track.emptyCriteria') });
      return;
    }
    setLoading(true);
    try {
      const orders = await orderService.trackOrder(maHoaDon, soDienThoai);
      setResults(orders);
    } catch (err: any) {
      setResults([]);
      showToast({
        type: 'error',
        title: t('common.errorTitle'),
        message: getApiErrorMessage(err, t('track.notFound')),
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={[styles.container, { backgroundColor: theme.background, paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="arrow-back" size={24} color={theme.text} />
        </Pressable>
        <Text style={[styles.title, { color: theme.text }]}>{t('track.title')}</Text>
        <View style={{ width: 24 }} />
      </View>

      <ScrollView
        contentContainerStyle={{ padding: Spacing.three, paddingBottom: insets.bottom + 32 }}
        keyboardShouldPersistTaps="handled"
      >
        <Text style={[styles.subtitle, { color: theme.textSecondary }]}>{t('track.subtitle')}</Text>

        <View style={[styles.formCard, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          <Text style={[styles.label, { color: theme.text }]}>{t('track.orderCodeLabel')}</Text>
          <TextInput
            style={[styles.input, { borderColor: theme.border, color: theme.text, backgroundColor: theme.background }]}
            placeholder={t('track.orderCodePlaceholder')}
            placeholderTextColor={theme.textTertiary}
            value={maHoaDon}
            onChangeText={setMaHoaDon}
            autoCapitalize="characters"
          />

          <Text style={[styles.label, { color: theme.text, marginTop: Spacing.three }]}>
            {t('track.phoneLabel')}
          </Text>
          <TextInput
            style={[styles.input, { borderColor: theme.border, color: theme.text, backgroundColor: theme.background }]}
            placeholder={t('track.phonePlaceholder')}
            placeholderTextColor={theme.textTertiary}
            value={soDienThoai}
            onChangeText={setSoDienThoai}
            keyboardType="phone-pad"
          />

          <Pressable style={styles.searchBtn} onPress={() => void handleSearch()} disabled={loading}>
            {loading ? (
              <ActivityIndicator size="small" color="#FFFFFF" />
            ) : (
              <Text style={styles.searchBtnText}>{t('track.searchBtn')}</Text>
            )}
          </Pressable>
        </View>

        {results !== null && results.length === 0 && (
          <View style={styles.emptyBox}>
            <Ionicons name="search-outline" size={40} color={theme.textTertiary} />
            <Text style={{ color: theme.textSecondary }}>{t('track.notFound')}</Text>
          </View>
        )}

        {results?.map((order) => (
          <View
            key={order.id}
            style={[styles.resultCard, { backgroundColor: theme.surface, borderColor: theme.border }]}
          >
            <View style={styles.resultTop}>
              <Text style={[styles.orderCode, { color: theme.text }]}>{order.maHoaDon}</Text>
              <StatusBadge
                label={order.trangThaiDisplay || order.trangThai}
                color={getOrderStatusColor(order.trangThai)}
              />
            </View>
            <Text style={[styles.meta, { color: theme.textSecondary }]}>
              {formatDate(order.ngayTao)}
            </Text>
            <Text style={[styles.price, { color: Brand.primary }]}>
              {formatCurrency(order.tongTienSauGiam ?? order.tongTien)}
            </Text>
          </View>
        ))}
      </ScrollView>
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
  subtitle: { fontSize: FontSizes.sm, lineHeight: 20, marginBottom: Spacing.three },
  formCard: {
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.four,
    marginBottom: Spacing.four,
  },
  label: { fontSize: FontSizes.sm, fontWeight: FontWeights.semibold, marginBottom: 6 },
  input: {
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two + 2,
    fontSize: FontSizes.base,
  },
  searchBtn: {
    marginTop: Spacing.four,
    backgroundColor: Brand.primary,
    paddingVertical: Spacing.three,
    borderRadius: BorderRadius.lg,
    alignItems: 'center',
  },
  searchBtnText: { color: '#FFFFFF', fontWeight: FontWeights.bold, fontSize: FontSizes.base },
  emptyBox: { alignItems: 'center', gap: Spacing.two, paddingVertical: Spacing.five },
  resultCard: {
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.four,
    marginBottom: Spacing.two,
    gap: 6,
  },
  resultTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  orderCode: { fontSize: FontSizes.base, fontWeight: FontWeights.bold },
  meta: { fontSize: FontSizes.xs },
  price: { fontSize: FontSizes.base, fontWeight: FontWeights.bold, marginTop: 4 },
});
