import test from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { searchProductsTool, checkVariantStockTool } = require('../dist/tools/products.js');
const { policiesTool } = require('../dist/tools/policies.js');

test('searchProducts reads json.data.content and formats CustomerProductResponse fields', async () => {
    const originalFetch = global.fetch;
    const requestedUrls = [];

    global.fetch = async (url) => {
        requestedUrls.push(String(url));
        return {
            ok: true,
            status: 200,
            json: async () => ({
                success: true,
                data: {
                    content: [
                        {
                            id: 'sp-1',
                            tenSanPham: 'AeroStride Velocity Nitro',
                            tenThuongHieu: 'Puma',
                            giaBanThapNhat: 1850000,
                            giaBanCaoNhat: 2150000,
                            tongSoLuongTon: 14,
                        },
                        {
                            id: 'sp-2',
                            tenSanPham: 'Nike Pegasus 41',
                            tenThuongHieu: 'Nike',
                            giaBanThapNhat: 2900000,
                            giaBanCaoNhat: 2900000,
                            tongSoLuongTon: 7,
                        },
                    ],
                },
            }),
        };
    };

    try {
        const result = await searchProductsTool.handler({
            query: 'running',
            brand: 'Puma',
            minPrice: 1000000,
            maxPrice: 3000000,
            limit: 5,
        });

        assert.equal(requestedUrls.length, 1);
        assert.match(requestedUrls[0], /\/customer\/san-pham\/hien-thi\?/);
        assert.match(requestedUrls[0], /keyword=running/);
        const text = result.content[0].text;
        assert.match(text, /KẾT QUẢ TÌM KIẾM \(1 sản phẩm\)/);
        assert.match(text, /AeroStride Velocity Nitro/);
        assert.match(text, /Tồn kho: 14/);
        assert.match(text, /1\.850\.000.*2\.150\.000/);
        assert.doesNotMatch(text, /Nike Pegasus 41/);
    } finally {
        global.fetch = originalFetch;
    }
});

test('searchProducts handles empty results gracefully', async () => {
    const originalFetch = global.fetch;
    global.fetch = async () => ({
        ok: true,
        status: 200,
        json: async () => ({ success: true, data: { content: [] } }),
    });

    try {
        const result = await searchProductsTool.handler({ query: 'nonexistent' });
        assert.match(result.content[0].text, /Không tìm thấy sản phẩm nào/);
    } finally {
        global.fetch = originalFetch;
    }
});

test('checkVariantStock filters variants by size and color', async () => {
    const originalFetch = global.fetch;
    global.fetch = async () => ({
        ok: true,
        status: 200,
        json: async () => ({
            success: true,
            data: {
                id: 'sp-1',
                tenSanPham: 'AeroStride Pro',
                variants: [
                    { tenMauSac: 'Đen', tenKichThuoc: '41', soLuong: 5, giaBan: 1990000 },
                    { tenMauSac: 'Trắng', tenKichThuoc: '42', soLuong: 0, giaBan: 1990000 },
                ],
            },
        }),
    });

    try {
        const result = await checkVariantStockTool.handler({
            productId: 'sp-1',
            size: '41',
            color: 'Đen',
        });
        const text = result.content[0].text;
        assert.match(text, /Màu: Đen \| Size: 41/);
        assert.match(text, /Còn 5 đôi/);
        assert.doesNotMatch(text, /Trắng/);
    } finally {
        global.fetch = originalFetch;
    }
});

test('getStorePolicies reflects live/actual AeroStride freeship, 30-day return, and hotline policy', async () => {
    const originalFetch = global.fetch;
    global.fetch = async () => ({
        ok: true,
        status: 200,
        json: async () => ({
            success: true,
            data: {
                freeShipThreshold: 500000,
                baseFee: 30000,
                extraFeePerKm: 5000,
            },
        }),
    });

    try {
        const result = await policiesTool.handler();
        const text = result.content[0].text;
        assert.match(text, /500\.000/);
        assert.match(text, /30\.000/);
        assert.match(text, /30 ngày/);
        assert.match(text, /1900 6868/);
        assert.match(text, /support@aerostride\.me/);
    } finally {
        global.fetch = originalFetch;
    }
});
