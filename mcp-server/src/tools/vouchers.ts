import { z } from "zod";
import { fetchBackendJson, formatVnd } from "../utils/backendClient";

interface VoucherItem {
    ma?: string;
    ten?: string;
    loaiPhieu?: string;
    phanTramGiamGia?: number;
    soTienGiam?: number;
    giamToiDa?: number;
    donHangToiThieu?: number;
}

export const getActiveVouchersTool = {
    name: "getActiveVouchers",
    description: "Lấy danh sách mã giảm giá (voucher) công khai đang hoạt động của AeroStride",
    parameters: {
        orderTotal: z.number().nonnegative().optional().describe("Tổng giá trị đơn hàng dự kiến (VND) để lọc voucher phù hợp")
    },
    handler: async ({ orderTotal }: { orderTotal?: number }) => {
        try {
            const query = orderTotal !== undefined ? `?tongTien=${encodeURIComponent(String(orderTotal))}` : '';
            const json = await fetchBackendJson<{ data?: VoucherItem[] }>(`/customer/order/vouchers${query}`);
            const vouchers = json.data || [];

            if (vouchers.length === 0) {
                return {
                    content: [{ type: "text" as const, text: "Hiện tại không có mã giảm giá công khai nào phù hợp." }]
                };
            }

            const lines = vouchers.map((v) => {
                const discountText = v.loaiPhieu === 'PHAN_TRAM' && v.phanTramGiamGia
                    ? `Giảm ${v.phanTramGiamGia}%${v.giamToiDa ? ` (tối đa ${formatVnd(v.giamToiDa)})` : ''}`
                    : `Giảm ${formatVnd(v.soTienGiam)}`;
                const minOrder = v.donHangToiThieu ? ` | Đơn tối thiểu: ${formatVnd(v.donHangToiThieu)}` : '';
                return `- [${v.ma || 'VOUCHER'}] ${v.ten || ''}: ${discountText}${minOrder}`;
            });

            return {
                content: [{ type: "text" as const, text: `MÃ GIẢM GIÁ ĐANG HOẠT ĐỘNG (${vouchers.length}):\n${lines.join('\n')}` }]
            };
        } catch (error) {
            console.error("[VouchersTool] getActiveVouchers error:", error);
            return {
                content: [{ type: "text" as const, text: "Không thể tải danh sách mã giảm giá lúc này. Vui lòng thử lại sau." }]
            };
        }
    }
};
