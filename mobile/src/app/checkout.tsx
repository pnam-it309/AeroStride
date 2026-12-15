/**
 * Checkout Screen - Order placement form
 */

import React, { useEffect, useRef, useState } from 'react';
import {
  StyleSheet,
  View,
  Text,
  FlatList,
  ScrollView,
  Pressable,
  Modal,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { useRouter } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Ionicons from '@expo/vector-icons/Ionicons';
import { openAuthSessionAsync } from 'expo-web-browser';
import { createURL } from 'expo-linking';
import { Brand, FontSizes, FontWeights, Spacing, BorderRadius } from '@/constants/theme';
import { useTheme } from '@/hooks/use-theme';
import { useCart } from '@/context/CartContext';
import { useAuth } from '@/context/AuthContext';
import { useFeedback } from '@/context/FeedbackContext';
import { useLanguage } from '@/context/LanguageContext';
import { createCheckoutIdempotencyKey, orderService, type Voucher } from '@/services/orderService';
import { buildCheckoutPayload, shouldClearCartAfterCheckout } from '@/utils/checkoutUtils';
import { profileService, type CustomerAddress } from '@/services/profileService';
import { getApiErrorMessage } from '@/services/apiClient';
import { FormField } from '@/components/ui/FormField';
import { AddressInputGroup, type AddressData } from '@/components/ui/AddressInputGroup';
import {
  formatCurrency,
  formatVoucherValue,
  calculateVoucherDiscount,
} from '@/utils/format';

const FREE_SHIP_THRESHOLD = 500_000;
const SHIPPING_FEE = 30_000;

export default function CheckoutScreen() {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { items, cartTotal, clearCart } = useCart();
  const { isAuthenticated, isLoading: authLoading } = useAuth();
  const { showToast, confirm } = useFeedback();
  const { t } = useLanguage();
  const checkoutAttemptRef = useRef<{ signature: string; key: string }>({ signature: '', key: '' });

  const [tenNguoiNhan, setTenNguoiNhan] = useState('');
  const [soDienThoai, setSoDienThoai] = useState('');
  const [addressData, setAddressData] = useState<AddressData>({
    tinhThanh: '',
    quanHuyen: '',
    phuongXa: '',
    diaChiChiTiet: '',
    fullAddress: '',
  });
  const [initialProfileAddress, setInitialProfileAddress] = useState<{
    tinhThanh?: string;
    quanHuyen?: string;
    phuongXa?: string;
    diaChiChiTiet?: string;
    fullAddress?: string;
  }>({});
  const [ghiChu, setGhiChu] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('COD');
  const [loading, setLoading] = useState(false);

  const [vouchers, setVouchers] = useState<Voucher[]>([]);
  const [selectedVoucher, setSelectedVoucher] = useState<Voucher | null>(null);
  const [voucherModal, setVoucherModal] = useState(false);

  const [savedAddresses, setSavedAddresses] = useState<CustomerAddress[]>([]);
  const [addressModal, setAddressModal] = useState(false);
  const [addressGroupKey, setAddressGroupKey] = useState(0);

  // Require authentication for checkout (BE requires ROLE_KHACH_HANG)
  const authPromptShown = useRef(false);
  useEffect(() => {
    if (!authLoading && !isAuthenticated && !authPromptShown.current) {
      authPromptShown.current = true;
      void confirm({
        title: t('order.loginRequiredTitle'),
        message: t('order.loginRequiredCheckout'),
        confirmText: t('auth.login'),
        cancelText: t('common.later'),
      }).then((confirmed) => {
        if (confirmed) router.replace('/login');
        else router.back();
      });
    }
  }, [authLoading, isAuthenticated, router, confirm, t]);

  // Prefill delivery info from profile & saved addresses
  useEffect(() => {
    if (!isAuthenticated) return;
    Promise.all([
      profileService.getMyProfile().catch(() => null),
      profileService.getAddresses().catch(() => [] as CustomerAddress[]),
    ]).then(([p, addrList]) => {
      setSavedAddresses(addrList);
      if (p) {
        setTenNguoiNhan((prev) => prev || p.ten || '');
        setSoDienThoai((prev) => prev || p.sdt || '');
      }
      const defaultAddr = addrList.find((a) => a.laMacDinh) || addrList[0];
      if (defaultAddr) {
        const addr = [
          defaultAddr.diaChiChiTiet,
          defaultAddr.phuongXa,
          defaultAddr.quanHuyen,
          defaultAddr.tinhThanh,
        ]
          .filter(Boolean)
          .join(', ');
        setInitialProfileAddress({
          tinhThanh: defaultAddr.tinhThanh,
          quanHuyen: defaultAddr.quanHuyen,
          phuongXa: defaultAddr.phuongXa,
          diaChiChiTiet: defaultAddr.diaChiChiTiet,
          fullAddress: addr,
        });
        setAddressGroupKey((k) => k + 1);
      } else if (p) {
        const addr = [p.diaChiChiTiet, p.phuongXa, p.quanHuyen, p.tinhThanh]
          .filter(Boolean)
          .join(', ');
        setInitialProfileAddress({
          tinhThanh: p.tinhThanh,
          quanHuyen: p.quanHuyen,
          phuongXa: p.phuongXa,
          diaChiChiTiet: p.diaChiChiTiet,
          fullAddress: addr,
        });
        setAddressGroupKey((k) => k + 1);
      }
    });
  }, [isAuthenticated]);

  const handleSelectSavedAddress = (addr: CustomerAddress) => {
    const full = [addr.diaChiChiTiet, addr.phuongXa, addr.quanHuyen, addr.tinhThanh]
      .filter(Boolean)
      .join(', ');
    setInitialProfileAddress({
      tinhThanh: addr.tinhThanh,
      quanHuyen: addr.quanHuyen,
      phuongXa: addr.phuongXa,
      diaChiChiTiet: addr.diaChiChiTiet,
      fullAddress: full,
    });
    setAddressGroupKey((k) => k + 1);
    setAddressModal(false);
  };

  // Load available vouchers for the current cart total
  useEffect(() => {
    if (!isAuthenticated || cartTotal <= 0) return;
    orderService
      .getAvailableVouchers(cartTotal)
      .then(setVouchers)
      .catch(() => setVouchers([]));
  }, [isAuthenticated, cartTotal]);

  const shippingFee = cartTotal >= FREE_SHIP_THRESHOLD ? 0 : SHIPPING_FEE;
  const discount = calculateVoucherDiscount(selectedVoucher, cartTotal);
  const total = Math.max(cartTotal + shippingFee - discount, 0);

  const handleSelectVoucher = (v: Voucher | null) => {
    setSelectedVoucher(v);
    setVoucherModal(false);
  };

  const handleCheckout = async () => {
    if (!tenNguoiNhan.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errRecipient') });
      return;
    }
    if (!soDienThoai.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errPhone') });
      return;
    }
    if (!addressData.tinhThanh) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errProvince') });
      return;
    }
    if (!addressData.quanHuyen) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errDistrict') });
      return;
    }
    if (!addressData.phuongXa) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errWard') });
      return;
    }
    if (!addressData.diaChiChiTiet.trim()) {
      showToast({ type: 'error', title: t('common.errorTitle'), message: t('order.errStreet') });
      return;
    }

    setLoading(true);
    try {
      const request = buildCheckoutPayload({
        items,
        tenNguoiNhan,
        soDienThoai,
        address: addressData,
        idPhieuGiamGia: selectedVoucher?.id,
        phuongThucThanhToan: paymentMethod,
        ghiChu,
      });

      const signature = JSON.stringify(request);
      if (checkoutAttemptRef.current.signature !== signature || !checkoutAttemptRef.current.key) {
        checkoutAttemptRef.current = {
          signature,
          key: createCheckoutIdempotencyKey(),
        };
      }

      const order = await orderService.checkout(request, checkoutAttemptRef.current.key);
      checkoutAttemptRef.current = { signature: '', key: '' };

      if (shouldClearCartAfterCheckout(paymentMethod, order.trangThai)) {
        clearCart();
        await showSuccess();
      } else {
        await handleVnPay(order.id);
      }
    } catch (error: any) {
      const message = getApiErrorMessage(error, t('order.checkoutFailed'));
      showToast({ type: 'error', title: t('common.errorTitle'), message });
    } finally {
      setLoading(false);
    }
  };

  const handleVnPay = async (orderId: string) => {
    try {
      const returnUrl = createURL(`/orders/${orderId}`);
      const payUrl = await orderService.createVnPayUrl(orderId, returnUrl);
      const authResult = await openAuthSessionAsync(payUrl, returnUrl);
      if (authResult.type === 'success' && authResult.url?.includes('vnpay=success')) {
        clearCart();
        showToast({
          type: 'success',
          title: t('common.successTitle'),
          message: t('order.vnpaySuccessMessage'),
        });
      } else {
        showToast({
          type: 'warning',
          title: t('order.paymentTitle'),
          message: t('order.vnpayDeferredMessage'),
          duration: 4000,
        });
      }
    } catch {
      showToast({
        type: 'warning',
        title: t('order.paymentTitle'),
        message: t('order.vnpayDeferredMessage'),
        duration: 4000,
      });
    } finally {
      router.dismissAll();
      router.replace(`/orders/${orderId}` as any);
    }
  };

  const showSuccess = async () => {
    const viewOrders = await confirm({
      title: t('order.orderSuccessTitle'),
      message: t('order.orderSuccessMessage'),
      confirmText: t('order.viewOrdersBtn'),
      cancelText: t('order.continueShoppingBtn'),
    });
    router.dismissAll();
    if (viewOrders) router.push('/orders');
  };

  return (
    <View style={[styles.container, { backgroundColor: theme.background }]}>
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        style={{ flex: 1 }}
      >
        <ScrollView
          contentContainerStyle={[styles.scrollContent, { paddingTop: insets.top + Spacing.two }]}
          showsVerticalScrollIndicator={false}
          keyboardShouldPersistTaps="handled"
        >
          {/* Header */}
          <View style={styles.header}>
            <Pressable onPress={() => router.back()} hitSlop={12}>
              <Ionicons name="close" size={24} color={theme.text} />
            </Pressable>
            <Text style={[styles.title, { color: theme.text }]}>{t('order.checkoutTitle')}</Text>
            <View style={{ width: 24 }} />
          </View>

          {/* Delivery Info */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={[styles.sectionHeader, { justifyContent: 'space-between' }]}>
              <View style={{ flexDirection: 'row', alignItems: 'center', gap: Spacing.two }}>
                <Ionicons name="location-outline" size={20} color={Brand.primary} />
                <Text style={[styles.sectionTitle, { color: theme.text }]}>
                  {t('order.deliveryInfo')}
                </Text>
              </View>
              {savedAddresses.length > 0 && (
                <Pressable
                  style={styles.savedAddrBtn}
                  onPress={() => setAddressModal(true)}
                >
                  <Ionicons name="bookmarks-outline" size={14} color={Brand.primary} />
                  <Text style={[styles.savedAddrBtnText, { color: Brand.primary }]}>
                    {t('order.chooseFromAddressBook')}
                  </Text>
                </Pressable>
              )}
            </View>

            <FormField
              label={t('order.recipientName')}
              value={tenNguoiNhan}
              onChangeText={setTenNguoiNhan}
              placeholder={t('order.recipientPlaceholder')}
              icon="person-outline"
            />

            <FormField
              label={t('order.phoneLabel')}
              value={soDienThoai}
              onChangeText={setSoDienThoai}
              placeholder="0901234567"
              keyboardType="phone-pad"
              icon="call-outline"
            />

            <AddressInputGroup
              key={addressGroupKey}
              initialTinhThanh={initialProfileAddress.tinhThanh}
              initialQuanHuyen={initialProfileAddress.quanHuyen}
              initialPhuongXa={initialProfileAddress.phuongXa}
              initialDiaChiChiTiet={initialProfileAddress.diaChiChiTiet}
              initialFullAddress={initialProfileAddress.fullAddress}
              onChange={setAddressData}
            />

            <FormField
              label={t('order.noteLabel')}
              value={ghiChu}
              onChangeText={setGhiChu}
              placeholder={t('order.notePlaceholder')}
              multiline
              numberOfLines={2}
              icon="create-outline"
            />
          </View>

          {/* Voucher */}
          <Pressable
            style={[styles.section, styles.voucherRow, { backgroundColor: theme.surface, borderColor: theme.border }]}
            onPress={() => setVoucherModal(true)}
          >
            <Ionicons name="pricetag-outline" size={20} color={Brand.accent} />
            <View style={{ flex: 1 }}>
              <Text style={[styles.sectionTitle, { color: theme.text }]}>{t('order.voucherCode')}</Text>
              {selectedVoucher ? (
                <Text style={[styles.voucherSelected, { color: Brand.success }]} numberOfLines={1}>
                  {selectedVoucher.ma} · {formatVoucherValue(selectedVoucher)}
                </Text>
              ) : (
                <Text style={[styles.voucherHint, { color: theme.textTertiary }]}>
                  {vouchers.length > 0 ? t('order.voucherAvailableCount', { count: vouchers.length }) : t('order.voucherUnavailable')}
                </Text>
              )}
            </View>
            <Ionicons name="chevron-forward" size={18} color={theme.textTertiary} />
          </Pressable>

          {/* Payment Method */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.sectionHeader}>
              <Ionicons name="card-outline" size={20} color={Brand.primary} />
              <Text style={[styles.sectionTitle, { color: theme.text }]}>
                {t('order.paymentMethodTitle')}
              </Text>
            </View>

            {[
              { key: 'COD', label: t('order.paymentCod'), icon: 'cash-outline' as const },
              { key: 'VNPAY', label: t('order.paymentVnpay'), icon: 'card-outline' as const },
            ].map((method) => {
              const isActive = paymentMethod === method.key;
              return (
                <Pressable
                  key={method.key}
                  style={[
                    styles.paymentOption,
                    {
                      borderColor: isActive ? Brand.primary : theme.border,
                      backgroundColor: isActive ? Brand.primary + '08' : 'transparent',
                    },
                  ]}
                  onPress={() => setPaymentMethod(method.key)}
                >
                  <Ionicons
                    name={method.icon}
                    size={20}
                    color={isActive ? Brand.primary : theme.textSecondary}
                  />
                  <Text
                    style={[
                      styles.paymentLabel,
                      { color: isActive ? Brand.primary : theme.text },
                    ]}
                  >
                    {method.label}
                  </Text>
                  <View
                    style={[
                      styles.radio,
                      {
                        borderColor: isActive ? Brand.primary : theme.textTertiary,
                      },
                    ]}
                  >
                    {isActive && <View style={styles.radioInner} />}
                  </View>
                </Pressable>
              );
            })}
          </View>

          {/* Order Summary */}
          <View style={[styles.section, { backgroundColor: theme.surface, borderColor: theme.border }]}>
            <View style={styles.sectionHeader}>
              <Ionicons name="receipt-outline" size={20} color={Brand.primary} />
              <Text style={[styles.sectionTitle, { color: theme.text }]}>
                {t('order.orderSummaryTitle', { count: items.length })}
              </Text>
            </View>

            <View style={styles.summaryRow}>
              <Text style={[styles.summaryLabel, { color: theme.textSecondary }]}>{t('cart.subtotal')}</Text>
              <Text style={[styles.summaryValue, { color: theme.text }]}>
                {formatCurrency(cartTotal)}
              </Text>
            </View>
            <View style={styles.summaryRow}>
              <Text style={[styles.summaryLabel, { color: theme.textSecondary }]}>
                {t('cart.shippingFee')}
              </Text>
              <Text style={[styles.summaryValue, { color: shippingFee === 0 ? Brand.success : theme.text }]}>
                {shippingFee === 0 ? t('cart.freeShipping') : formatCurrency(shippingFee)}
              </Text>
            </View>
            {discount > 0 && (
              <View style={styles.summaryRow}>
                <Text style={[styles.summaryLabel, { color: theme.textSecondary }]}>{t('cart.discount')}</Text>
                <Text style={[styles.summaryValue, { color: Brand.success }]}>
                  -{formatCurrency(discount)}
                </Text>
              </View>
            )}
            <View style={[styles.totalRow, { borderTopColor: theme.border }]}>
              <Text style={[styles.totalLabel, { color: theme.text }]}>{t('cart.total')}</Text>
              <Text style={[styles.totalValue, { color: Brand.primary }]}>
                {formatCurrency(total)}
              </Text>
            </View>
          </View>

          <View style={{ height: 100 }} />
        </ScrollView>
      </KeyboardAvoidingView>

      {/* Bottom Submit */}
      <View
        style={[
          styles.bottomBar,
          {
            backgroundColor: theme.surface,
            borderTopColor: theme.border,
            paddingBottom: Math.max(insets.bottom, Platform.OS === 'android' ? 14 : 8) + Spacing.two,
          },
        ]}
      >
        <View style={styles.bottomInfo}>
          <Text style={[styles.bottomLabel, { color: theme.textSecondary }]}>{t('order.totalPayment')}</Text>
          <Text style={[styles.bottomTotal, { color: Brand.primary }]}>{formatCurrency(total)}</Text>
        </View>
        <Pressable
          style={({ pressed }) => [
            styles.submitBtn,
            { opacity: loading || pressed ? 0.7 : 1 },
          ]}
          onPress={handleCheckout}
          disabled={loading}
        >
          <Text style={styles.submitText}>
            {loading ? t('common.processing') : t('order.confirmOrderBtn')}
          </Text>
        </Pressable>
      </View>

      {/* Voucher Picker Modal */}
      <Modal
        visible={voucherModal}
        transparent
        animationType="slide"
        onRequestClose={() => setVoucherModal(false)}
      >
        <Pressable style={styles.modalOverlay} onPress={() => setVoucherModal(false)}>
          <Pressable
            style={[styles.modalSheet, { backgroundColor: theme.surfaceElevated, paddingBottom: insets.bottom + Spacing.three }]}
            onPress={(e) => e.stopPropagation()}
          >
            <View style={styles.modalHeader}>
              <Text style={[styles.modalTitle, { color: theme.text }]}>{t('order.selectVoucher')}</Text>
              <Pressable onPress={() => setVoucherModal(false)} hitSlop={12}>
                <Ionicons name="close" size={22} color={theme.textSecondary} />
              </Pressable>
            </View>

            <FlatList
              data={vouchers}
              keyExtractor={(item) => item.id}
              style={{ maxHeight: 360 }}
              ListHeaderComponent={
                <Pressable
                  style={[styles.voucherItem, { borderColor: theme.border }]}
                  onPress={() => handleSelectVoucher(null)}
                >
                  <Ionicons
                    name={selectedVoucher ? 'ellipse-outline' : 'checkmark-circle'}
                    size={20}
                    color={selectedVoucher ? theme.textTertiary : Brand.primary}
                  />
                  <Text style={[styles.voucherItemText, { color: theme.text }]}>{t('order.noVoucher')}</Text>
                </Pressable>
              }
              renderItem={({ item }) => {
                const active = selectedVoucher?.id === item.id;
                return (
                  <Pressable
                    style={[styles.voucherItem, { borderColor: active ? Brand.primary : theme.border }]}
                    onPress={() => handleSelectVoucher(item)}
                  >
                    <Ionicons
                      name={active ? 'checkmark-circle' : 'ellipse-outline'}
                      size={20}
                      color={active ? Brand.primary : theme.textTertiary}
                    />
                    <View style={{ flex: 1 }}>
                      <Text style={[styles.voucherItemText, { color: theme.text }]}>
                        {item.ma} · {formatVoucherValue(item)}
                      </Text>
                      {item.donHangToiThieu ? (
                        <Text style={[styles.voucherItemCond, { color: theme.textTertiary }]}>
                          {t('order.minOrderLabel', { amount: formatCurrency(item.donHangToiThieu) })}
                        </Text>
                      ) : null}
                    </View>
                  </Pressable>
                );
              }}
              ListEmptyComponent={
                <Text style={[styles.voucherEmpty, { color: theme.textSecondary }]}>
                  {t('order.noVoucherForOrder')}
                </Text>
              }
            />
          </Pressable>
        </Pressable>
      </Modal>

      {/* Saved Address Picker Modal */}
      <Modal
        visible={addressModal}
        transparent
        animationType="slide"
        onRequestClose={() => setAddressModal(false)}
      >
        <Pressable style={styles.modalOverlay} onPress={() => setAddressModal(false)}>
          <Pressable
            style={[styles.modalSheet, { backgroundColor: theme.surfaceElevated, paddingBottom: insets.bottom + Spacing.three }]}
            onPress={(e) => e.stopPropagation()}
          >
            <View style={styles.modalHeader}>
              <Text style={[styles.modalTitle, { color: theme.text }]}>{t('address.savedModalTitle')}</Text>
              <Pressable onPress={() => setAddressModal(false)} hitSlop={12}>
                <Ionicons name="close" size={22} color={theme.textSecondary} />
              </Pressable>
            </View>

            <FlatList
              data={savedAddresses}
              keyExtractor={(item) => item.id}
              style={{ maxHeight: 360 }}
              renderItem={({ item }) => {
                const full = [item.diaChiChiTiet, item.phuongXa, item.quanHuyen, item.tinhThanh]
                  .filter(Boolean)
                  .join(', ');
                return (
                  <Pressable
                    style={[styles.voucherItem, { borderColor: item.laMacDinh ? Brand.primary : theme.border }]}
                    onPress={() => handleSelectSavedAddress(item)}
                  >
                    <Ionicons
                      name={item.laMacDinh ? 'location' : 'location-outline'}
                      size={20}
                      color={item.laMacDinh ? Brand.primary : theme.textSecondary}
                    />
                    <View style={{ flex: 1 }}>
                      <Text style={[styles.voucherItemText, { color: theme.text }]}>{full}</Text>
                      {item.laMacDinh && (
                        <Text style={[styles.voucherItemCond, { color: Brand.primary }]}>
                          {t('address.defaultBadge')}
                        </Text>
                      )}
                    </View>
                  </Pressable>
                );
              }}
              ListEmptyComponent={
                <Text style={[styles.voucherEmpty, { color: theme.textSecondary }]}>
                  {t('address.emptySaved')}
                </Text>
              }
            />
          </Pressable>
        </Pressable>
      </Modal>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1 },
  scrollContent: { paddingBottom: 20 },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: Spacing.three,
    paddingBottom: Spacing.three,
  },
  title: {
    fontSize: FontSizes.lg,
    fontWeight: FontWeights.bold,
  },
  section: {
    marginHorizontal: Spacing.three,
    borderRadius: BorderRadius.lg,
    borderWidth: 1,
    padding: Spacing.three,
    marginBottom: Spacing.two,
  },
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.two,
    marginBottom: Spacing.three,
  },
  sectionTitle: {
    fontSize: FontSizes.base,
    fontWeight: FontWeights.bold,
  },
  savedAddrBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: Spacing.two,
    paddingVertical: 4,
    borderRadius: BorderRadius.sm,
    backgroundColor: Brand.primary + '14',
  },
  savedAddrBtnText: {
    fontSize: FontSizes.xs,
    fontWeight: FontWeights.semibold,
  },
  voucherRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.two,
  },
  voucherSelected: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
    marginTop: 2,
  },
  voucherHint: {
    fontSize: FontSizes.xs,
    marginTop: 2,
  },
  inputGroup: {
    marginBottom: Spacing.three,
    gap: Spacing.one + 2,
  },
  label: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
  },
  input: {
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    paddingHorizontal: Spacing.three,
    paddingVertical: Spacing.two + 2,
    fontSize: FontSizes.base,
  },
  multilineInput: {
    minHeight: 60,
    textAlignVertical: 'top',
  },
  paymentOption: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: Spacing.three,
    borderRadius: BorderRadius.md,
    borderWidth: 1,
    marginBottom: Spacing.two,
    gap: Spacing.two,
  },
  paymentLabel: {
    flex: 1,
    fontSize: FontSizes.base,
    fontWeight: FontWeights.medium,
  },
  radio: {
    width: 20,
    height: 20,
    borderRadius: 10,
    borderWidth: 2,
    justifyContent: 'center',
    alignItems: 'center',
  },
  radioInner: {
    width: 10,
    height: 10,
    borderRadius: 5,
    backgroundColor: Brand.primary,
  },
  summaryRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginBottom: Spacing.two,
  },
  summaryLabel: {
    fontSize: FontSizes.sm,
  },
  summaryValue: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
  },
  totalRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    borderTopWidth: 1,
    paddingTop: Spacing.two + 2,
    marginTop: Spacing.one,
  },
  totalLabel: {
    fontSize: FontSizes.md,
    fontWeight: FontWeights.bold,
  },
  totalValue: {
    fontSize: FontSizes.xl,
    fontWeight: FontWeights.extrabold,
  },
  bottomBar: {
    position: 'absolute',
    bottom: 0,
    left: 0,
    right: 0,
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: Spacing.three,
    paddingTop: Spacing.three,
    borderTopWidth: 1,
    gap: Spacing.three,
  },
  bottomInfo: {
    flex: 1,
    gap: 2,
  },
  bottomLabel: {
    fontSize: FontSizes.xs,
  },
  bottomTotal: {
    fontSize: FontSizes.lg,
    fontWeight: FontWeights.extrabold,
  },
  submitBtn: {
    backgroundColor: Brand.primary,
    paddingHorizontal: Spacing.four,
    paddingVertical: Spacing.three,
    borderRadius: BorderRadius.lg,
  },
  submitText: {
    color: '#FFFFFF',
    fontSize: FontSizes.base,
    fontWeight: FontWeights.bold,
  },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.4)',
    justifyContent: 'flex-end',
  },
  modalSheet: {
    borderTopLeftRadius: BorderRadius.xl,
    borderTopRightRadius: BorderRadius.xl,
    padding: Spacing.three,
  },
  modalHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: Spacing.three,
  },
  modalTitle: {
    fontSize: FontSizes.md,
    fontWeight: FontWeights.bold,
  },
  voucherItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: Spacing.two,
    borderWidth: 1,
    borderRadius: BorderRadius.md,
    padding: Spacing.three,
    marginBottom: Spacing.two,
  },
  voucherItemText: {
    fontSize: FontSizes.sm,
    fontWeight: FontWeights.medium,
  },
  voucherItemCond: {
    fontSize: FontSizes.xs,
    marginTop: 2,
  },
  voucherEmpty: {
    fontSize: FontSizes.sm,
    textAlign: 'center',
    paddingVertical: Spacing.four,
  },
});
