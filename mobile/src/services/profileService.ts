/**
 * Profile Service - matches BE CustomerProfileController endpoints
 */

import apiClient, { ApiResponse } from './apiClient';
import { API_PATHS } from '@/config/api';

// Matches BE CustomerProfileResponse
export interface CustomerProfile {
  id: string;
  tenTaiKhoan: string;
  email: string;
  ten: string;
  sdt: string;
  diaChiChiTiet?: string;
  phuongXa?: string;
  quanHuyen?: string;
  tinhThanh?: string;
  hinhAnh?: string;
}

// Matches BE CustomerUpdateProfileRequest
export interface UpdateProfileRequest {
  ten: string;
  sdt: string;
  hinhAnh?: string;
}

// Matches BE CustomerChangePasswordRequest
export interface ChangePasswordRequest {
  matKhauCu: string;
  matKhauMoi: string;
  xacNhanMatKhau: string;
}

export interface CustomerAddress {
  id: string;
  tinhThanh: string;
  quanHuyen: string;
  phuongXa: string;
  diaChiChiTiet: string;
  laMacDinh?: boolean;
}

export interface AddressRequest {
  tinhThanh: string;
  quanHuyen: string;
  phuongXa: string;
  diaChiChiTiet: string;
  laMacDinh?: boolean;
}

export const profileService = {
  async getMyProfile(): Promise<CustomerProfile> {
    const response = await apiClient.get<ApiResponse<CustomerProfile>>(
      API_PATHS.PROFILE.ME
    );
    return response.data.data;
  },

  async updateProfile(data: UpdateProfileRequest): Promise<string> {
    const response = await apiClient.put<ApiResponse<string>>(
      API_PATHS.PROFILE.UPDATE,
      data
    );
    return response.data.data;
  },

  async changePassword(data: ChangePasswordRequest): Promise<string> {
    const response = await apiClient.put<ApiResponse<string>>(
      API_PATHS.PROFILE.CHANGE_PASSWORD,
      data
    );
    return response.data.data;
  },

  async getAddresses(): Promise<CustomerAddress[]> {
    const response = await apiClient.get<ApiResponse<CustomerAddress[]>>(
      API_PATHS.PROFILE.ADDRESSES
    );
    return response.data.data || [];
  },

  async addAddress(data: AddressRequest): Promise<CustomerAddress> {
    const response = await apiClient.post<ApiResponse<CustomerAddress>>(
      API_PATHS.PROFILE.ADDRESSES,
      data
    );
    return response.data.data;
  },

  async updateAddress(id: string, data: AddressRequest): Promise<CustomerAddress> {
    const response = await apiClient.put<ApiResponse<CustomerAddress>>(
      API_PATHS.PROFILE.ADDRESS_BY_ID(id),
      data
    );
    return response.data.data;
  },

  async deleteAddress(id: string): Promise<void> {
    await apiClient.delete(API_PATHS.PROFILE.ADDRESS_BY_ID(id));
  },

  async setDefaultAddress(id: string): Promise<void> {
    await apiClient.patch(API_PATHS.PROFILE.ADDRESS_DEFAULT(id));
  },
};
