import { ref } from 'vue';

const STORAGE_KEY = 'aerostride_recently_viewed';
const MAX_ITEMS = 8;

const readStoredItems = () => {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);
        if (!raw) return [];
        const parsed = JSON.parse(raw);
        return Array.isArray(parsed) ? parsed : [];
    } catch {
        return [];
    }
};

const recentlyViewed = ref(readStoredItems());

export function useRecentlyViewed() {
    const addRecentlyViewed = (product) => {
        if (!product || !product.id) return;
        const entry = {
            id: product.id,
            tenSanPham: product.tenSanPham || product.name || 'Sản phẩm AeroStride',
            tenThuongHieu: product.tenThuongHieu || product.thuongHieu?.tenThuongHieu || 'AEROSTRIDE',
            hinhAnh: product.hinhAnh || product.image || '',
            giaBanThapNhat: product.giaBanThapNhat ?? product.giaBan ?? product.price ?? 0
        };
        const next = [entry, ...recentlyViewed.value.filter((item) => String(item.id) !== String(entry.id))].slice(0, MAX_ITEMS);
        recentlyViewed.value = next;
        try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
        } catch {
            // Ignore quota / storage errors
        }
    };

    const getOtherRecentlyViewed = (currentId) =>
        recentlyViewed.value.filter((item) => String(item.id) !== String(currentId)).slice(0, 4);

    return {
        recentlyViewed,
        addRecentlyViewed,
        getOtherRecentlyViewed
    };
}
