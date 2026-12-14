import { describe, it, expect, vi, beforeEach } from 'vitest';

const apiMocks = vi.hoisted(() => ({
    get: vi.fn(),
    post: vi.fn(),
    delete: vi.fn()
}));

vi.mock('@/services/apiService', () => ({
    default: apiMocks
}));

import { dichVuFile } from '@/services/core/dichVuFile';
import { dichVuDatHang } from '@/services/public/dichVuDatHang';

describe('v2.0.1 FE media and idempotency wiring', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    it('resolves /api/v1/media/{id} cleanly without /uploads/ corruption', () => {
        expect(dichVuFile.layUrlFile('/api/v1/media/abc-123')).toBe('/api/v1/media/abc-123');
        expect(dichVuFile.layUrlFile('api/v1/media/abc-123')).toBe('/api/v1/media/abc-123');
        expect(dichVuFile.layUrlFile('shoe.png')).toBe('/uploads/shoe.png');
        expect(dichVuFile.layUrlFile('data:image/png;base64,AAA')).toBe('data:image/png;base64,AAA');
    });

    it('uploads image via multipart POST /media/upload and returns URL', async () => {
        const fakeFile = new File(['hello'], 'shoe.txt', { type: 'text/plain' });
        apiMocks.post.mockResolvedValue({
            data: { data: { id: 'media-1', url: '/api/v1/media/media-1' } }
        });

        const url = await dichVuFile.taiLenFile(fakeFile);

        expect(url).toBe('/api/v1/media/media-1');
        expect(apiMocks.post).toHaveBeenCalledTimes(1);
        const [endpoint, body, config] = apiMocks.post.mock.calls[0];
        expect(endpoint).toBe('/media/upload');
        expect(body).toBeInstanceOf(FormData);
        expect(config.headers['Content-Type']).toBeUndefined();
    });

    it('maps 1-based page to 0-based Spring Pageable on layDanhSachFile and deletes by id', async () => {
        apiMocks.get.mockResolvedValue({
            data: {
                data: {
                    content: [
                        {
                            id: 'media-9',
                            originalFilename: 'runner.png',
                            sizeBytes: 4096,
                            url: '/api/v1/media/media-9',
                            contentType: 'image/png'
                        }
                    ],
                    totalElements: 1
                }
            }
        });
        apiMocks.delete.mockResolvedValue({ data: { success: true } });

        const listResult = await dichVuFile.layDanhSachFile({ page: 2, size: 12 });
        expect(apiMocks.get).toHaveBeenCalledWith('/media', { params: { page: 1, size: 12 } });
        expect(listResult.content[0]).toMatchObject({
            id: 'media-9',
            fileName: 'runner.png',
            fileSize: 4096,
            filePath: '/api/v1/media/media-9'
        });

        await dichVuFile.xoaFile('media-9');
        expect(apiMocks.delete).toHaveBeenCalledWith('/media/media-9');
    });

    it('sends Idempotency-Key header when placing checkout order', async () => {
        apiMocks.post.mockResolvedValue({ data: { success: true, data: { id: 'ord-1' } } });

        await dichVuDatHang.datHang({ tenNguoiNhan: 'Test' }, 'idem-key-123');

        expect(apiMocks.post).toHaveBeenCalledWith(
            '/customer/order/checkout',
            { tenNguoiNhan: 'Test' },
            expect.objectContaining({
                headers: { 'Idempotency-Key': 'idem-key-123' }
            })
        );
    });
});
