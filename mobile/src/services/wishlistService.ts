import apiClient, { ApiResponse } from './apiClient';
import { API_PATHS } from '@/config/api';

export interface WishlistProduct {
  id: string;
  maSanPham?: string;
  tenSanPham: string;
  tenThuongHieu?: string;
  giaThapNhat?: number;
  giaCaoNhat?: number;
  hinhAnhDaiDien?: string;
}

export const wishlistService = {
  async getWishlist(): Promise<WishlistProduct[]> {
    const response = await apiClient.get<ApiResponse<WishlistProduct[]>>(
      API_PATHS.WISHLIST.LIST
    );
    return response.data.data || [];
  },

  async add(sanPhamId: string): Promise<void> {
    await apiClient.post(API_PATHS.WISHLIST.ITEM(sanPhamId));
  },

  async remove(sanPhamId: string): Promise<void> {
    await apiClient.delete(API_PATHS.WISHLIST.ITEM(sanPhamId));
  },

  async sync(productIds: string[]): Promise<WishlistProduct[]> {
    const response = await apiClient.post<ApiResponse<WishlistProduct[]>>(
      API_PATHS.WISHLIST.SYNC,
      productIds
    );
    return response.data.data || [];
  },
};
