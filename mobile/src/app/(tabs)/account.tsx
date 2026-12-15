/**
 * Account Screen - Profile, Orders, Settings
 */

import React from 'react';
import { StyleSheet, View, Text, Pressable, ScrollView, Platform } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { LinearGradient } from 'expo-linear-gradient';
import Ionicons from '@expo/vector-icons/Ionicons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { APP_ROLES } from '@/constants/appConstants';
import { useTheme } from '@/hooks/use-theme';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { triggerAppUpdateCheck } from '@/components/UpdateModal';

interface MenuItemProps {
  icon: React.ComponentProps<typeof Ionicons>['name'];
  label: string;
  subtitle?: string;
  onPress: () => void;
  color?: string;
  showBadge?: boolean;
}

function MenuItem({ icon, label, subtitle, onPress, color, showBadge }: MenuItemProps) {
  const theme = useTheme();
  return (
    <Pressable
      style={({ pressed }) => [
        styles.menuItem,
        { backgroundColor: theme.surface, borderColor: theme.border, opacity: pressed ? 0.9 : 1 },
      ]}
      onPress={onPress}
    >
      <View style={[styles.menuIcon, { backgroundColor: (color || Brand.primary) + '15' }]}>
        <Ionicons name={icon} size={20} color={color || Brand.primary} />
      </View>
      <View style={styles.menuContent}>
        <Text style={[styles.menuLabel, { color: theme.text }]}>{label}</Text>
        {subtitle && (
          <Text style={[styles.menuSubtitle, { color: theme.textSecondary }]}>{subtitle}</Text>
        )}
      </View>
      <Ionicons name="chevron-forward" size={18} color={theme.textTertiary} />
    </Pressable>
  );
}

