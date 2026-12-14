-- ==============================================================================
-- V1: Full Initial Schema + Role System + Refresh Token + Product Module Alignment
-- ==============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- Bảng Phân Quyền
CREATE TABLE IF NOT EXISTS phan_quyen (
    id VARCHAR(36) PRIMARY KEY,
    ma_phan_quyen VARCHAR(50) UNIQUE,
    ten_phan_quyen VARCHAR(100),
    quyen_han VARCHAR(255),
    mo_ta TEXT,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Nhân Viên (có vai_tro: NHAN_VIEN | QUAN_TRI_VIEN)
CREATE TABLE IF NOT EXISTS nhan_vien (
    id VARCHAR(36) PRIMARY KEY,
    id_phan_quyen VARCHAR(36),
    ma_nhan_vien VARCHAR(50) UNIQUE,
    ten_nhan_vien VARCHAR(255),
    email VARCHAR(100) UNIQUE,
    sdt VARCHAR(15),
    ngay_sinh DATE,
    gioi_tinh BIT,
    ten_tai_khoan VARCHAR(100) UNIQUE,
    mat_khau VARCHAR(255),
    hinh_anh LONGTEXT,
    tinh NVARCHAR(300),
    thanh_pho NVARCHAR(300),
    phuong_xa NVARCHAR(300),
    dia_chi_chi_tiet NVARCHAR(300),
    face_encoding LONGTEXT,
    reset_status VARCHAR(50),
    reset_requested_at DATETIME,
    xoa_mem BIT DEFAULT 0,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_phan_quyen) REFERENCES phan_quyen(id)
);

-- Bảng Địa Chỉ
CREATE TABLE IF NOT EXISTS dia_chi (
    id VARCHAR(36) PRIMARY KEY,
    ma_dia_chi VARCHAR(50) UNIQUE,
    tinh VARCHAR(100),
    thanh_pho VARCHAR(100),
    phuong_xa VARCHAR(100),
    dia_chi_chi_tiet VARCHAR(255),
    ten_nguoi_nhan VARCHAR(255),
    sdt_nguoi_nhan VARCHAR(15),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    id_khach_hang VARCHAR(36),
    la_mac_dinh BIT DEFAULT 0,
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id)
);

-- Bảng Khách Hàng (có vai_tro: KHACH_HANG)
CREATE TABLE IF NOT EXISTS khach_hang (
    id VARCHAR(36) PRIMARY KEY,
    id_dia_chi VARCHAR(36),
    ma_nguoi_dung VARCHAR(50) UNIQUE,
    ten_nguoi_dung VARCHAR(255),
    email VARCHAR(100) UNIQUE,
    ten_tai_khoan VARCHAR(100) UNIQUE,
    mat_khau VARCHAR(255),
    gioi_tinh BIT,
    sdt VARCHAR(15),
    ngay_sinh DATE,
    hinh_anh LONGTEXT,
    ghi_chu TEXT,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    xoa_mem BIT DEFAULT 0,
    diem_tich_luy INT DEFAULT 0,
    hang_thanh_vien VARCHAR(20) DEFAULT 'DONG',
    FOREIGN KEY (id_dia_chi) REFERENCES dia_chi(id)
);

-- Bảng Refresh Token (liên kết với khach_hang hoặc nhan_vien)
CREATE TABLE IF NOT EXISTS refresh_token (
    id VARCHAR(36) PRIMARY KEY,
    token VARCHAR(512) NOT NULL UNIQUE,
    expiry_date TIMESTAMP NOT NULL,
    id_khach_hang VARCHAR(36),
    id_nhan_vien VARCHAR(36),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id) ON DELETE CASCADE,
    FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id) ON DELETE CASCADE
);

