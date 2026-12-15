import { fetchBackendJson, formatVnd } from "../utils/backendClient";

interface ShippingConfigResponse {
    data?: {
        freeShipThreshold?: number;
        baseFee?: number;
        extraFeePerKm?: number;
    };
}

export const policiesTool = {
    name: "getStorePolicies",
    description: "Lấy chính sách của cửa hàng AeroStride (vận chuyển, bảo hành, đổi trả, liên hệ)",
    parameters: {},
    handler: async () => {
        let freeShipThreshold = 500000;
        let baseFee = 30000;
        let extraFeePerKm = 5000;

        try {
            const shippingRes = await fetchBackendJson<ShippingConfigResponse>('/config/shipping');
            if (shippingRes?.data) {
                if (typeof shippingRes.data.freeShipThreshold === 'number') {
                    freeShipThreshold = shippingRes.data.freeShipThreshold;
                }
                if (typeof shippingRes.data.baseFee === 'number') {
                    baseFee = shippingRes.data.baseFee;
                }
                if (typeof shippingRes.data.extraFeePerKm === 'number') {
                    extraFeePerKm = shippingRes.data.extraFeePerKm;
                }
            }
        } catch {
            // Fallback to default OrderConstants values when BE is unreachable
        }

        const policies = `
CHÍNH SÁCH CỬA HÀNG AEROSTRIDE:
1. Chính sách vận chuyển (Freeship):
- Miễn phí vận chuyển toàn quốc cho đơn hàng từ ${formatVnd(freeShipThreshold)} trở lên.
- Đơn hàng dưới ${formatVnd(freeShipThreshold)}: phí vận chuyển tiêu chuẩn ${formatVnd(baseFee)} (phạm vi <= 5km; trên 5km phụ thu ${formatVnd(extraFeePerKm)}/km, tối đa 200.000đ).
2. Chính sách đổi size & trả hàng (30 ngày):
- Hỗ trợ đổi size (cùng mẫu, cùng màu) hoặc trả hàng hoàn tiền trong vòng 30 ngày kể từ ngày nhận hàng đối với đơn hàng ở trạng thái ĐÃ HOÀN THÀNH.
- Yêu cầu đổi size bắt buộc chọn sản phẩm cụ thể trong đơn và kích thước mong muốn.
- Điều kiện: sản phẩm còn nguyên tem mác, hộp đi kèm và chưa qua sử dụng ngoài trời.
3. Chính sách bảo hành:
- Bảo hành 6 tháng đối với các lỗi kỹ thuật từ nhà sản xuất (keo, chỉ).
- Không bảo hành lỗi do người dùng (trầy xước, mòn đế, cháy xém).
4. Thông tin liên hệ & Giờ mở cửa:
- Giờ mở cửa: 08:00 - 22:00 tất cả các ngày trong tuần (Thứ 2 - Chủ Nhật).
- Cửa hàng chính: 21A Lê Đức Thọ, Mỹ Đình 2, Nam Từ Liêm, Hà Nội.
- Hotline hỗ trợ: 1900 6868 / 0986 525 959 | Email: support@aerostride.me.
`.trim();
        return {
            content: [{ type: "text" as const, text: policies }]
        };
    }
};
