import apiService from '../apiService';

export const dichVuYeuThich = {
    layDanhSach: async () => {
        const res = await apiService.get('/customer/wishlist');
        return res.data?.data || [];
    },
    them: async (sanPhamId) => {
        const res = await apiService.post(`/customer/wishlist/${sanPhamId}`);
        return res.data;
    },
    xoa: async (sanPhamId) => {
        const res = await apiService.delete(`/customer/wishlist/${sanPhamId}`);
        return res.data;
    },
    dongBo: async (productIds = []) => {
        const res = await apiService.post('/customer/wishlist/sync', productIds);
        return res.data;
    }
};
