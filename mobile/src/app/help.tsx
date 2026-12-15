/**
 * Help / Support Center Screen
 */

import React, { useState } from 'react';
import { StyleSheet, View, Text, ScrollView, Pressable, Linking } from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useLanguage } from '@/context/LanguageContext';

export default function HelpScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { t } = useLanguage();
  const [openIndex, setOpenIndex] = useState<number | null>(0);

  const faqs = [
    { q: t('help.faq1Q'), a: t('help.faq1A') },
    { q: t('help.faq2Q'), a: t('help.faq2A') },
    { q: t('help.faq3Q'), a: t('help.faq3A') },
    { q: t('help.faq4Q'), a: t('help.faq4A') },
  ];

  return (
    <View style={[styles.container, { backgroundColor: theme.background }]}>
      <View style={[styles.header, { paddingTop: insets.top + Spacing.two }]}>
        <Pressable onPress={() => router.back()} hitSlop={12}>
          <Ionicons name="arrow-back" size={24} color={theme.text} />
        </Pressable>
        <Text style={[styles.title, { color: theme.text }]}>{t('help.title')}</Text>
        <View style={{ width: 24 }} />
      </View>

      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={{ padding: Spacing.three, paddingBottom: insets.bottom + 40 }}
      >
        <Text style={[styles.sectionLabel, { color: theme.textSecondary }]}>
          {t('help.faqHeading')}
        </Text>
        <View style={[styles.card, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          {faqs.map((faq, i) => {
            const open = openIndex === i;
            return (
              <Pressable
                key={faq.q}
                style={[styles.faqItem, i > 0 && { borderTopColor: theme.borderLight, borderTopWidth: 1 }]}
                onPress={() => setOpenIndex(open ? null : i)}
              >
                <View style={styles.faqQuestion}>
                  <Text style={[styles.faqQ, { color: theme.text }]}>{faq.q}</Text>
                  <Ionicons
                    name={open ? 'chevron-up' : 'chevron-down'}
                    size={18}
                    color={theme.textTertiary}
                  />
                </View>
                {open && <Text style={[styles.faqA, { color: theme.textSecondary }]}>{faq.a}</Text>}
              </Pressable>
            );
          })}
        </View>

        <Text style={[styles.sectionLabel, { color: theme.textSecondary, marginTop: Spacing.four }]}>
          {t('help.contactHeading')}
        </Text>
        <View style={[styles.card, { backgroundColor: theme.surface, borderColor: theme.border }]}>
          <Pressable
            style={styles.contactRow}
            onPress={() => Linking.openURL('tel:19006868')}
          >
            <View style={[styles.contactIcon, { backgroundColor: Brand.success + '15' }]}>
              <Ionicons name="call-outline" size={18} color={Brand.success} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={[styles.contactLabel, { color: theme.text }]}>{t('help.hotlineLabel')}</Text>
              <Text style={[styles.contactValue, { color: theme.textSecondary }]}>
                {t('help.hotlineValue')}
              </Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color={theme.textTertiary} />
          </Pressable>
          <Pressable
            style={[styles.contactRow, { borderTopColor: theme.borderLight, borderTopWidth: 1 }]}
            onPress={() => Linking.openURL('mailto:support@aerostride.me')}
          >
            <View style={[styles.contactIcon, { backgroundColor: Brand.info + '15' }]}>
              <Ionicons name="mail-outline" size={18} color={Brand.info} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={[styles.contactLabel, { color: theme.text }]}>{t('help.emailLabel')}</Text>
              <Text style={[styles.contactValue, { color: theme.textSecondary }]}>
                {t('help.emailValue')}
              </Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color={theme.textTertiary} />
          </Pressable>
        </View>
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
    paddingBottom: Spacing.three,
  },
  title: { fontSize: FontSizes.lg, fontWeight: FontWeights.bold },
  sectionLabel: {
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
    letterSpacing: 1,
    marginBottom: Spacing.two,
    paddingLeft: Spacing.one,
  },
  card: { borderRadius: BorderRadius.lg, borderWidth: 1, overflow: 'hidden' },
  faqItem: { padding: Spacing.three },
  faqQuestion: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: Spacing.two },
  faqQ: { flex: 1, fontSize: FontSizes.sm, fontWeight: FontWeights.semibold },
  faqA: { fontSize: FontSizes.sm, lineHeight: 20, marginTop: Spacing.two },
  contactRow: { flexDirection: 'row', alignItems: 'center', gap: Spacing.three, padding: Spacing.three },
  contactIcon: {
    width: 36,
    height: 36,
    borderRadius: BorderRadius.md,
    justifyContent: 'center',
    alignItems: 'center',
  },
  contactLabel: { fontSize: FontSizes.base, fontWeight: FontWeights.medium },
  contactValue: { fontSize: FontSizes.sm, marginTop: 2 },
});