-- Các bảng thuộc tính sản phẩm
CREATE TABLE IF NOT EXISTS xuat_xu (
    id VARCHAR(36) PRIMARY KEY,
    ma_xuat_xu VARCHAR(50) UNIQUE,
    ten_xuat_xu VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS muc_dich_chay (
    id VARCHAR(36) PRIMARY KEY,
    ma_muc_dich_chay VARCHAR(50) UNIQUE,
    ten_muc_dich_chay VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS thuong_hieu (
    id VARCHAR(36) PRIMARY KEY,
    ma_thuong_hieu VARCHAR(50) UNIQUE,
    ten_thuong_hieu VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS co_giay (
    id VARCHAR(36) PRIMARY KEY,
    ma_co_giay VARCHAR(50) UNIQUE,
    ten_co_giay VARCHAR(255),
    gia_tri_kich_thuoc VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS chat_lieu (
    id VARCHAR(36) PRIMARY KEY,
    ma_chat_lieu VARCHAR(50) UNIQUE,
    ten_chat_lieu VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS de_giay (
    id VARCHAR(36) PRIMARY KEY,
    ma_de_giay VARCHAR(50) UNIQUE,
    ten_de_giay VARCHAR(255),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS kich_thuoc (
    id VARCHAR(36) PRIMARY KEY,
    ma_kich_thuoc VARCHAR(50) UNIQUE,
    ten_kich_thuoc VARCHAR(255),
    gia_tri_kich_thuoc VARCHAR(50),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS mau_sac (
    id VARCHAR(36) PRIMARY KEY,
    ma_mau_sac VARCHAR(50) UNIQUE,
    ten_mau_sac VARCHAR(255),
    ma_mau_hex VARCHAR(10),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Sản Phẩm
CREATE TABLE IF NOT EXISTS san_pham (
    id VARCHAR(36) PRIMARY KEY,
    id_thuong_hieu VARCHAR(36),
    id_xuat_xu VARCHAR(36),
    id_muc_dich_chay VARCHAR(36),
    id_chat_lieu VARCHAR(36),
    id_de_giay VARCHAR(36),
    id_co_giay VARCHAR(36),
    ma_san_pham VARCHAR(50) UNIQUE,
    ten_san_pham VARCHAR(255),
    gioi_tinh_khach_hang VARCHAR(20) NOT NULL,
    hinh_anh LONGTEXT,
    mo_ta TEXT,
    mo_ta_chi_tiet TEXT,
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_thuong_hieu) REFERENCES thuong_hieu(id),
    FOREIGN KEY (id_xuat_xu) REFERENCES xuat_xu(id),
    FOREIGN KEY (id_muc_dich_chay) REFERENCES muc_dich_chay(id),
    FOREIGN KEY (id_chat_lieu) REFERENCES chat_lieu(id),
    FOREIGN KEY (id_de_giay) REFERENCES de_giay(id),
    FOREIGN KEY (id_co_giay) REFERENCES co_giay(id)
);

-- Bảng Chi Tiết Sản Phẩm
CREATE TABLE IF NOT EXISTS chi_tiet_san_pham (
    id VARCHAR(36) PRIMARY KEY,
    id_san_pham VARCHAR(36),
    id_kich_thuoc VARCHAR(36),
    id_mau_sac VARCHAR(36),
    ma_chi_tiet_san_pham VARCHAR(50) UNIQUE,
    so_luong INT,
    gia_ban DECIMAL(20,2),
    trang_thai INT,
    xoa_mem BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_san_pham) REFERENCES san_pham(id),
    FOREIGN KEY (id_kich_thuoc) REFERENCES kich_thuoc(id),
    FOREIGN KEY (id_mau_sac) REFERENCES mau_sac(id),
    CONSTRAINT uk_ctsp_san_pham_mau_kich_thuoc_xoa_mem UNIQUE (id_san_pham, id_mau_sac, id_kich_thuoc, xoa_mem)
);

-- Bảng Ảnh Chi Tiết Sản Phẩm
CREATE TABLE IF NOT EXISTS anh_chi_tiet_san_pham (
    id VARCHAR(36) PRIMARY KEY,
    id_chi_tiet_san_pham VARCHAR(36),
    duong_dan_anh LONGTEXT,
    hinh_anh_dai_dien BIT,
    mo_ta TEXT,
    xoa_mem BIT DEFAULT 0,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id)
);

-- Bảng Đợt Giảm Giá
CREATE TABLE IF NOT EXISTS dot_giam_gia (
    id VARCHAR(36) PRIMARY KEY,
    ma_dot_giam_gia VARCHAR(50) UNIQUE,
    ten_dot_giam_gia VARCHAR(255),
    loai_giam_gia VARCHAR(50),
    so_tien_giam DECIMAL(20,2),
    dieu_kien_giam_gia DECIMAL(20,2),
    giam_toi_da DECIMAL(20,2),
    ngay_bat_dau BIGINT,
    ngay_ket_thuc BIGINT,
    muc_uu_tien INT,
    mo_ta TEXT,
    is_flash_sale BIT DEFAULT 0,
    khung_gio VARCHAR(255),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Chi Tiết Đợt Giảm Giá
CREATE TABLE IF NOT EXISTS chi_tiet_dot_giam_gia (
    id VARCHAR(36) PRIMARY KEY,
    id_dot_giam_gia VARCHAR(36),
    id_chi_tiet_san_pham VARCHAR(36),
    gia_tri_giam DECIMAL(20,2),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_dot_giam_gia) REFERENCES dot_giam_gia(id),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id)
);

-- Bảng Phiếu Giảm Giá
CREATE TABLE IF NOT EXISTS phieu_giam_gia (
    id VARCHAR(36) PRIMARY KEY,
    ma_phieu_giam_gia VARCHAR(50) UNIQUE,
    ten_phieu VARCHAR(255),
    loai_phieu VARCHAR(50),
    hinh_thuc VARCHAR(50),
    phan_tram_giam_gia INT,
    so_tien_giam DECIMAL(20,2),
    so_luong INT,
    don_hang_toi_thieu DECIMAL(20,2),
    giam_toi_da DECIMAL(20,2),
    ngay_bat_dau BIGINT,
    ngay_ket_thuc BIGINT,
    ghi_chu TEXT,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Phiếu Giảm Giá Cá Nhân
CREATE TABLE IF NOT EXISTS phieu_giam_gia_ca_nhan (
    id VARCHAR(36) PRIMARY KEY,
    id_khach_hang VARCHAR(36),
    id_phieu_giam_gia VARCHAR(36),
    ma_phieu_giam_gia_ca_nhan VARCHAR(50) UNIQUE,
    ngay_nhan BIGINT,
    da_su_dung BIT,
    ngay_su_dung BIGINT,
    xoa_mem BIT DEFAULT 0,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id),
    FOREIGN KEY (id_phieu_giam_gia) REFERENCES phieu_giam_gia(id)
);

-- Bảng Giao Ca
CREATE TABLE IF NOT EXISTS giao_ca (
    id VARCHAR(36) PRIMARY KEY,
    ma_giao_ca VARCHAR(50) UNIQUE,
    id_nhan_vien_trong_ca VARCHAR(36),
    id_nhan_vien_nhan_ca VARCHAR(36),
    thoi_gian_vao_ca BIGINT,
    thoi_gian_ra_ca BIGINT,
    tien_ban_dau DECIMAL(20,2),
    tong_doanh_thu DECIMAL(20,2),
    tien_thuc_te DECIMAL(20,2),
    tien_chenh_lech DECIMAL(20,2),
    ghi_chu NVARCHAR(500),
    trang_thai VARCHAR(50),
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_nhan_vien_trong_ca) REFERENCES nhan_vien(id),
    FOREIGN KEY (id_nhan_vien_nhan_ca) REFERENCES nhan_vien(id)
);

-- Bảng Hóa Đơn
CREATE TABLE IF NOT EXISTS hoa_don (
    id VARCHAR(36) PRIMARY KEY,
    id_phieu_giam_gia VARCHAR(36),
    id_phieu_giam_gia_ca_nhan VARCHAR(36),
    id_khach_hang VARCHAR(36),
    id_nhan_vien VARCHAR(36),
    id_giao_ca VARCHAR(36),
    ma_hoa_don VARCHAR(50) UNIQUE,
    loai_don VARCHAR(50),
    order_type VARCHAR(20) NULL,
    delivery_method VARCHAR(20) NULL,
    phi_van_chuyen DECIMAL(20,2),
    phi_hoan_hang DECIMAL(20,2),
    tong_tien DECIMAL(20,2),
    tong_tien_sau_giam DECIMAL(20,2),
    tien_nguoi_mua DECIMAL(20,2),
    ten_nguoi_nhan VARCHAR(255),
    email_nguoi_nhan VARCHAR(100),
    dia_chi_nguoi_nhan VARCHAR(500),
    so_dien_thoai_nguoi_nhan VARCHAR(15),
    ngay_du_kien_nhan BIGINT,
    ghi_chu TEXT,
    da_hoan_phi BOOLEAN DEFAULT FALSE,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_phieu_giam_gia) REFERENCES phieu_giam_gia(id),
    FOREIGN KEY (id_phieu_giam_gia_ca_nhan) REFERENCES phieu_giam_gia_ca_nhan(id),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id),
    FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id),
    FOREIGN KEY (id_giao_ca) REFERENCES giao_ca(id)
);

