const { test, expect } = require('@playwright/test');

const ADMIN_USERNAME = process.env.ADMIN_USERNAME || 'admin';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || '123456';

const ADMIN_READ_ENDPOINTS = [
  { name: 'Sản phẩm', url: '/api/v1/admin/san-pham?page=0&size=5' },
  { name: 'Hóa đơn', url: '/api/v1/admin/hoa-don/hien-thi?page=0&size=5' },
  { name: 'Khách hàng', url: '/api/v1/admin/khach-hang/hien-thi?page=0&size=5' },
  { name: 'Nhân viên', url: '/api/v1/admin/nhan-vien/hien-thi?page=0&size=5' },
  { name: 'Phiếu giảm giá', url: '/api/v1/admin/phieu-giam-gia/hien-thi?page=0&size=5' },
  { name: 'Đợt giảm giá', url: '/api/v1/admin/dot-giam-gia/phan-trang?page=0&size=5' },
  { name: 'Đánh giá', url: '/api/v1/admin/danh-gia?page=0&size=5' },
  { name: 'Thuộc tính - Thương hiệu', url: '/api/v1/admin/thuoc-tinh/thuong-hieu' },
  { name: 'Đổi/Trả hàng', url: '/api/v1/admin/doi-tra' },
  { name: 'Kho sắp hết hàng', url: '/api/v1/admin/kho/low-stock?threshold=5' },
  { name: 'Lịch sử kho', url: '/api/v1/admin/kho/logs' },
  { name: 'CMS Tin tức', url: '/api/v1/admin/cms/news' },
  { name: 'CMS Banner', url: '/api/v1/admin/cms/banners' },
  { name: 'Hộp thư liên hệ', url: '/api/v1/admin/lien-he' },
  { name: 'Tin nhắn hội thoại', url: '/api/v1/admin/chat/conversations' },
  { name: 'Ca làm', url: '/api/v1/admin/lich-lam-viec/shifts' },
  { name: 'Lịch làm việc', url: '/api/v1/admin/lich-lam-viec/schedules' },
  { name: 'Lịch sử hoạt động', url: '/api/v1/admin/lich-lam-viec/activities?page=0&size=5' },
];

test.describe('AeroStride Admin API Smoke Tests', () => {
  test.describe.configure({ retries: 0 });
  let accessToken = '';

  test.beforeAll(async ({ request }) => {
    const res = await request.post('/api/v1/auth/login', {
      data: {
        username: ADMIN_USERNAME,
        password: ADMIN_PASSWORD,
        loginType: 'ADMIN',
      },
    });
    expect(res.status(), 'Admin login failed').toBe(200);
    const body = await res.json();
    expect(body.success).toBe(true);
    accessToken = body.data?.accessToken || '';
    expect(accessToken).toBeTruthy();
  });

  for (const ep of ADMIN_READ_ENDPOINTS) {
    test(`GET ${ep.url} (${ep.name}) - Returns 200 JSON`, async ({ request }) => {
      const res = await request.get(ep.url, {
        headers: { Authorization: `Bearer ${accessToken}` },
      });
      expect(res.status(), `Endpoint ${ep.url} returned ${res.status()}`).toBe(200);
      expect(res.headers()['content-type']).toContain('application/json');
    });
  }
});
