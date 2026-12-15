/**
 * My Orders Screen - order list with status tabs
 */

import React, { useEffect, useState, useCallback } from 'react';
import {
  StyleSheet,
  View,
  Text,
  FlatList,
  Pressable,
  RefreshControl,
} from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Ionicons from '@expo/vector-icons/Ionicons';
import Animated, { FadeInDown } from 'react-native-reanimated';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { ORDER_STATUS } from '@/constants/appConstants';
import { useTheme } from '@/hooks/use-theme';
import { useLanguage } from '@/context/LanguageContext';
import { orderService, type Order } from '@/services/orderService';
import { OrderCard } from '@/components/OrderCard';
import { LoadingSpinner } from '@/components/ui/LoadingSpinner';
import { LinearProgressBar } from '@/components/ui/LinearProgressBar';

export default function OrdersScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { t } = useLanguage();

  const statusTabs = [
    { key: '', label: t('order.statusAll') },
    { key: ORDER_STATUS.CHO_XAC_NHAN, label: t('order.statusPending') },
    { key: ORDER_STATUS.DANG_GIAO, label: t('order.statusShipping') },
    { key: ORDER_STATUS.HOAN_THANH, label: t('order.statusCompleted') },
    { key: ORDER_STATUS.DA_HUY, label: t('order.statusCancelled') },
  ];

  const [orders, setOrders] = useState<Order[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [activeTab, setActiveTab] = useState('');

  const loadOrders = useCallback(
    async (status?: string) => {
      try {
        const data = await orderService.getMyOrders(status || undefined);
        setOrders(data || []);
      } catch (error) {
        console.warn('Failed to load orders:', error);
        setOrders([]);
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    []
  );

  useEffect(() => {
    setLoading(true);
    loadOrders(activeTab);
  }, [activeTab, loadOrders]);

  const onRefresh = useCallback(() => {
    setRefreshing(true);
    loadOrders(activeTab);
  }, [activeTab, loadOrders]);

  return (
    <View style={[styles.container, { backgroundColor: theme.background, paddingTop: insets.top }]}>
      {/* Header */}
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="arrow-back" size={24} color={theme.text} />
        </Pressable>
        <Text style={[styles.title, { color: theme.text }]}>{t('order.title')}</Text>
        <View style={{ width: 24 }} />
      </View>

      {/* Status Tabs */}
      <View style={styles.tabsWrapper}>
        <FlatList
          data={statusTabs}
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.tabsContainer}
          keyExtractor={(item) => item.key}
          renderItem={({ item }) => {
            const isActive = activeTab === item.key;
            return (
              <Pressable
                style={[
                  styles.tab,
                  {
                    backgroundColor: isActive ? Brand.primary : theme.surfaceElevated,
                    borderColor: isActive ? Brand.primary : theme.border,
                  },
                ]}
                onPress={() => setActiveTab(item.key)}
              >
                <Text
                  style={[
                    styles.tabText,
                    { color: isActive ? '#FFFFFF' : theme.textSecondary },
                  ]}
                >
                  {item.label}
                </Text>
              </Pressable>
            );
          }}
        />
        <LinearProgressBar loading={loading && !refreshing} height={2.5} color={Brand.primary} />
      </View>

      {/* Orders List */}
      {loading && orders.length === 0 ? (
        <View style={styles.initialLoadingContainer}>
          <LoadingSpinner size={32} />
        </View>
      ) : (
        <FlatList
          data={orders}
          keyExtractor={(item) => item.id}
          renderItem={({ item, index }) => (
            <Animated.View entering={FadeInDown.delay(index * 60).duration(400)}>
              <OrderCard order={item} />
            </Animated.View>
          )}
          contentContainerStyle={styles.listContent}
          showsVerticalScrollIndicator={false}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={onRefresh}
              tintColor={Brand.primary}
            />
          }
          ListEmptyComponent={
            <View style={styles.emptyContainer}>
              <Ionicons name="cube-outline" size={48} color={theme.textTertiary} />
              <Text style={[styles.emptyText, { color: theme.textSecondary }]}>
                {t('common.empty')}
              </Text>
              <Pressable
                style={styles.shopBtn}
                onPress={() => router.push('/shop' as any)}
              >
                <Text style={styles.shopBtnText}>{t('home.exploreNow')}</Text>
              </Pressable>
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
    paddingVertical: Spacing.two + 4,
  },
  title: {
    fontSize: FontSizes.lg,
    fontWeight: FontWeights.bold,
  },
  tabsWrapper: {
    marginBottom: Spacing.one,
  },
  tabsContainer: {
    paddingHorizontal: Spacing.three,
    gap: Spacing.two,
    paddingTop: Spacing.one,
    paddingBottom: Spacing.two,
    alignItems: 'center',
  },
  tab: {
    paddingHorizontal: Spacing.three + 2,
    paddingVertical: 7,
    minHeight: 34,
    borderRadius: BorderRadius.full,
    borderWidth: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  tabText: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.semibold,
    includeFontPadding: false,
    textAlignVertical: 'center',
    lineHeight: 18,
  },
  initialLoadingContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingVertical: Spacing.seven,
  },
  listContent: {
    paddingHorizontal: Spacing.three,
    paddingTop: Spacing.one,
    paddingBottom: 100,
  },
  emptyContainer: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: Spacing.seven,
    gap: Spacing.three,
  },
  emptyText: {
    fontSize: FontSizes.base,
  },
  shopBtn: {
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.four,
    paddingVertical: Spacing.two + 4,
    borderRadius: BorderRadius.full,
  },
  shopBtnText: {
    color: '#FFFFFF',
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
});