-- Bảng Hóa Đơn Chi Tiết
CREATE TABLE IF NOT EXISTS hoa_don_chi_tiet (
    id VARCHAR(36) PRIMARY KEY,
    id_hoa_don VARCHAR(36),
    id_chi_tiet_san_pham VARCHAR(36),
    ma_hoa_don_chi_tiet VARCHAR(50) UNIQUE,
    so_luong INT,
    don_gia DECIMAL(20,2),
    gia_goc DECIMAL(20,2),
    gia_cu DECIMAL(20,2),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don(id),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id)
);

-- Bảng Lịch Sử Trạng Thái Hóa Đơn
CREATE TABLE IF NOT EXISTS lich_su_trang_thai_hoa_don (
    id VARCHAR(36) PRIMARY KEY,
    id_hoa_don VARCHAR(36),
    trang_thai_cu INT,
    trang_thai_moi INT,
    ghi_chu TEXT,
    nguoi_thuc_hien VARCHAR(100),
    ngay_tao BIGINT NOT NULL,
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don(id)
);

-- Bảng Phương Thức Thanh Toán
CREATE TABLE IF NOT EXISTS phuong_thuc_thanh_toan (
    id VARCHAR(36) PRIMARY KEY,
    ma_phuong_thuc_thanh_toan VARCHAR(50) UNIQUE,
    ten_phuong_thuc_thanh_toan VARCHAR(255),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Giao Dịch Thanh Toán
CREATE TABLE IF NOT EXISTS giao_dich_thanh_toan (
    id VARCHAR(36) PRIMARY KEY,
    id_hoa_don VARCHAR(36),
    id_phuong_thuc_thanh_toan VARCHAR(36),
    ma_giao_dich_thanh_toan VARCHAR(50) UNIQUE,
    so_tien DECIMAL(20,2),
    loai_giao_dich VARCHAR(50),
    ma_giao_dich_ngoai VARCHAR(100),
    ma_tham_chieu VARCHAR(100),
    duong_dan_thanh_toan VARCHAR(1000),
    du_lieu_qr TEXT,
    thoi_gian_het_han BIGINT,
    du_lieu_phan_hoi TEXT,
    ngay_tao BIGINT,
    thoi_gian_cap_nhat BIGINT,
    trang_thai INT,
    ghi_chu TEXT,
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don(id),
    FOREIGN KEY (id_phuong_thuc_thanh_toan) REFERENCES phuong_thuc_thanh_toan(id)
);

-- Bảng Ca Làm
CREATE TABLE IF NOT EXISTS ca_lam (
    id VARCHAR(36) PRIMARY KEY,
    ten_ca VARCHAR(255),
    gio_bat_dau TIME,
    gio_ket_thuc TIME,
    mo_ta TEXT,
    xoa_mem BIT DEFAULT 0,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Lịch Làm Việc
CREATE TABLE IF NOT EXISTS lich_lam_viec (
    id VARCHAR(36) PRIMARY KEY,
    id_nhan_vien VARCHAR(36),
    id_ca_lam VARCHAR(36),
    ngay_lam DATE,
    trang_thai_lich VARCHAR(50),
    gio_vao TIME,
    gio_ra TIME,
    ghi_chu TEXT,
    tang_ca BIT DEFAULT 0,
    gio_bat_dau_tang_ca TIME,
    gio_ket_thuc_tang_ca TIME,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id),
    FOREIGN KEY (id_ca_lam) REFERENCES ca_lam(id)
);

-- Bảng Cuộc Hội Thoại
CREATE TABLE IF NOT EXISTS cuoc_hoi_thoai (
    id VARCHAR(36) PRIMARY KEY,
    id_khach_hang VARCHAR(36),
    id_nhan_vien VARCHAR(36),
    id_nhan_vien_nhan VARCHAR(36),
    ma_phien VARCHAR(255),
    da_chap_nhan BIT DEFAULT 0,
    loai_hoi_thoai VARCHAR(50) DEFAULT 'CUSTOMER',
    trang_thai_hoi_thoai VARCHAR(50) DEFAULT 'PENDING',
    danh_gia_chat INT,
    phan_hoi_chat NVARCHAR(500),
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id),
    FOREIGN KEY (id_nhan_vien) REFERENCES nhan_vien(id),
    FOREIGN KEY (id_nhan_vien_nhan) REFERENCES nhan_vien(id)
);

