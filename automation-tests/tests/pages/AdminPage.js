const { expect } = require('@playwright/test');

/**
 * Page Object Model for AeroStride Admin Portal.
 */
class AdminPage {
  /**
   * @param {import('@playwright/test').Page} page
   */
  constructor(page) {
    this.page = page;
    this.pageErrors = [];
    this.failedApiRequests = [];
  }

  attachErrorListeners() {
    this.page.on('pageerror', (err) => {
      this.pageErrors.push(err.message);
    });
    this.page.on('response', (res) => {
      if (res.url().includes('/api/v1/') && res.status() >= 500) {
        this.failedApiRequests.push(`${res.status()} ${res.request().method()} ${res.url()}`);
      }
    });
  }

  resetErrorTrackers() {
    this.pageErrors = [];
    this.failedApiRequests = [];
  }

  async login(username, password) {
    await this.page.goto('/admin/login', { waitUntil: 'domcontentloaded' });
    const submitBtn = this.page.getByRole('button', { name: /Đăng nhập hệ thống/i });
    await expect(submitBtn).toBeVisible({ timeout: 20000 });

    const usernameInput = this.page.getByRole('textbox', { name: /Nhập số điện thoại hoặc email/i });
    const passwordInput = this.page.locator('input[type="password"]').first();

    await usernameInput.fill(username);
    await passwordInput.fill(password);
    await submitBtn.click();

    await expect(this.page).toHaveURL(/\/admin\/(thong-ke|ban-hang)/, { timeout: 30000 });
    await expect(this.page.locator('.v-navigation-drawer')).toBeVisible({ timeout: 15000 });
  }

  async openRoute(routePath) {
    this.resetErrorTrackers();
    const sidebarLink = this.page.locator(`.v-navigation-drawer a[href="${routePath}"]`).first();
    if (await sidebarLink.isVisible().catch(() => false)) {
      await sidebarLink.click();
    } else {
      await this.page.goto(routePath, { waitUntil: 'domcontentloaded' });
    }
    await expect(this.page).toHaveURL(new RegExp(routePath.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')), {
      timeout: 15000,
    });
    await this.page.waitForTimeout(1000);
  }

  assertNoCriticalErrors(routePath) {
    expect(this.pageErrors, `Uncaught page errors on ${routePath}`).toEqual([]);
    expect(this.failedApiRequests, `5xx API errors on ${routePath}`).toEqual([]);
  }
}

module.exports = { AdminPage };
