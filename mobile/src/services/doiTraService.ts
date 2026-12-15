import apiClient, { ApiResponse } from './apiClient';
import { API_PATHS } from '@/config/api';

export interface DoiTraRequestItem {
  id: string;
  loaiYeuCau: 'DOI_SIZE' | 'TRA_HANG' | string;
  soLuong: number;
  sizeMongMuon?: string | null;
  lyDo: string;
  trangThaiXuLy: string;
  phanHoiAdmin?: string | null;
  tenSanPham?: string | null;
  kichThuocCu?: string | null;
  ngayTao?: number;
}

export interface CreateDoiTraPayload {
  idHoaDon: string;
  idChiTietSanPham?: string;
  loaiYeuCau: 'DOI_SIZE' | 'TRA_HANG';
  soLuong: number;
  sizeMongMuon?: string;
  lyDo: string;
}

export const doiTraService = {
  async getByOrder(orderId: string): Promise<DoiTraRequestItem[]> {
    const response = await apiClient.get<ApiResponse<DoiTraRequestItem[]>>(
      API_PATHS.DOI_TRA.BY_ORDER(orderId)
    );
    return response.data.data || [];
  },

  async createRequest(payload: CreateDoiTraPayload): Promise<DoiTraRequestItem> {
    const response = await apiClient.post<ApiResponse<DoiTraRequestItem>>(
      API_PATHS.DOI_TRA.CREATE,
      payload
    );
    return response.data.data;
  },
};
