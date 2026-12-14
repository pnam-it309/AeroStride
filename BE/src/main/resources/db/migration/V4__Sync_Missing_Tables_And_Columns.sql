-- ==============================================================================
-- V4: Idempotent Sync for Existing Databases (Missing 8 Tables & 17 Columns)
-- ==============================================================================

SET FOREIGN_KEY_CHECKS = 0;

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

-- Conditional column additions for MySQL 8.0 / Flyway compatibility
SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE co_giay ADD COLUMN gia_tri_kich_thuoc VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'co_giay' AND COLUMN_NAME = 'gia_tri_kich_thuoc');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE danh_gia_san_pham ADD COLUMN phan_hoi_shop TEXT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'danh_gia_san_pham' AND COLUMN_NAME = 'phan_hoi_shop');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE danh_gia_san_pham ADD COLUMN ngay_phan_hoi BIGINT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'danh_gia_san_pham' AND COLUMN_NAME = 'ngay_phan_hoi');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE danh_gia_san_pham ADD COLUMN nguoi_phan_hoi VARCHAR(100)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'danh_gia_san_pham' AND COLUMN_NAME = 'nguoi_phan_hoi');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE dot_giam_gia ADD COLUMN is_flash_sale BIT DEFAULT 0', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dot_giam_gia' AND COLUMN_NAME = 'is_flash_sale');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE dot_giam_gia ADD COLUMN khung_gio VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'dot_giam_gia' AND COLUMN_NAME = 'khung_gio');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE hoa_don_chi_tiet ADD COLUMN gia_goc DECIMAL(20,2)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hoa_don_chi_tiet' AND COLUMN_NAME = 'gia_goc');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE hoa_don_chi_tiet ADD COLUMN gia_cu DECIMAL(20,2)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'hoa_don_chi_tiet' AND COLUMN_NAME = 'gia_cu');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE khach_hang ADD COLUMN diem_tich_luy INT DEFAULT 0', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'khach_hang' AND COLUMN_NAME = 'diem_tich_luy');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE khach_hang ADD COLUMN hang_thanh_vien VARCHAR(20) DEFAULT ''DONG''', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'khach_hang' AND COLUMN_NAME = 'hang_thanh_vien');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN gio_vao TIME', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'gio_vao');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN gio_ra TIME', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'gio_ra');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN ghi_chu TEXT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'ghi_chu');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN tang_ca BIT DEFAULT 0', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'tang_ca');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN gio_bat_dau_tang_ca TIME', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'gio_bat_dau_tang_ca');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_lam_viec ADD COLUMN gio_ket_thuc_tang_ca TIME', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_lam_viec' AND COLUMN_NAME = 'gio_ket_thuc_tang_ca');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE tin_nhan ADD COLUMN da_doc BIT DEFAULT 0', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tin_nhan' AND COLUMN_NAME = 'da_doc');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET FOREIGN_KEY_CHECKS = 1;
