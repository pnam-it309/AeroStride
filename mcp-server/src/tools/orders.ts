import { z } from "zod";
import { fetchBackendJson, formatVnd } from "../utils/backendClient";

interface OrderTrackResponse {
    data?: {
        maHoaDon?: string;
        trangThai?: string;
        tongTienSauGiam?: number;
        tongTien?: number;
        tenNguoiNhan?: string;
        phuongThucThanhToan?: string;
        ngayDuKienNhan?: number;
    };
    message?: string;
}

export const trackOrderTool = {
    name: "trackOrder",
    description: "Tra cứu trạng thái đơn hàng AeroStride bằng mã hóa đơn và số điện thoại nhận hàng",
    parameters: {
        orderCode: z.string().min(1).describe("Mã hóa đơn (ví dụ: HD123456)"),
        phone: z.string().min(8).describe("Số điện thoại người nhận hàng")
    },
    handler: async ({ orderCode, phone }: { orderCode: string; phone: string }) => {
        try {
            const params = new URLSearchParams({
                maHoaDon: orderCode.trim(),
                soDienThoai: phone.trim(),
            });
            const json = await fetchBackendJson<OrderTrackResponse>(`/customer/order/track?${params.toString()}`);
            const order = json.data;
            if (!order) {
                return {
                    content: [{ type: "text" as const, text: `Không tìm thấy đơn hàng "${orderCode}" khớp với số điện thoại đã cung cấp.` }]
                };
            }

            const total = formatVnd(order.tongTienSauGiam ?? order.tongTien);
            const text = [
                `THÔNG TIN ĐƠN HÀNG ${order.maHoaDon || orderCode}:`,
                `- Trạng thái: ${order.trangThai || 'Đang cập nhật'}`,
                `- Tổng thanh toán: ${total}`,
                order.phuongThucThanhToan ? `- Phương thức thanh toán: ${order.phuongThucThanhToan}` : null,
            ].filter(Boolean).join('\n');

            return {
                content: [{ type: "text" as const, text }]
            };
        } catch (error) {
            console.error("[OrdersTool] trackOrder error:", error);
            return {
                content: [{ type: "text" as const, text: "Không thể tra cứu đơn hàng lúc này. Vui lòng kiểm tra lại mã đơn và số điện thoại." }]
            };
        }
    }
};
