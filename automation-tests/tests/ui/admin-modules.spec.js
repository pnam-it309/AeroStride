const { test, expect } = require('@playwright/test');
const { AdminPage } = require('../pages/AdminPage');

const ADMIN_USERNAME = process.env.ADMIN_USERNAME || 'admin';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || '123456';

const STANDARD_MODULES = [
  { name: 'Quản lý hóa đơn', path: '/admin/hoa-don', hasSearch: true },
  { name: 'Đổi size / Trả hàng', path: '/admin/doi-tra', hasSearch: false },
  { name: 'Quản lý sản phẩm', path: '/admin/san-pham', hasSearch: true },
  { name: 'Biến thể sản phẩm', path: '/admin/san-pham/bien-the', hasSearch: true },
  { name: 'Tồn kho & Nhập xuất', path: '/admin/lich-su-kho', hasSearch: false },
  { name: 'Thuộc tính - Thương hiệu', path: '/admin/thuoc-tinh/thuong-hieu', hasSearch: true },
  { name: 'Thuộc tính - Màu sắc', path: '/admin/thuoc-tinh/mau-sac', hasSearch: true },
  { name: 'Quản lý phiếu giảm giá', path: '/admin/phieu-giam-gia', hasSearch: true },
  { name: 'Quản lý đợt giảm giá', path: '/admin/dot-giam-gia', hasSearch: true },
  { name: 'Quản lý khách hàng', path: '/admin/khach-hang', hasSearch: true },
  { name: 'Quản lý nhân viên', path: '/admin/nhan-vien', hasSearch: true },
  { name: 'Quản lý đánh giá', path: '/admin/danh-gia', hasSearch: true },
  { name: 'Quản lý thanh toán', path: '/admin/thanh-toan', hasSearch: true },
  { name: 'Quản lý file', path: '/admin/quan-ly-file', hasSearch: false },
  { name: 'CMS Tin tức & Banner', path: '/admin/cms-noi-dung', hasSearch: false },
  { name: 'Hộp thư liên hệ', path: '/admin/lien-he', hasSearch: true },
  { name: 'Lịch làm việc', path: '/admin/lich-lam-viec', hasSearch: true },
  { name: 'Lịch ca làm', path: '/admin/lich-ca-lam', hasSearch: true },
  { name: 'Lịch sử hoạt động', path: '/admin/lich-su-hoat-dong', hasSearch: true },
];

test.describe('AeroStride Admin Portal - Full Module Functional Verification', () => {
  test.describe.configure({ retries: 0 });
  /** @type {import('@playwright/test').BrowserContext} */
  let context;
  /** @type {import('@playwright/test').Page} */
  let page;
  /** @type {AdminPage} */
  let adminPage;

  test.beforeAll(async ({ browser }) => {
    context = await browser.newContext({ viewport: { width: 1440, height: 900 } });
    page = await context.newPage();
    adminPage = new AdminPage(page);
    adminPage.attachErrorListeners();
    await adminPage.login(ADMIN_USERNAME, ADMIN_PASSWORD);
  });

  test.afterAll(async () => {
    if (context) {
      await context.close();
    }
  });

  test('Thống kê (/admin/thong-ke) - KPI cards and revenue sections render cleanly', async () => {
    await adminPage.openRoute('/admin/thong-ke');
    await expect(page.locator('.thong-ke-container')).toBeVisible();
    await expect(page.locator('.kpi-card, .stats-panel').first()).toBeVisible({ timeout: 15000 });
    adminPage.assertNoCriticalErrors('/admin/thong-ke');
  });

  test('Bán hàng POS (/admin/ban-hang) - POS workspace renders cleanly', async () => {
    await adminPage.openRoute('/admin/ban-hang');
    await expect(page.locator('.pos-wrapper')).toBeVisible({ timeout: 15000 });
    adminPage.assertNoCriticalErrors('/admin/ban-hang');
  });

  test('Quản lý tin nhắn (/admin/quan-ly-chat) - Chat management workspace renders cleanly', async () => {
    await adminPage.openRoute('/admin/quan-ly-chat');
    await expect(page.locator('.chat-management-wrapper')).toBeVisible({ timeout: 15000 });
    adminPage.assertNoCriticalErrors('/admin/quan-ly-chat');
  });

  for (const mod of STANDARD_MODULES) {
    test(`${mod.name} (${mod.path}) - Loads table/list without 5xx or runtime errors`, async () => {
      await adminPage.openRoute(mod.path);

      const tableOrCard = page.locator('.native-admin-table, .v-table, .admin-table-container, .v-card').first();
      await expect(tableOrCard).toBeVisible({ timeout: 15000 });

      if (mod.hasSearch) {
        const searchInput = page.locator('.main-content-area input[type="text"], .main-content-area input:not([type])').first();
        if (await searchInput.isVisible().catch(() => false)) {
          await searchInput.fill('test_probe_xyz');
          await page.waitForTimeout(400);
          await searchInput.fill('');
          await page.waitForTimeout(400);
        }
      }

      adminPage.assertNoCriticalErrors(mod.path);
    });
  }
});
