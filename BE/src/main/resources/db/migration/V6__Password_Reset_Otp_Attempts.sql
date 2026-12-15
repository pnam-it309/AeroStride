-- Add failed OTP attempt counter to password_reset_otp for brute-force lockout
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE password_reset_otp ADD COLUMN attempt_count INT NOT NULL DEFAULT 0',
    'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'password_reset_otp' AND COLUMN_NAME = 'attempt_count');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
