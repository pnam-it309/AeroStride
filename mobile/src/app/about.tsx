/**
 * About AeroStride Screen
 */

import React from 'react';
import { StyleSheet, View, Text, ScrollView, Pressable } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useLanguage } from '@/context/LanguageContext';

export default function AboutScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { t } = useLanguage();

  const features = [
    { icon: 'cube-outline' as const, text: t('about.featureCollection') },
    { icon: 'flash-outline' as const, text: t('about.featureRealtime') },
    { icon: 'shield-checkmark-outline' as const, text: t('about.featurePayment') },
    { icon: 'pricetags-outline' as const, text: t('about.featureVouchers') },
  ];

  return (
    <View style={[styles.container, { backgroundColor: theme.background }]}>
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={{ paddingBottom: insets.bottom + 40 }}
      >
        <LinearGradient
          colors={['#0B1120', '#152238', '#1E3A5F']}
          style={[styles.header, { paddingTop: insets.top + Spacing.two }]}
        >
          <View style={styles.headerBar}>
            <Pressable onPress={() => router.back()} hitSlop={12}>
              <Ionicons name="arrow-back" size={24} color="#FFFFFF" />
            </Pressable>
            <Text style={styles.headerTitle}>{t('about.title')}</Text>
            <View style={{ width: 24 }} />
          </View>
          <View style={styles.logoCircle}>
            <Ionicons name="footsteps-outline" size={38} color="#FFFFFF" />
          </View>
          <Text style={styles.brand}>AeroStride</Text>
          <Text style={styles.version}>{t('about.version')}</Text>
        </LinearGradient>

        <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          <Text style={[styles.desc, { color: theme.textSecondary }]}>
            {t('about.description')}
          </Text>
        </View>

        <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          <Text style={[styles.sectionTitle, { color: theme.text }]}>{t('about.featuresTitle')}</Text>
          {features.map((f) => (
            <View key={f.text} style={styles.featureRow}>
              <View style={[styles.featureIcon, { backgroundColor: Brand.primary + '15' }]}>
                <Ionicons name={f.icon} size={18} color={Brand.primary} />
              </View>
              <Text style={[styles.featureText, { color: theme.text }]}>{f.text}</Text>
            </View>
          ))}
        </View>

        <Text style={[styles.copyright, { color: theme.textTertiary }]}>
          {t('about.copyright')}
        </Text>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  header: { alignItems: 'center', paddingBottom: Spacing.four, gap: Spacing.half },
  headerBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    width: '100%',
    paddingHorizontal: Spacing.three,
    marginBottom: Spacing.three,
  },
  headerTitle: { color: '#FFFFFF', fontSize: FontSizes.lg, fontWeight: FontWeights.bold },
  logoCircle: {
    width: 72,
    height: 72,
    borderRadius: 36,
    backgroundColor: 'rgba(255,255,255,0.12)',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: Spacing.one,
  },
  brand: { color: '#FFFFFF', fontSize: FontSizes.xl, fontWeight: FontWeights.extrabold },
  version: { color: '#94A3B8', fontSize: FontSizes.sm },
  section: {
    marginHorizontal: Spacing.three,
    marginTop: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.three,
  },
  sectionTitle: { fontSize: FontSizes.base, fontWeight: FontWeights.bold, marginBottom: Spacing.three },
  desc: { fontSize: FontSizes.sm, lineHeight: 22 },
  featureRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.three, marginBottom: Spacing.three },
  featureIcon: {
    width: 36,
    height: 36,
    borderRadius: BorderRadius.md,
    justifyContent: 'center',
    alignItems: 'center',
  },
  featureText: { flex: 1, fontSize: FontSizes.sm },
  copyright: { textAlign: 'center', fontSize: FontSizes.xs, marginTop: Spacing.four },
});
