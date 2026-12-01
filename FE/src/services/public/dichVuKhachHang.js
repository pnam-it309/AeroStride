import apiService from '../apiService';

export const dichVuKhachHang = {
    _cachedCustomerProfile: null,

    // Lấy thông tin cá nhân của khách hàng đang đăng nhập (có cache tránh gọi lại)
    layThongTinCaNhan: async (forceRefresh = false) => {
        if (!forceRefresh && dichVuKhachHang._cachedCustomerProfile) {
            return dichVuKhachHang._cachedCustomerProfile;
        }
        try {
            const response = await apiService.get('/customer/profile/me');
            if (response.data) {
                dichVuKhachHang._cachedCustomerProfile = response.data;
            }
            return response.data;
        } catch (error) {
            throw error;
        }
    },

    // Cập nhật thông tin cá nhân
    capNhatHoSo: async (data) => {
        dichVuKhachHang._cachedCustomerProfile = null;
        try {
            const response = await apiService.put('/customer/profile/update', data);
            if (response.data) {
                dichVuKhachHang._cachedCustomerProfile = response.data;
            }
            return response.data;
        } catch (error) {
            throw error;
        }
    },

    // Đổi mật khẩu
    doiMatKhau: async (data) => {
        try {
            const response = await apiService.put('/customer/profile/change-password', data);
            return response.data;
        } catch (error) {
            throw error;
        }
    },

    // Lấy sổ địa chỉ của khách hàng
    layDanhSachDiaChi: async () => {
        try {
            const response = await apiService.get('/customer/profile/addresses');
            return response.data;
        } catch (error) {
            throw error;
        }
    },

    // Thêm nhanh địa chỉ mới
    themDiaChiMoi: async (data) => {
        try {
            const response = await apiService.post('/customer/profile/addresses', data);
            return response.data;
        } catch (error) {
            throw error;
        }
    },

    // Cập nhật địa chỉ
    capNhatDiaChi: async (id, data) => {
        const response = await apiService.put(`/customer/profile/addresses/${id}`, data);
        return response.data;
    },

    // Xóa địa chỉ
    xoaDiaChi: async (id) => {
        const response = await apiService.delete(`/customer/profile/addresses/${id}`);
        return response.data;
    },

    // Đặt địa chỉ mặc định
    datDiaChiMacDinh: async (id) => {
        const response = await apiService.patch(`/customer/profile/addresses/${id}/default`);
        return response.data;
    }
};
