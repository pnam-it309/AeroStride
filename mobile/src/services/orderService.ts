/**
 * Order Service - matches BE CustomerOrderController endpoints
 */

import apiClient, { ApiResponse } from './apiClient';
import { API_PATHS } from '@/config/api';

// Matches BE CustomerOrderResponse.OrderItemResponse
export interface OrderItem {
  id: string;
  idChiTietSanPham: string;
  idSanPham: string;
  tenSanPham: string;
  hinhAnh: string;
  tenMauSac: string;
  tenKichThuoc: string;
  donGia: number;
  soLuong: number;
  thanhTien: number;
}

// Matches BE CustomerOrderResponse.OrderStatusHistory
export interface OrderStatusHistory {
  trangThai: string;
  trangThaiDisplay: string;
  thoiGian: number;
  ghiChu: string;
}

// Matches BE CustomerOrderResponse
export interface Order {
  id: string;
  maHoaDon: string;
  trangThai: string;
  trangThaiDisplay: string;
  tongTien: number;
  phiVanChuyen: number;
  tongTienSauGiam: number;
  tienGiam: number;
  diaChiNguoiNhan: string;
  soDienThoaiNguoiNhan: string;
  tenNguoiNhan: string;
  ghiChu: string;
  loaiDon: string;
  phuongThucThanhToan: string;
  ngayTao: number;
  ngayCapNhat: number;
  ngayDuKienNhan: number;
  tenVoucher: string;
  maVoucher: string;

  // Permission and status flags
  laTienMat?: boolean;
  daThanhToan?: boolean;
  daSuaThongTin?: boolean;
  choPhepSuaThongTin?: boolean;
  choPhepSuaSanPham?: boolean;
  choPhepHuy?: boolean;
  choPhepThanhToanLai?: boolean;
  tienHoanTraTruoc?: number;
  phuPhiCanThu?: number;

  items: OrderItem[];
  lichSuTrangThai: OrderStatusHistory[];
}

export interface UpdateShippingRequest {
  tenNguoiNhan: string;
  soDienThoaiNguoiNhan: string;
  diaChiNguoiNhan: string;
  ghiChu?: string;
}

export interface UpdateItemsRequest {
  items: {
    idChiTietSanPham: string;
    soLuong: number;
  }[];
}

// Matches BE CustomerOrderCheckoutRequest
export interface CheckoutRequest {
  items: {
    idChiTietSanPham: string;
    soLuong: number;
    giaDuKien: number;
  }[];
  tenNguoiNhan: string;
  soDienThoai: string;
  diaChi: string;
  tinhThanh?: string;
  quanHuyen?: string;
  phuongXa?: string;
  idPhieuGiamGia?: string;
  phuongThucThanhToan: string;
  ghiChu?: string;
}

export interface Voucher {
  id: string;
  ma: string;
  ten: string;
  loaiPhieu: string;
  hinhThuc: string;
  phanTramGiamGia?: number;
  soTienGiam?: number;
  ngayBatDau: number;
  ngayKetThuc: number;
  soLuong: number;
  donHangToiThieu?: number;
  giamToiDa?: number;
  trangThai: string;
}

export function createCheckoutIdempotencyKey(): string {
  const randomPart = Math.random().toString(36).slice(2, 10);
  return `chk-${Date.now()}-${randomPart}`;
}

export const orderService = {
  async checkout(data: CheckoutRequest, idempotencyKey?: string): Promise<Order> {
    const response = await apiClient.post<ApiResponse<Order>>(
      API_PATHS.ORDER.CHECKOUT,
      data,
      idempotencyKey ? { headers: { 'Idempotency-Key': idempotencyKey } } : undefined
    );
    return response.data.data;
  },

  async getMyOrders(trangThai?: string): Promise<Order[]> {
    const response = await apiClient.get<ApiResponse<Order[]>>(
      API_PATHS.ORDER.MY_ORDERS,
      { params: trangThai ? { trangThai } : {} }
    );
    return response.data.data;
  },

  async getOrderDetail(id: string): Promise<Order> {
    const response = await apiClient.get<ApiResponse<Order>>(
      API_PATHS.ORDER.DETAIL(id)
    );
    return response.data.data;
  },

  async cancelOrder(id: string): Promise<void> {
    await apiClient.put(API_PATHS.ORDER.CANCEL(id));
  },

  async updateShippingInfo(id: string, data: UpdateShippingRequest): Promise<Order> {
    const response = await apiClient.put<ApiResponse<Order>>(
      API_PATHS.ORDER.UPDATE_SHIPPING(id),
      data
    );
    return response.data.data;
  },

  async updateItems(id: string, data: UpdateItemsRequest): Promise<Order> {
    const response = await apiClient.put<ApiResponse<Order>>(
      API_PATHS.ORDER.UPDATE_ITEMS(id),
      data
    );
    return response.data.data;
  },

  async getAvailableVouchers(tongTien?: number): Promise<Voucher[]> {
    const response = await apiClient.get<ApiResponse<Voucher[]>>(
      API_PATHS.ORDER.VOUCHERS,
      { params: tongTien ? { tongTien } : {} }
    );
    return response.data.data;
  },

  // Tạo URL thanh toán VNPay cho đơn đã tạo (BE returns the URL string)
  async createVnPayUrl(id: string, returnUrl: string): Promise<string> {
    const response = await apiClient.post<ApiResponse<string>>(
      API_PATHS.ORDER.VNPAY_URL(id),
      null,
      { params: { returnUrl } }
    );
    return response.data.data;
  },

  async trackOrder(maHoaDon?: string, soDienThoai?: string): Promise<Order[]> {
    const params: Record<string, string> = {};
    if (maHoaDon?.trim()) params.maHoaDon = maHoaDon.trim();
    if (soDienThoai?.trim()) params.soDienThoai = soDienThoai.trim();
    const response = await apiClient.get<ApiResponse<Order | Order[]>>(
      API_PATHS.ORDER.TRACK,
      { params }
    );
    const data = response.data.data;
    if (!data) return [];
    return Array.isArray(data) ? data : [data];
  },
};
