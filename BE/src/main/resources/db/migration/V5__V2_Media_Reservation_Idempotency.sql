-- AeroStride v2.0.0: Self-hosted Media Storage, Inventory Reservation & Idempotency Records

CREATE TABLE IF NOT EXISTS media_asset (
    id VARCHAR(36) NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    etag VARCHAR(80) NOT NULL,
    width INT NULL,
    height INT NULL,
    original_filename VARCHAR(255) NULL,
    data MEDIUMBLOB NOT NULL,
    created_by VARCHAR(100) NULL,
    created_at BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_media_asset_sha256 (sha256),
    KEY idx_media_asset_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS inventory_reservation (
    id VARCHAR(36) NOT NULL,
    hoa_don_id VARCHAR(36) NOT NULL,
    chi_tiet_san_pham_id VARCHAR(36) NOT NULL,
    so_luong INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at BIGINT NOT NULL,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NULL,
    PRIMARY KEY (id),
    KEY idx_inv_res_hoa_don (hoa_don_id),
    KEY idx_inv_res_status_expires (status, expires_at),
    KEY idx_inv_res_ctsp (chi_tiet_san_pham_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS idempotency_record (
    id VARCHAR(200) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    scope VARCHAR(64) NOT NULL,
    response_status INT NOT NULL,
    response_body LONGTEXT NULL,
    created_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotency_key_scope (idempotency_key, scope),
    KEY idx_idempotency_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
