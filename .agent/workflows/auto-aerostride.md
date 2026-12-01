---
description: Tự động triển khai trọn vẹn 12 chức năng P0 -> P1 -> P2 cho AeroStride (Spring Boot + Vue 3)
---

# AeroStride Full-Stack Autonomous Implementation Workflow

## Nguyên tắc vận hành
- Chạy liên tục từ P0 → P1 → P2 (12/12 mục), không dừng giữa chừng.
- Mỗi chức năng đều đọc convention hiện có (Entity, Repository, Service, Controller, Vue, Router, Sidebar) trước khi viết code.
- Cấu hình SMTP qua biến môi trường + dev fallback in mã OTP / nội dung mail ra console log nếu chưa cấu hình SMTP thật.
- Sau mỗi giai đoạn/chức năng chạy `./gradlew compileJava` (và `./gradlew test`) + `npm run build` để kiểm tra sạch lỗi, cập nhật `AUTO_IMPLEMENTATION_LOG.md`.

## Danh sách 12 chức năng
### Giai đoạn 1 — P0 (Khép kín nghiệp vụ cốt lõi)
1. Quên mật khẩu & Đặt lại mật khẩu (OTP qua Email) cho Khách hàng & Admin/Nhân viên.
2. Hoàn thiện CRUD Sổ địa chỉ khách hàng (`PUT`, `DELETE`, `PATCH /default`) trên BE & `CustomerProfilePage.vue`.
3. Quản lý Hộp thư Liên hệ trong Admin (`Mới` / `Đang xử lý` / `Đã phản hồi`).
4. Scheduled Job tự động hủy đơn VNPay quá hạn thanh toán 30 phút + hoàn tồn kho & voucher.

### Giai đoạn 2 — P1 (Vận hành & Trải nghiệm mua giày)
5. Luồng Đổi size / Trả hàng sau khi nhận (RMA) cho đơn `HOAN_THANH` + Admin duyệt & cộng lại tồn kho.
6. Cảnh báo sắp hết hàng (Low-Stock Alert `<= 5`) trên Dashboard Admin + bảng log lịch sử nhập/xuất tồn kho.
7. So sánh 2–3 đôi giày song song (Trọng lượng, Đế giày, Chất liệu, Mục đích chạy, Giá).
8. Đồng bộ Wishlist (`/favorites`) lên Backend Database (`GET`/`POST`/`DELETE`) theo tài khoản khách hàng.

### Giai đoạn 3 — P2 (Mở rộng & Giữ chân khách hàng)
9. Shop phản hồi trực tiếp dưới từng đánh giá sản phẩm trong Admin và hiển thị tại `ProductDetail.vue`.
10. Tích điểm & Hạng thành viên (Đồng / Bạc / Vàng) tự động cộng điểm khi hoàn thành đơn và đổi voucher.
11. Thông báo qua Email khi size hết hàng có hàng lại (Back-in-Stock).
12. CMS Quản lý Tin tức/Blog & Banner trang chủ trên Sidebar Admin.
