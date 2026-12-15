import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const mobileRoot = path.resolve(path.dirname(new URL(import.meta.url).pathname), '..');
const { vi } = require(path.join(mobileRoot, '.test-dist/i18n/vi.js'));
const { en } = require(path.join(mobileRoot, '.test-dist/i18n/en.js'));

function readMobileFile(relPath) {
  return fs.readFileSync(path.join(mobileRoot, relPath), 'utf8');
}

function collectKeyPaths(obj, prefix = '') {
  const keys = [];
  for (const [k, v] of Object.entries(obj)) {
    const full = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      keys.push(...collectKeyPaths(v, full));
    } else {
      keys.push(full);
    }
  }
  return keys.sort();
}

function getByPath(obj, dotPath) {
  return dotPath.split('.').reduce((acc, part) => (acc == null ? undefined : acc[part]), obj);
}

describe('Mobile version sync, forgot password, saved addresses, and i18n', () => {
  it('syncs mobile version to 2.0.0 across app-version.json, package.json, and AppSplashScreen', () => {
    const appVersion = JSON.parse(readMobileFile('app-version.json'));
    const pkg = JSON.parse(readMobileFile('package.json'));
    const splash = readMobileFile('src/components/AppSplashScreen.tsx');

    assert.equal(appVersion.version, '2.0.0');
    assert.equal(pkg.version, '2.0.0');
    assert.match(splash, /AEROSTRIDE MOBILE v2\.0\.0/);
    assert.match(splash, /useLanguage/);
  });

  it('wires Forgot Password OTP flow to BE auth endpoints and expo-router layout', () => {
    const apiTs = readMobileFile('src/config/api.ts');
    const authSvc = readMobileFile('src/services/authService.ts');
    const forgotScreen = readMobileFile('src/app/forgot-password.tsx');
    const loginScreen = readMobileFile('src/app/login.tsx');
    const layout = readMobileFile('src/app/_layout.tsx');

    assert.match(apiTs, /FORGOT_PASSWORD:\s*'\/auth\/forgot-password'/);
    assert.match(apiTs, /VERIFY_OTP:\s*'\/auth\/verify-otp'/);
    assert.match(apiTs, /RESET_PASSWORD:\s*'\/auth\/reset-password'/);

    assert.match(authSvc, /async forgotPassword\(/);
    assert.match(authSvc, /async verifyOtp\(/);
    assert.match(authSvc, /async resetPassword\(/);
    assert.match(authSvc, /accountType:\s*'CUSTOMER'/);

    assert.match(forgotScreen, /authService\.forgotPassword/);
    assert.match(forgotScreen, /authService\.verifyOtp/);
    assert.match(forgotScreen, /authService\.resetPassword/);
    assert.match(loginScreen, /\/forgot-password/);
    assert.match(layout, /name="forgot-password"/);
  });

  it('supports Saved Address Book selection in checkout and guards COD repay in order detail', () => {
    const checkout = readMobileFile('src/app/checkout.tsx');
    const orderDetail = readMobileFile('src/app/orders/[id].tsx');

    assert.match(checkout, /profileService\.getAddresses\(\)/);
    assert.match(checkout, /savedAddresses/);
    assert.match(checkout, /AddressInputGroup[\s\S]*key=\{addressGroupKey\}/);

    assert.match(orderDetail, /!order\.laTienMat/);
    assert.match(orderDetail, /isCashPaymentMethod\(order\.phuongThucThanhToan\)/);
    assert.match(orderDetail, /formatDoiTraStatus\(dt\.trangThaiXuLy\)/);
    assert.match(orderDetail, /choPhepThanhToanLai/);
  });

  it('keeps complete parity between VI and EN mobile i18n dictionaries with non-empty strings', () => {
    const viKeys = collectKeyPaths(vi);
    const enKeys = collectKeyPaths(en);

    assert.deepEqual(viKeys, enKeys);
    for (const key of viKeys) {
      const viVal = getByPath(vi, key);
      const enVal = getByPath(en, key);
      assert.equal(typeof viVal, 'string', `vi.${key} must be string`);
      assert.equal(typeof enVal, 'string', `en.${key} must be string`);
      assert.ok(viVal.trim().length > 0, `vi.${key} must be non-empty`);
      assert.ok(enVal.trim().length > 0, `en.${key} must be non-empty`);
    }
  });

  it('uses i18n localization across mobile screens, components, contexts, and formatting utils', () => {
    const localizedFiles = [
      'src/app/orders/[id].tsx',
      'src/app/product/[id].tsx',
      'src/app/profile/index.tsx',
      'src/app/chat.tsx',
      'src/components/ui/AddressInputGroup.tsx',
      'src/components/UpdateModal.tsx',
      'src/context/CartContext.tsx',
      'src/context/FeedbackContext.tsx',
      'src/components/AppSplashScreen.tsx',
    ];

    for (const file of localizedFiles) {
      const content = readMobileFile(file);
      assert.match(content, /useLanguage/, `${file} must use useLanguage()`);
    }

    const apiClient = readMobileFile('src/services/apiClient.ts');
    const formatTs = readMobileFile('src/utils/format.ts');
    const appConstants = readMobileFile('src/constants/appConstants.ts');

    assert.match(apiClient, /getActiveLocale\(\)/);
    assert.match(apiClient, /translate\(locale,\s*'api\./);
    assert.match(formatTs, /getOrderStatusLabel\(status,\s*locale\)/);
    assert.match(appConstants, /ORDER_STATUS_LABELS_EN/);
    assert.match(appConstants, /export function getOrderStatusLabel/);
  });
});
