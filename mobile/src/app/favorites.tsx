/**
 * Wishlist / Favorites Screen
 */

import React, { useCallback, useEffect, useState } from 'react';
import { StyleSheet, View, Text, FlatList, Pressable, RefreshControl } from 'react-native';
import { Image } from 'expo-image';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { wishlistService, type WishlistProduct } from '@/services/wishlistService';
import { fileService } from '@/services/fileService';
import { formatCurrency } from '@/utils/format';
import { LoadingSpinner } from '@/components/ui/LoadingSpinner';

export default function FavoritesScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { isAuthenticated } = useAuth();
  const { showToast } = useFeedback();
  const { t } = useLanguage();

  const [items, setItems] = useState<WishlistProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const loadWishlist = useCallback(async () => {
    if (!isAuthenticated) {
      setItems([]);
      setLoading(false);
      setRefreshing(false);
      return;
    }
    try {
      const data = await wishlistService.getWishlist();
      setItems(data);
    } catch {
      setItems([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [isAuthenticated]);

  useEffect(() => {
    void loadWishlist();
  }, [loadWishlist]);

  const handleRemove = async (sanPhamId: string) => {
    try {
      await wishlistService.remove(sanPhamId);
      setItems((prev) => prev.filter((item) => item.id !== sanPhamId));
      showToast({ type: 'info', message: t('product.favoriteRemoved') });
    } catch {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('common.errorGeneric') });
    }
  };

  return (
    <View style={[styles.container, { backgroundColor: theme.background, paddingTop: insets.top }]}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="arrow-back" size={24} color={theme.text} />
        </Pressable>
        <Text style={[styles.title, { color: theme.text }]}>{t('wishlist.title')}</Text>
        <View style={{ width: 24 }} />
      </View>

      {!isAuthenticated ? (
        <View style={styles.center}>
          <Ionicons name="heart-outline" size={52} color={theme.textTertiary} />
          <Text style={[styles.emptyDesc, { color: theme.textSecondary }]}>
            {t('wishlist.loginRequired')}
          </Text>
          <Pressable style={styles.primaryBtn} onPress={() => router.push('/login')}>
            <Text style={styles.primaryBtnText}>{t('auth.login')}</Text>
          </Pressable>
        </View>
      ) : loading ? (
        <LoadingSpinner fullScreen />
      ) : (
        <FlatList
          data={items}
          keyExtractor={(item) => item.id}
          contentContainerStyle={{ padding: Spacing.three, flexGrow: 1 }}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={() => {
                setRefreshing(true);
                void loadWishlist();
              }}
              tintColor={Brand.primary}
            />
          }
          renderItem={({ item }) => (
            <Pressable
              style={[styles.card, { backgroundColor: theme.surface, borderColor: theme.border }]}
              onPress={() => router.push(`/product/${item.id}` as any)}
            >
              <View style={[styles.imgBox, { backgroundColor: theme.backgroundElement }]}>
                {item.hinhAnhDaiDien ? (
                  <Image
                    source={fileService.getImageSource(item.hinhAnhDaiDien)}
                    style={styles.img}
                    contentFit="cover"
                  />
                ) : (
                  <Ionicons name="footsteps-outline" size={26} color={theme.textTertiary} />
                )}
              </View>
              <View style={{ flex: 1, gap: 4 }}>
                {item.tenThuongHieu ? (
                  <Text style={[styles.brand, { color: Brand.primary }]}>{item.tenThuongHieu}</Text>
                ) : null}
                <Text style={[styles.name, { color: theme.text }]} numberOfLines={2}>
                  {item.tenSanPham}
                </Text>
                <Text style={[styles.price, { color: Brand.primary }]}>
                  {formatCurrency(item.giaThapNhat ?? 0)}
                </Text>
              </View>
              <Pressable onPress={() => void handleRemove(item.id)} hitSlop={10}>
                <Ionicons name="heart" size={22} color="#EF4444" />
              </Pressable>
            </Pressable>
          )}
          ListEmptyComponent={
            <View style={styles.center}>
              <Ionicons name="heart-outline" size={52} color={theme.textTertiary} />
              <Text style={[styles.emptyTitle, { color: theme.text }]}>
                {t('wishlist.emptyTitle')}
              </Text>
              <Text style={[styles.emptyDesc, { color: theme.textSecondary }]}>
                {t('wishlist.emptyDesc')}
              </Text>
            </View>
          }
        />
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
  emptyTitle: { fontSize: FontSizes.lg, fontWeight: FontWeights.bold, marginTop: Spacing.two },
  emptyDesc: { fontSize: FontSizes.sm, textAlign: 'center', lineHeight: 20 },
  primaryBtn: {
    marginTop: Spacing.two,
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.five,
    paddingVertical: Spacing.two + 4,
    borderRadius: BorderRadius.lg,
  },
  primaryBtnText: { color: '#FFFFFF', fontWeight: FontWeights.bold, fontSize: FontSizes.base },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.three,
    padding: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    marginBottom: Spacing.two,
  },
  imgBox: {
    width: 72,
    height: 72,
    borderRadius: BorderRadius.md,
    overflow: 'hidden',
    alignItems: 'center',
    justifyContent: 'center',
  },
  img: { width: '100%', height: '100%' },
  brand: { fontSize: FontSizes.xs, fontWeight: FontWeights.semibold },
  name: { fontSize: FontSizes.sm, fontWeight: FontWeights.semibold },
  price: { fontSize: FontSizes.base, fontWeight: FontWeights.bold },
});
