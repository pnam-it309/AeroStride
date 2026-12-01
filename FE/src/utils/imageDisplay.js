import dichVuFile from '@/services/core/dichVuFile';

const PLACEHOLDER_DOMAINS = ['placeholder.com', 'dummyimage.com'];

export const parseSafeUrl = (url) => {
    if (!url || typeof url !== 'string') return null;
    const trimmed = url.trim();
    if (!trimmed) return null;
    try {
        const normalized = trimmed.startsWith('//') ? `https:${trimmed}` : trimmed;
        return new URL(normalized);
    } catch {
        return null;
    }
};

export const getUrlHostname = (url) => {
    const parsed = parseSafeUrl(url);
    return parsed ? parsed.hostname.toLowerCase() : '';
};

export const isHostMatch = (hostname, domain) => {
    if (!hostname || !domain) return false;
    const host = hostname.toLowerCase();
    const target = domain.toLowerCase();
    return host === target || host.endsWith(`.${target}`);
};

export const isPlaceholderImageUrl = (url) => {
    const host = getUrlHostname(url);
    if (!host) return false;
    return PLACEHOLDER_DOMAINS.some((domain) => isHostMatch(host, domain));
};

/**
 * Tối ưu URL hình ảnh (Unsplash, Cloudinary, etc.) để tải cực nhanh với kích thước & chất lượng phù hợp
 */
export const optimizeImageUrl = (url, width = 800, quality = 75) => {
    if (!url || typeof url !== 'string') return url || '';
    const clean = url.trim();

    // Nếu là base64 hoặc local blob -> giữ nguyên
    if (clean.startsWith('data:') || clean.startsWith('blob:')) return clean;

    const parsed = parseSafeUrl(clean);
    if (!parsed) return clean;
    const host = parsed.hostname.toLowerCase();

    // 1. Tối ưu Unsplash CDN: tự động chỉnh w, q, auto=format, fit=crop (giảm từ 4MB xuống ~40KB)
    if (host === 'images.unsplash.com') {
        parsed.searchParams.set('w', String(width));
        parsed.searchParams.set('q', String(quality));
        parsed.searchParams.set('auto', 'format');
        parsed.searchParams.set('fit', 'crop');
        return parsed.toString();
    }

    // 2. Tối ưu Cloudinary CDN
    if (host === 'res.cloudinary.com' && parsed.pathname.includes('/upload/')) {
        if (!parsed.pathname.includes('/upload/f_auto,q_auto')) {
            parsed.pathname = parsed.pathname.replace('/upload/', `/upload/f_auto,q_auto,w_${width}/`);
            return parsed.toString();
        }
    }

    return clean;
};

// Hàm này trả về một URL hiển thị được cho thẻ <img>:
//  - data:/blob:/http(s): giữ nguyên và tối ưu CDN
//  - đường dẫn tương đối (vd /uploads/..., uploads/..., file ID, path): tự động phân giải qua dichVuFile
export const getDisplayImageUrl = (value, width = 800, quality = 75) => {
    if (!value || typeof value !== 'string') {
        return value || '';
    }
    const resolved = dichVuFile.layUrlFile(value);
    return optimizeImageUrl(resolved, width, quality);
};
