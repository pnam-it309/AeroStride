"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.checkVariantStockTool = exports.searchProductsTool = void 0;
const zod_1 = require("zod");
const backendClient_1 = require("../utils/backendClient");
exports.searchProductsTool = {
    name: "searchProducts",
    description: "Tìm kiếm sản phẩm giày AeroStride theo từ khóa, thương hiệu và khoảng giá",
    parameters: {
        query: zod_1.z.string().optional().describe("Từ khóa tìm kiếm (ví dụ: nike, giày chạy bộ)"),
        brand: zod_1.z.string().optional().describe("Tên thương hiệu cần lọc (ví dụ: Nike, Adidas, Asics)"),
        minPrice: zod_1.z.number().nonnegative().optional().describe("Giá tối thiểu (VND)"),
        maxPrice: zod_1.z.number().positive().optional().describe("Giá tối đa (VND)"),
        limit: zod_1.z.number().int().min(1).max(20).optional().describe("Số lượng kết quả tối đa (mặc định 10)")
    },
    handler: async ({ query, brand, minPrice, maxPrice, limit }) => {
        try {
            const params = new URLSearchParams();
            const searchKeyword = (query?.trim() || brand?.trim() || '');
            if (searchKeyword)
                params.set('keyword', searchKeyword);
            if (minPrice !== undefined)
                params.set('minGia', String(minPrice));
            if (maxPrice !== undefined)
                params.set('maxGia', String(maxPrice));
            const requestedLimit = limit ?? 10;
            // Fetch slightly more rows when applying post-query brand filter so limit is still honored
            params.set('size', String(brand ? Math.min(50, requestedLimit * 3) : requestedLimit));
            const json = await (0, backendClient_1.fetchBackendJson)(`/customer/san-pham/hien-thi?${params.toString()}`);
            let products = json.data?.content || json.data?.items || [];
            if (brand?.trim()) {
                const lowerBrand = brand.trim().toLowerCase();
                products = products.filter((p) => (p.tenThuongHieu || '').toLowerCase().includes(lowerBrand));
            }
            products = products.slice(0, requestedLimit);
            if (products.length === 0) {
                const filterDesc = [query, brand].filter(Boolean).join(' / ') || 'tất cả';
                return {
                    content: [{ type: "text", text: `Không tìm thấy sản phẩm nào khớp với bộ lọc "${filterDesc}".` }]
                };
            }
            const lines = products.map((product) => {
                const brandTag = product.tenThuongHieu ? `[${product.tenThuongHieu}] ` : '';
                const discount = product.giaTriGiamGia ? ` (Giảm ${product.giaTriGiamGia}%)` : '';
                const lowestPrice = product.giaBanThapNhat ?? product.giaBanNhoNhat;
                const highestPrice = product.giaBanCaoNhat;
                const priceText = (lowestPrice !== undefined && highestPrice !== undefined && highestPrice > lowestPrice)
                    ? `${(0, backendClient_1.formatVnd)(lowestPrice)} - ${(0, backendClient_1.formatVnd)(highestPrice)}`
                    : (0, backendClient_1.formatVnd)(lowestPrice);
                const stockInfo = product.tongSoLuongTon !== undefined
                    ? ` - Tồn kho: ${product.tongSoLuongTon}`
                    : ` - Đã bán: ${product.soLuongDaBan || 0}`;
                return `- (ID: ${product.id || 'N/A'}) ${brandTag}${product.tenSanPham} - Giá: ${priceText}${discount}${stockInfo}`;
            });
            return {
                content: [{ type: "text", text: `KẾT QUẢ TÌM KIẾM (${products.length} sản phẩm):\n${lines.join('\n')}` }]
            };
        }
        catch (error) {
            console.error("[ProductsTool] API search error:", error);
            return {
                content: [{ type: "text", text: "Không thể tìm kiếm sản phẩm lúc này. Vui lòng thử lại sau." }]
            };
        }
    }
};
exports.checkVariantStockTool = {
    name: "checkVariantStock",
    description: "Kiểm tra tồn kho chi tiết theo size và màu sắc của một sản phẩm AeroStride",
    parameters: {
        productId: zod_1.z.string().min(1).describe("ID sản phẩm (lấy từ searchProducts)"),
        size: zod_1.z.string().optional().describe("Kích thước cần kiểm tra (ví dụ: 40, 41, 42)"),
        color: zod_1.z.string().optional().describe("Màu sắc cần kiểm tra (ví dụ: Đen, Trắng)")
    },
    handler: async ({ productId, size, color }) => {
        try {
            const json = await (0, backendClient_1.fetchBackendJson)(`/customer/san-pham/detail/${encodeURIComponent(productId)}`);
            const detail = json.data;
            if (!detail) {
                return {
                    content: [{ type: "text", text: `Không tìm thấy sản phẩm với ID "${productId}".` }]
                };
            }
            const rawVariants = detail.variants || detail.bienThe || detail.chiTietSanPhams || [];
            const filtered = rawVariants.filter((variant) => {
                const vSize = (variant.tenKichThuoc || variant.kichThuoc || '').toLowerCase();
                const vColor = (variant.tenMauSac || variant.mauSac || '').toLowerCase();
                const sizeOk = !size || vSize.includes(size.toLowerCase());
                const colorOk = !color || vColor.includes(color.toLowerCase());
                return sizeOk && colorOk;
            });
            if (filtered.length === 0) {
                return {
                    content: [{ type: "text", text: `Không tìm thấy biến thể phù hợp cho sản phẩm "${detail.tenSanPham || productId}".` }]
                };
            }
            const lines = filtered.map((variant) => {
                const vSize = variant.tenKichThuoc || variant.kichThuoc || 'N/A';
                const vColor = variant.tenMauSac || variant.mauSac || 'N/A';
                const qty = variant.soLuong ?? 0;
                const status = qty > 0 ? `Còn ${qty} đôi` : 'Hết hàng';
                return `- Màu: ${vColor} | Size: ${vSize} | Giá: ${(0, backendClient_1.formatVnd)(variant.giaBan)} | Tồn kho: ${status}`;
            });
            return {
                content: [{ type: "text", text: `TỒN KHO SẢN PHẨM "${detail.tenSanPham || productId}":\n${lines.join('\n')}` }]
            };
        }
        catch (error) {
            console.error("[ProductsTool] checkVariantStock error:", error);
            return {
                content: [{ type: "text", text: "Không thể kiểm tra tồn kho sản phẩm lúc này. Vui lòng thử lại sau." }]
            };
        }
    }
};