-- Bảng Tin Nhắn
CREATE TABLE IF NOT EXISTS tin_nhan (
    id VARCHAR(36) PRIMARY KEY,
    id_cuoc_hoi_thoai VARCHAR(36),
    loai_nguoi_gui VARCHAR(50),
    id_nguoi_gui VARCHAR(36),
    ten_nguoi_gui VARCHAR(255),
    noi_dung TEXT,
    hinh_anh LONGTEXT,
    da_doc BIT DEFAULT 0,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_cuoc_hoi_thoai) REFERENCES cuoc_hoi_thoai(id)
);

-- Bảng Đánh Giá Sản Phẩm
CREATE TABLE IF NOT EXISTS danh_gia_san_pham (
    id VARCHAR(36) PRIMARY KEY,
    id_hoa_don VARCHAR(36) NOT NULL,
    id_san_pham VARCHAR(36) NOT NULL,
    id_khach_hang VARCHAR(36) NOT NULL,
    diem_danh_gia INT NOT NULL,
    noi_dung NVARCHAR(2000),
    hinh_anh JSON,
    video VARCHAR(500),
    trang_thai VARCHAR(50) DEFAULT 'PENDING',
    phan_hoi_shop TEXT,
    ngay_phan_hoi BIGINT,
    nguoi_phan_hoi VARCHAR(100),
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don(id),
    FOREIGN KEY (id_san_pham) REFERENCES san_pham(id),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id)
);

