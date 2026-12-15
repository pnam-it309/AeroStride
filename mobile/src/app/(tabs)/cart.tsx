/**
 * Cart Screen - Shopping bag with items and checkout
 */

import React from 'react';
import { StyleSheet, View, Text, FlatList, Pressable, Platform } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Animated, { FadeInDown } from 'react-native-reanimated';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useCart } from '@/context/CartContext';
import { useAuth } from '@/context/AuthContext';
import { useLanguage } from '@/context/LanguageContext';
import { CartItemCard } from '@/components/CartItemCard';
import { formatCurrency } from '@/utils/format';

export default function CartScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { items, cartCount, cartTotal, isEmpty, clearCart } = useCart();
  const { isAuthenticated } = useAuth();
  const { t } = useLanguage();

  const handleCheckout = () => {
    if (!isAuthenticated) {
      router.push('/login');
      return;
    }
    router.push('/checkout');
  };

  if (isEmpty) {
    return (
      <View style={[styles.container, { backgroundColor: theme.background, paddingTop: Math.max(insets.top, Platform.OS === 'android' ? 28 : 0) + Spacing.two }]}>
        <View style={styles.header}>
          <Text style={[styles.title, { color: theme.text }]}>{t('cart.shortTitle')}</Text>
        </View>
        <View style={styles.emptyContainer}>
          <Ionicons name="bag-outline" size={64} color={theme.textTertiary} />
          <Text style={[styles.emptyTitle, { color: theme.text }]}>
            {t('cart.empty')}
          </Text>
          <Text style={[styles.emptySubtitle, { color: theme.textSecondary }]}>
            {t('cart.emptyDesc')}
          </Text>
          <Pressable
            style={styles.shopButton}
            onPress={() => router.push('/(tabs)/shop' as any)}
          >
            <Text style={styles.shopButtonText}>{t('cart.shopNowBtn')}</Text>
          </Pressable>
        </View>
      </View>
    );
  }

  const bottomPadding = Spacing.four;

  return (
    <View style={[styles.container, { backgroundColor: theme.background, paddingTop: Math.max(insets.top, Platform.OS === 'android' ? 28 : 0) + Spacing.two }]}>
      {/* Header */}
      <View style={styles.header}>
        <Text style={[styles.title, { color: theme.text }]}>
          {t('cart.titleWithCount', { count: cartCount })}
        </Text>
        <Pressable onPress={clearCart}>
          <Text style={[styles.clearText, { color: Brand.error }]}>{t('cart.clearAll')}</Text>
        </Pressable>
      </View>

      {/* Cart Items */}
      <FlatList
        data={items}
        keyExtractor={(item) => item.idChiTietSanPham}
        renderItem={({ item, index }) => (
          <Animated.View entering={FadeInDown.delay(index * 80).duration(400)}>
            <CartItemCard item={item} />
          </Animated.View>
        )}
        contentContainerStyle={styles.listContent}
        showsVerticalScrollIndicator={false}
      />

      {/* Checkout Footer */}
      <View
        style={[
          styles.footer,
          {
            backgroundColor: theme.surface,
            borderTopColor: theme.border,
            paddingBottom: bottomPadding,
          },
        ]}
      >
        <View style={styles.totalRow}>
          <View>
            <Text style={[styles.totalLabel, { color: theme.textSecondary }]}>{t('cart.total')}</Text>
            <Text style={[styles.itemCountText, { color: theme.textTertiary }]}>{t('cart.itemCount', { count: cartCount })}</Text>
          </View>
          <Text style={[styles.totalPrice, { color: Brand.primary }]}>{formatCurrency(cartTotal)}</Text>
        </View>
        <Pressable
          style={({ pressed }) => [styles.checkoutButton, { opacity: pressed ? 0.85 : 1 }]}
          onPress={handleCheckout}
        >
          <Ionicons name="card-outline" size={20} color="#FFFFFF" />
          <Text style={styles.checkoutText}>{t('order.checkoutTitle')}</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two + 4,
  },
  title: {
    fontSize: FontSizes.xl,
    fontWeight: FontWeights.bold,
  },
  clearText: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
  },
  listContent: {
    paddingHorizontal: Spacing.three,
    paddingBottom: Spacing.four,
  },
  emptyContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.two,
    paddingBottom: Spacing.seven,
  },
  emptyTitle: {
    fontSize: FontSizes.lg,
    fontWeight: FontWeights.bold,
    marginTop: Spacing.two,
  },
  emptySubtitle: {
    fontSize: FontSizes.sm,
    textAlign: 'center',
  },
  shopButton: {
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.four,
    paddingVertical: Spacing.two + 4,
    borderRadius: BorderRadius.full,
    marginTop: Spacing.three,
  },
  shopButtonText: {
    color: '#FFFFFF',
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
  footer: {
    borderTopWidth: 1,
    paddingHorizontal: Spacing.three,
    paddingTop: Spacing.three,
    gap: Spacing.three,
  },
  totalRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  totalLabel: {
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
  itemCountText: {
    fontSize: FontSizes.xs,
  },
  totalPrice: {
    fontSize: FontSizes.xl,
    fontWeight: FontWeights.extrabold,
  },
  checkoutButton: {
    flexDirection: 'row',
    backgroundColor: Brand.primary,
    paddingVertical: Spacing.three,
    borderRadius: BorderRadius.lg,
    justifyContent: 'center',
    alignItems: 'center',
    gap: Spacing.two,
  },
  checkoutText: {
    color: '#FFFFFF',
    fontSize: FontSizes.md,
    fontWeight: FontWeights.bold,
  },
});
