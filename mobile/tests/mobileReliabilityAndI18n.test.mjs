import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const mobileRoot = path.resolve(__dirname, '..');

const { vi } = require('../.test-dist/i18n/vi.js');
const { en } = require('../.test-dist/i18n/en.js');
const {
  buildCheckoutPayload,
  shouldClearCartAfterCheckout,
} = require('../.test-dist/utils/checkoutUtils.js');

function flattenKeys(obj, prefix = '') {
  const out = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      Object.assign(out, flattenKeys(v, key));
    } else {
      out[key] = String(v);
    }
  }
  return out;
}

test('mobile i18n maintains 1:1 key parity and pure VI/EN labels', () => {
  const viFlat = flattenKeys(vi);
  const enFlat = flattenKeys(en);

  assert.deepEqual(Object.keys(viFlat).sort(), Object.keys(enFlat).sort());
  assert.equal(vi.common.english, 'Tiếng Anh');
  assert.equal(en.common.vietnamese, 'Vietnamese');

  assert.match(vi.help.faq3A, /500\.000₫/);
  assert.doesNotMatch(vi.help.faq3A, /5\.000\.000₫/);
  assert.equal(vi.help.hotlineValue, '1900 6868');
  assert.equal(vi.help.emailValue, 'support@aerostride.me');
  assert.match(vi.about.version, /2\.0\.0/);
  assert.match(en.about.version, /2\.0\.0/);

  for (const [key, value] of [...Object.entries(viFlat), ...Object.entries(enFlat)]) {
    assert.doesNotMatch(value, /👟/, `Unexpected decorative emoji in ${key}`);
  }
});

test('buildCheckoutPayload passes structured address fields cleanly without empty comma gaps', () => {
  const payload = buildCheckoutPayload({
    items: [{ idChiTietSanPham: 'var-1', soLuong: 2, giaBan: 450000 }],
    tenNguoiNhan: '  Nguyen Van A  ',
    soDienThoai: ' 0901234567 ',
    address: {
      tinhThanh: ' Ha Noi ',
      quanHuyen: ' Nam Tu Liem ',
      phuongXa: ' My Dinh 2 ',
      diaChiChiTiet: ' 21A Le Duc Tho ',
    },
    idPhieuGiamGia: 'pgg-1',
    phuongThucThanhToan: 'COD',
    ghiChu: '  Giao gio hanh chinh  ',
  });

  assert.equal(payload.diaChi, '21A Le Duc Tho');
  assert.equal(payload.tinhThanh, 'Ha Noi');
  assert.equal(payload.quanHuyen, 'Nam Tu Liem');
  assert.equal(payload.phuongXa, 'My Dinh 2');
  assert.equal(payload.tenNguoiNhan, 'Nguyen Van A');
  assert.equal(payload.soDienThoai, '0901234567');
  assert.equal(payload.ghiChu, 'Giao gio hanh chinh');
});

test('shouldClearCartAfterCheckout preserves cart while pending VNPay gateway and clears on COD or 0-VND confirmed order', () => {
  assert.equal(shouldClearCartAfterCheckout('COD', 'CHO_XAC_NHAN'), true);
  assert.equal(shouldClearCartAfterCheckout('VNPAY', 'CHO_XAC_NHAN'), false);
  assert.equal(shouldClearCartAfterCheckout('VNPAY', 'XAC_NHAN'), true);
  assert.equal(shouldClearCartAfterCheckout('VNPAY', 'HOAN_THANH'), true);
});

test('mobile API config exposes Address, DoiTra, Wishlist, Loyalty, and Track endpoints and auth screens have no mock social payloads', () => {
  const apiSource = fs.readFileSync(path.join(mobileRoot, 'src/config/api.ts'), 'utf8');
  assert.match(apiSource, /ADDRESSES:\s*'\/customer\/profile\/addresses'/);
  assert.match(apiSource, /TRACK:\s*'\/customer\/order\/track'/);
  assert.match(apiSource, /CREATE:\s*'\/customer\/doi-tra'/);
  assert.match(apiSource, /LIST:\s*'\/customer\/wishlist'/);
  assert.match(apiSource, /ME:\s*'\/customer\/loyalty\/me'/);

  const loginSource = fs.readFileSync(path.join(mobileRoot, 'src/app/login.tsx'), 'utf8');
  const registerSource = fs.readFileSync(path.join(mobileRoot, 'src/app/register.tsx'), 'utf8');
  assert.doesNotMatch(loginSource, /mobile\.(google|fb)\.user/);
  assert.doesNotMatch(registerSource, /mobile\.(google|fb)\.user/);
});
