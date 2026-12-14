import api from '../apiService';
import { API_COMMON, API_DEFAULTS } from '@/constants/apiPaths';

export const dichVuFile = {
    // Hàm nén ảnh trước khi lưu (giảm dung lượng base64 lưu vào DB)
    async nenAnh(file, maxWidth = 1600, maxHeight = 1600, quality = 0.8) {
        if (!file.type.startsWith('image/')) return file;

        return new Promise((resolve) => {
            const reader = new FileReader();
            reader.readAsDataURL(file);
            reader.onload = (event) => {
                const img = new Image();
                img.src = event.target.result;
                img.onload = () => {
                    let { width, height } = img;
                    if (width > height && width > maxWidth) {
                        height = Math.round((height *= maxWidth / width));
                        width = maxWidth;
                    } else if (height > maxHeight) {
                        width = Math.round((width *= maxHeight / height));
                        height = maxHeight;
                    }

                    const canvas = document.createElement('canvas');
                    canvas.width = width;
                    canvas.height = height;
                    const ctx = canvas.getContext('2d');
                    ctx.drawImage(img, 0, 0, width, height);

                    canvas.toBlob(
                        (blob) => {
                            if (!blob) return resolve(file);
                            const compressedFile = new File([blob], file.name, {
                                type: file.type === 'image/png' ? 'image/png' : 'image/jpeg',
                                lastModified: Date.now()
                            });
                            resolve(compressedFile.size < file.size ? compressedFile : file);
                        },
                        file.type === 'image/png' ? 'image/png' : 'image/jpeg',
                        quality
                    );
                };
                img.onerror = () => resolve(file);
            };
            reader.onerror = () => resolve(file);
        });
    },

    // Tải ảnh qua endpoint tự host /api/v1/media/upload (nén trước khi gửi, SHA-256 deduplication)
    async taiLenFile(file) {
        const compressedFile = await this.nenAnh(file);
        const formData = new FormData();
        formData.append('file', compressedFile, compressedFile?.name || file?.name || 'upload.png');
        const response = await api.post(`${API_COMMON.MEDIA}/upload`, formData, {
            headers: {
                'Content-Type': undefined
            }
        });
        const payload = response.data?.data;
        if (typeof payload === 'string') return payload;
        return payload?.url || payload?.fileUrl || (payload?.id ? `/api/v1${API_COMMON.MEDIA}/${payload.id}` : '');
    },

    // Chuyển File/Blob thành chuỗi base64 data URL (giữ lại cho chat/review nội bộ)
    fileToDataUrl(file) {
        return new Promise((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = () => resolve(reader.result);
            reader.onerror = () => reject(new Error('Không đọc được tệp'));
            reader.readAsDataURL(file);
        });
    },

    // Lấy danh sách file media đã lưu (chuyển trang 1-based của UI sang 0-based của Spring Pageable)
    async layDanhSachFile(params = {}) {
        const rawPage = Number(params.page);
        const page = Number.isFinite(rawPage) && rawPage > 0 ? rawPage - 1 : 0;
        const size = Number(params.size) > 0 ? Number(params.size) : 20;
        const response = await api.get(API_COMMON.MEDIA, { params: { page, size } });
        const pageData = response.data?.data || {};
        const items = Array.isArray(pageData.content) ? pageData.content : [];
        const normalized = items.map((item) => ({
            ...item,
            fileName: item.originalFilename || item.fileName || item.id,
            fileSize: item.sizeBytes ?? item.fileSize ?? 0,
            filePath: item.url || item.filePath || `/api/v1${API_COMMON.MEDIA}/${item.id}`
        }));
        return {
            ...pageData,
            content: normalized,
            totalElements: pageData.totalElements ?? normalized.length
        };
    },

    // Xóa file media khỏi kho lưu trữ
    async xoaFile(fileId) {
        const response = await api.delete(`${API_COMMON.MEDIA}/${encodeURIComponent(fileId)}`);
        return response.data;
    },

    // Lấy URL file
    layUrlFile(filePath) {
        if (!filePath) return '';
        if (typeof filePath !== 'string') return filePath;
        if (filePath.startsWith('data:') || filePath.startsWith('blob:') || filePath.startsWith('//')) {
            return filePath;
        }

        let cleanPath = filePath.trim();
        // Xử lý các link cũ bị gắn cứng localhost:8080
        if (cleanPath.includes('localhost:8080')) {
            cleanPath = cleanPath.replace(/^https?:\/\/localhost:8080\/?/, '/');
        }

        if (/^https?:\/\//i.test(cleanPath)) {
            return cleanPath;
        }

        const apiBase = import.meta.env.VITE_API_URL || '';
        const resolveWithOrigin = (pathWithLeadingSlash) => {
            if (apiBase.startsWith('http')) {
                try {
                    const origin = new URL(apiBase).origin;
                    return `${origin}${pathWithLeadingSlash}`;
                } catch (e) {}
            }
            return pathWithLeadingSlash;
        };

        cleanPath = cleanPath.replace(/^\/+/, '');
        if (cleanPath.startsWith('api/v1/media/')) {
            return resolveWithOrigin(`/${cleanPath}`);
        }
        if (cleanPath.startsWith('media/')) {
            return resolveWithOrigin(`/api/v1/${cleanPath}`);
        }

        if (cleanPath.startsWith('uploads/')) {
            cleanPath = cleanPath.substring(8);
        }

        return resolveWithOrigin(`/uploads/${cleanPath}`);
    }
};

export default dichVuFile;
