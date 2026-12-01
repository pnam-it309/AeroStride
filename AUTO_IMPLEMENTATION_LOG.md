# AeroStride Autonomous Implementation Log

## Giai đoạn 1 — Ưu tiên cao (P0)
- [x] **1. Quên mật khẩu & Đặt lại mật khẩu (OTP qua Email)** — BE + FE (Khách hàng & Admin/Nhân viên)
- [x] **2. Hoàn thiện CRUD Sổ địa chỉ khách hàng** — BE (`PUT`/`DELETE`/`PATCH default`) + FE (`CustomerProfilePage.vue`)
- [x] **3. Quản lý Hộp thư Liên hệ trong Admin** — BE + FE (Sidebar Admin + Trạng thái Mới/Đang xử lý/Đã phản hồi)
- [x] **4. Tự động hủy đơn VNPay quá hạn thanh toán 30 phút** — BE Scheduled Job + hoàn tồn kho & voucher

## Giai đoạn 2 — Ưu tiên trung bình (P1)
- [x] **5. Luồng Đổi size / Trả hàng sau khi nhận (RMA)** — BE + FE (Khách yêu cầu + Admin duyệt & cộng lại tồn kho)
- [x] **6. Cảnh báo sắp hết hàng (`<= 5`) & Lịch sử nhập/xuất kho** — BE + FE Dashboard Admin & Log tồn kho
- [x] **7. So sánh 2–3 đôi giày song song** — FE (Trọng lượng, Đế giày, Chất liệu, Mục đích chạy, Giá)
- [x] **8. Đồng bộ Wishlist lên Backend Database** — BE (`GET`/`POST`/`DELETE`) + FE (`/favorites` & Store)

## Giai đoạn 3 — Ưu tiên mở rộng (P2)
- [x] **9. Shop phản hồi đánh giá sản phẩm** — BE + FE (Admin phản hồi + hiển thị tại `ProductDetail.vue`)
- [x] **10. Tích điểm & Hạng thành viên (Đồng / Bạc / Vàng) & Đổi voucher** — BE + FE
- [x] **11. Thông báo khi size có hàng lại (Back-in-Stock)** — BE + FE (Khách đăng ký + tự gửi mail khi tăng tồn kho)
- [x] **12. CMS Quản lý Tin tức / Banner trong Admin** — BE + FE (CRUD Tin tức & Banner + hiển thị trang chủ)