export default function AccountScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { user, isAuthenticated, logout } = useAuth();
  const { confirm } = useFeedback();
  const { locale, setLocale, t } = useLanguage();

  const handleLogout = async () => {
    const confirmed = await confirm({
      title: t('auth.logout'),
      message: t('account.logoutConfirm'),
      confirmText: t('auth.logout'),
      cancelText: t('common.cancel'),
      destructive: true,
    });
    if (confirmed) void logout();
  };

  return (
    <ScrollView
      style={[styles.container, { backgroundColor: theme.background }]}
      contentContainerStyle={{ paddingBottom: Spacing.four }}
      showsVerticalScrollIndicator={false}
    >
      {/* Profile Header */}
      <LinearGradient
        colors={['#0B1120', '#152238', '#1E3A5F']}
        style={[styles.profileHeader, { paddingTop: Math.max(insets.top, Platform.OS === 'android' ? 28 : 0) + Spacing.three }]}
      >
        {isAuthenticated && user ? (
          <>
            <View style={styles.avatarContainer}>
              <LinearGradient
                colors={[Brand.primary, Brand.primaryDark]}
                style={styles.avatar}
              >
                <Text style={styles.avatarText}>
                  {user.username.charAt(0).toUpperCase()}
                </Text>
              </LinearGradient>
            </View>
            <Text style={styles.username}>{user.username}</Text>
            <Text style={styles.role}>
              {user.role === APP_ROLES.CUSTOMER ? t('account.customerRole') : user.role}
            </Text>
            <Pressable
              style={({ pressed }) => [styles.editProfileBtn, { opacity: pressed ? 0.8 : 1 }]}
              onPress={() => router.push('/profile' as any)}
            >
              <Ionicons name="create-outline" size={14} color="#FFFFFF" />
              <Text style={styles.editProfileText}>{t('account.editProfile')}</Text>
            </Pressable>
          </>
        ) : (
          <>
            <View style={styles.avatarContainer}>
              <View style={[styles.avatar, { backgroundColor: 'rgba(255,255,255,0.1)' }]}>
                <Ionicons name="person-outline" size={32} color="#94A3B8" />
              </View>
            </View>
            <Text style={styles.username}>{t('account.guestGreeting')}</Text>
            <Pressable
              style={({ pressed }) => [styles.loginButton, { opacity: pressed ? 0.8 : 1 }]}
              onPress={() => router.push('/login')}
            >
              <Text style={styles.loginButtonText}>{t('auth.login')}</Text>
            </Pressable>
          </>
        )}
      </LinearGradient>

      {/* Menu Items */}
      <View style={styles.menuSection}>
        <Text style={[styles.sectionTitle, { color: theme.textSecondary }]}>{t('account.ordersSection')}</Text>
        <MenuItem
          icon="receipt-outline"
          label={t('order.title')}
          subtitle={t('account.myOrdersSub')}
          onPress={() => {
            if (!isAuthenticated) {
              router.push('/login');
              return;
            }
            router.push('/orders');
          }}
        />
        <MenuItem
          icon="search-outline"
          label={t('order.track')}
          subtitle={t('account.trackOrderSub')}
          onPress={() => router.push('/orders/track' as any)}
          color={Brand.info}
        />
      </View>

      <View style={styles.menuSection}>
        <Text style={[styles.sectionTitle, { color: theme.textSecondary }]}>{t('account.promotionsSection')}</Text>
        <MenuItem
          icon="pricetag-outline"
          label={t('account.vouchersShort')}
          subtitle={t('account.vouchersSub')}
          onPress={() => router.push('/vouchers' as any)}
          color={Brand.accent}
        />
        <MenuItem
          icon="ribbon-outline"
          label={t('account.loyaltyTitle')}
          subtitle={t('account.loyaltySub')}
          onPress={() => router.push('/loyalty' as any)}
          color={Brand.warning}
        />
        <MenuItem
          icon="heart-outline"
          label={t('account.wishlistTitle')}
          subtitle={t('account.wishlistSub')}
          onPress={() => router.push('/favorites' as any)}
          color="#EF4444"
        />
      </View>

      <View style={styles.menuSection}>
        <Text style={[styles.sectionTitle, { color: theme.textSecondary }]}>{t('account.settingsSection')}</Text>
        <View style={[styles.menuItem, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          <View style={[styles.menuIcon, { backgroundColor: Brand.primary + '15' }]}>
            <Ionicons name="language-outline" size={20} color={Brand.primary} />
          </View>
          <View style={styles.menuContent}>
            <Text style={[styles.menuLabel, { color: theme.text }]}>{t('common.language')}</Text>
            <Text style={[styles.menuSubtitle, { color: theme.textSecondary }]}>{t('account.languageSub')}</Text>
          </View>
          <View style={[styles.languageSwitch, { backgroundColor: theme.background, borderColor: theme.border }]}>
            {(['vi', 'en'] as const).map((code) => {
              const active = locale === code;
              return (
                <Pressable
                  key={code}
                  style={[
                    styles.languageChip,
                    active && { backgroundColor: Brand.primary },
                  ]}
                  onPress={() => {
                    void setLocale(code);
                  }}
                >
                  <Text style={[styles.languageChipText, { color: active ? '#FFFFFF' : theme.textSecondary }]}>
                    {code === 'vi' ? t('common.vietnamese') : t('common.english')}
                  </Text>
                </Pressable>
              );
            })}
          </View>
        </View>
        <MenuItem
          icon="chatbubbles-outline"
          label={t('account.chatSupport')}
          subtitle={t('account.chatSupportSub')}
          onPress={() => router.push('/chat' as any)}
          color={Brand.primary}
        />
        <MenuItem
          icon="notifications-outline"
          label={t('account.notifications')}
          subtitle={t('account.notificationsSub')}
          onPress={() => router.push('/notifications' as any)}
          color={Brand.info}
        />
        <MenuItem
          icon="help-circle-outline"
          label={t('account.help')}
          subtitle={t('account.help')}
          onPress={() => router.push('/help' as any)}
          color={Brand.success}
        />
        <MenuItem
          icon="sync-outline"
          label={t('account.checkUpdates')}
          subtitle={t('account.checkUpdatesSub')}
          onPress={() => triggerAppUpdateCheck(true)}
          color={Brand.primary}
        />
        <MenuItem
          icon="information-circle-outline"
          label={t('account.about')}
          subtitle={t('account.versionLabel', { version: '2.0.0' })}
          onPress={() => router.push('/about' as any)}
          color={Brand.warning}
        />
      </View>

      {isAuthenticated && (
        <View style={styles.menuSection}>
          <Pressable
            style={({ pressed }) => [
              styles.logoutButton,
              { borderColor: Brand.error + '40', opacity: pressed ? 0.8 : 1 },
            ]}
            onPress={handleLogout}
          >
            <Ionicons name="log-out-outline" size={20} color={Brand.error} />
            <Text style={[styles.logoutText, { color: Brand.error }]}>{t('auth.logout')}</Text>
          </Pressable>
        </View>
      )}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  profileHeader: {
    alignItems: 'center',
    paddingBottom: Spacing.five,
    gap: Spacing.two,
  },
  avatarContainer: {
    marginBottom: Spacing.one,
  },
  avatar: {
    width: 72,
    height: 72,
    borderRadius: 36,
    justifyContent: 'center',
    alignItems: 'center',
  },
  avatarText: {
    color: '#FFFFFF',
    fontSize: FontSizes['2xl'],
    fontWeight: FontWeights.bold,
  },
  username: {
    color: '#FFFFFF',
    fontSize: FontSizes.xl,
    fontWeight: FontWeights.bold,
  },
  role: {
    color: '#94A3B8',
    fontSize: FontSizes.sm,
  },
  editProfileBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    backgroundColor: 'rgba(255,255,255,0.12)',
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.one + 2,
    borderRadius: BorderRadius.full,
    marginTop: Spacing.one,
  },
  editProfileText: {
    color: '#FFFFFF',
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
  },
  loginButton: {
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.four,
    paddingVertical: Spacing.two,
    borderRadius: BorderRadius.full,
    marginTop: Spacing.one,
  },
  loginButtonText: {
    color: '#FFFFFF',
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
  menuSection: {
    paddingHorizontal: Spacing.three,
    marginTop: Spacing.four,
    gap: Spacing.two,
  },
  sectionTitle: {
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
    textTransform: 'uppercase',
    letterSpacing: 1,
    paddingLeft: Spacing.one,
  },
  menuItem: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    gap: Spacing.three,
  },
  menuIcon: {
    width: 40,
    height: 40,
    borderRadius: BorderRadius.md,
    justifyContent: 'center',
    alignItems: 'center',
  },
  menuContent: {
    flex: 1,
    gap: 2,
  },
  menuLabel: {
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
  menuSubtitle: {
    fontSize: FontSizes.xs,
  },
  languageSwitch: {
    flexDirection: 'row',
    borderRadius: BorderRadius.md,
    borderWidth: 1,
    padding: 2,
    gap: 2,
  },
  languageChip: {
    paddingHorizontal: Spacing.two,
    paddingVertical: 5,
    borderRadius: BorderRadius.sm,
  },
  languageChipText: {
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
  },
  logoutButton: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    gap: Spacing.two,
  },
  logoutText: {
    fontSize: FontSizes.base,
    fontWeight: FontWeights.semibold,
  },
});
