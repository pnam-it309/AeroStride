-- ==============================================================================
-- V7: Sync remaining JPA entity audit/description columns with MySQL schema
-- Ensures Hibernate ddl-auto=validate passes against clean Flyway migrations.
-- ==============================================================================

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE chat_lieu ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'chat_lieu' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE co_giay ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'co_giay' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE de_giay ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'de_giay' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE khach_hang ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'khach_hang' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE kich_thuoc ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'kich_thuoc' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE mau_sac ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'mau_sac' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE muc_dich_chay ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'muc_dich_chay' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE nhan_vien ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'nhan_vien' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE phuong_thuc_thanh_toan ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'phuong_thuc_thanh_toan' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE thuong_hieu ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'thuong_hieu' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE xuat_xu ADD COLUMN mo_ta VARCHAR(255)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'xuat_xu' AND COLUMN_NAME = 'mo_ta');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE cuoc_hoi_thoai ADD COLUMN trang_thai INT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cuoc_hoi_thoai' AND COLUMN_NAME = 'trang_thai');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE tin_nhan ADD COLUMN trang_thai INT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tin_nhan' AND COLUMN_NAME = 'trang_thai');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE giao_dich_thanh_toan ADD COLUMN ngay_cap_nhat BIGINT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'giao_dich_thanh_toan' AND COLUMN_NAME = 'ngay_cap_nhat');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE giao_dich_thanh_toan ADD COLUMN nguoi_cap_nhat VARCHAR(100)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'giao_dich_thanh_toan' AND COLUMN_NAME = 'nguoi_cap_nhat');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE giao_dich_thanh_toan ADD COLUMN nguoi_tao VARCHAR(100)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'giao_dich_thanh_toan' AND COLUMN_NAME = 'nguoi_tao');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_su_trang_thai_hoa_don ADD COLUMN ngay_cap_nhat BIGINT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_su_trang_thai_hoa_don' AND COLUMN_NAME = 'ngay_cap_nhat');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_su_trang_thai_hoa_don ADD COLUMN nguoi_cap_nhat VARCHAR(100)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_su_trang_thai_hoa_don' AND COLUMN_NAME = 'nguoi_cap_nhat');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_su_trang_thai_hoa_don ADD COLUMN nguoi_tao VARCHAR(100)', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_su_trang_thai_hoa_don' AND COLUMN_NAME = 'nguoi_tao');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0, 'ALTER TABLE lich_su_trang_thai_hoa_don ADD COLUMN trang_thai INT', 'SELECT 1')
            FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'lich_su_trang_thai_hoa_don' AND COLUMN_NAME = 'trang_thai');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