-- Bảng Kiến Thức AI
CREATE TABLE IF NOT EXISTS kien_thuc_ai (
    id VARCHAR(36) PRIMARY KEY,
    muc_dich VARCHAR(255) NOT NULL,
    tu_khoa TEXT,
    mau_cau_tra_loi TEXT,
    do_uu_tien INT
);

-- Bảng Từ Đồng Nghĩa AI
CREATE TABLE IF NOT EXISTS tu_dong_nghia_ai (
    id VARCHAR(36) PRIMARY KEY,
    tu_goc VARCHAR(255) NOT NULL,
    tu_chuan_hoa VARCHAR(255) NOT NULL
);

-- Bảng Lịch Sử Hoạt Động
CREATE TABLE IF NOT EXISTS lich_su_hoat_dong (
    id VARCHAR(36) PRIMARY KEY,
    hanh_dong VARCHAR(255),
    doi_tuong VARCHAR(255),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Bài Viết Tin Tức
CREATE TABLE IF NOT EXISTS bai_viet_tin_tuc (
    id VARCHAR(36) PRIMARY KEY,
    tieu_de VARCHAR(300) NOT NULL,
    danh_muc VARCHAR(100) NOT NULL,
    hinh_anh LONGTEXT,
    ngay_dang VARCHAR(50),
    tac_gia VARCHAR(120),
    luot_thich INT DEFAULT 0,
    tom_tat TEXT,
    noi_dung LONGTEXT,
    binh_luan_json LONGTEXT,
    hien_thi BIT NOT NULL DEFAULT 1,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Banner Trang Chủ
CREATE TABLE IF NOT EXISTS banner_trang_chu (
    id VARCHAR(36) PRIMARY KEY,
    tieu_de VARCHAR(250) NOT NULL,
    mo_ta_ngan VARCHAR(500),
    nhan_tag VARCHAR(80),
    hinh_anh LONGTEXT,
    duong_dan_dich VARCHAR(255),
    thu_tu INT DEFAULT 1,
    hien_thi BIT NOT NULL DEFAULT 1,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Danh Sách Yêu Thích
CREATE TABLE IF NOT EXISTS danh_sach_yeu_thich (
    id VARCHAR(36) PRIMARY KEY,
    id_khach_hang VARCHAR(36) NOT NULL,
    id_san_pham VARCHAR(36) NOT NULL,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    CONSTRAINT uk_wishlist_kh_sp UNIQUE (id_khach_hang, id_san_pham),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id),
    FOREIGN KEY (id_san_pham) REFERENCES san_pham(id)
);

-- Bảng Lịch Sử Tồn Kho
CREATE TABLE IF NOT EXISTS lich_su_ton_kho (
    id VARCHAR(36) PRIMARY KEY,
    id_chi_tiet_san_pham VARCHAR(36) NOT NULL,
    loai_bien_dong VARCHAR(30) NOT NULL,
    so_luong_thay_doi INT NOT NULL,
    ton_truoc INT NOT NULL,
    ton_sau INT NOT NULL,
    ma_tham_chieu VARCHAR(100),
    ghi_chu VARCHAR(500),
    nguoi_thuc_hien VARCHAR(100),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id)
);

-- Bảng Liên Hệ
CREATE TABLE IF NOT EXISTS lien_he (
    id VARCHAR(36) PRIMARY KEY,
    ten VARCHAR(150) NOT NULL,
    sdt VARCHAR(30),
    email VARCHAR(150),
    chu_de VARCHAR(200),
    noi_dung TEXT,
    trang_thai_xu_ly VARCHAR(30) NOT NULL DEFAULT 'MOI',
    ghi_chu_admin TEXT,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng OTP Quên Mật Khẩu
CREATE TABLE IF NOT EXISTS password_reset_otp (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    otp_code VARCHAR(10) NOT NULL,
    expires_at BIGINT NOT NULL,
    used BIT NOT NULL DEFAULT 0,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100)
);

-- Bảng Thông Báo Có Hàng
CREATE TABLE IF NOT EXISTS thong_bao_co_hang (
    id VARCHAR(36) PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    id_chi_tiet_san_pham VARCHAR(36),
    id_san_pham VARCHAR(36),
    ten_kich_thuoc VARCHAR(50),
    ten_mau_sac VARCHAR(50),
    da_gui BIT NOT NULL DEFAULT 0,
    ngay_gui BIGINT,
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id),
    FOREIGN KEY (id_san_pham) REFERENCES san_pham(id)
);

