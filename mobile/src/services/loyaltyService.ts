import apiClient, { ApiResponse } from './apiClient';
import { API_PATHS } from '@/config/api';

export interface LoyaltyPackage {
  code: string;
  name: string;
  pointsCost: number;
  discountAmount: number;
  minOrderAmount?: number;
}

export interface LoyaltyStatus {
  diemTichLuy: number;
  hangThanhVien: string;
  packages?: LoyaltyPackage[];
}

export interface RedeemLoyaltyResponse {
  voucherCode: string;
  remainingPoints: number;
  message?: string;
}

export const loyaltyService = {
  async getMyLoyalty(): Promise<LoyaltyStatus> {
    const response = await apiClient.get<ApiResponse<LoyaltyStatus>>(
      API_PATHS.LOYALTY.ME
    );
    return response.data.data;
  },

  async redeem(packageCode: string): Promise<RedeemLoyaltyResponse> {
    const response = await apiClient.post<ApiResponse<RedeemLoyaltyResponse>>(
      API_PATHS.LOYALTY.REDEEM,
      { packageCode }
    );
    return response.data.data;
  },
};
