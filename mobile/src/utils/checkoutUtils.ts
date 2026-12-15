export interface CheckoutRequestPayload {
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

export interface CheckoutAddressInput {
  tinhThanh: string;
  quanHuyen: string;
  phuongXa: string;
  diaChiChiTiet: string;
}

export interface CheckoutItemInput {
  idChiTietSanPham: string;
  soLuong: number;
  giaBan: number;
}

export function buildCheckoutPayload(params: {
  items: CheckoutItemInput[];
  tenNguoiNhan: string;
  soDienThoai: string;
  address: CheckoutAddressInput;
  idPhieuGiamGia?: string;
  phuongThucThanhToan: 'COD' | 'VNPAY' | string;
  ghiChu?: string;
}): CheckoutRequestPayload {
  return {
    items: params.items.map((item) => ({
      idChiTietSanPham: item.idChiTietSanPham,
      soLuong: item.soLuong,
      giaDuKien: item.giaBan,
    })),
    tenNguoiNhan: params.tenNguoiNhan.trim(),
    soDienThoai: params.soDienThoai.trim(),
    diaChi: params.address.diaChiChiTiet.trim(),
    tinhThanh: params.address.tinhThanh.trim(),
    quanHuyen: params.address.quanHuyen.trim(),
    phuongXa: params.address.phuongXa.trim(),
    idPhieuGiamGia: params.idPhieuGiamGia,
    phuongThucThanhToan: params.phuongThucThanhToan,
    ghiChu: params.ghiChu?.trim() || undefined,
  };
}

export function shouldClearCartAfterCheckout(
  paymentMethod: string,
  orderStatus?: string
): boolean {
  if (paymentMethod !== 'VNPAY') return true;
  return orderStatus === 'XAC_NHAN' || orderStatus === 'HOAN_THANH';
}