-- Bảng Yêu Cầu Đổi Trả
CREATE TABLE IF NOT EXISTS yeu_cau_doi_tra (
    id VARCHAR(36) PRIMARY KEY,
    id_hoa_don VARCHAR(36) NOT NULL,
    id_khach_hang VARCHAR(36),
    id_chi_tiet_san_pham VARCHAR(36),
    loai_yeu_cau VARCHAR(30) NOT NULL,
    so_luong INT NOT NULL DEFAULT 1,
    size_mong_muon VARCHAR(30),
    ly_do TEXT,
    trang_thai_xu_ly VARCHAR(30) NOT NULL DEFAULT 'CHO_DUYET',
    ghi_chu_admin TEXT,
    nguoi_duyet VARCHAR(100),
    trang_thai INT,
    ngay_tao BIGINT,
    ngay_cap_nhat BIGINT,
    nguoi_tao VARCHAR(100),
    nguoi_cap_nhat VARCHAR(100),
    FOREIGN KEY (id_hoa_don) REFERENCES hoa_don(id),
    FOREIGN KEY (id_khach_hang) REFERENCES khach_hang(id),
    FOREIGN KEY (id_chi_tiet_san_pham) REFERENCES chi_tiet_san_pham(id)
);

SET FOREIGN_KEY_CHECKS = 1;
