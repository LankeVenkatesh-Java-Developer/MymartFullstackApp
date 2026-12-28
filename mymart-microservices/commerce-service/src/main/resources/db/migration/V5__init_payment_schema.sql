-- Payment service schema: payments, payment_refunds, payment_gateway_settings,
-- payment_gateway_settings_audit, payment_webhook_events
-- Migrated from monolith migrations V7 and V20.
-- NOTE: order_id and user_id are plain ID references (no FK,
-- database-per-service rule). order_number, customer_name and
-- customer_email are denormalized for admin search/reporting.

CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_number VARCHAR(40) NOT NULL UNIQUE,
    order_id BIGINT NOT NULL,
    order_number VARCHAR(30),
    user_id BIGINT NOT NULL,
    customer_name VARCHAR(200),
    customer_email VARCHAR(200),
    gateway VARCHAR(30) NOT NULL,
    gateway_order_id VARCHAR(120),
    gateway_payment_id VARCHAR(120),
    amount DECIMAL(10,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    method VARCHAR(30),
    signature VARCHAR(500),
    signature_verified TINYINT(1) NOT NULL DEFAULT 0,
    refund_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    refund_id VARCHAR(120),
    failure_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_payments_order (order_id),
    INDEX idx_payments_user (user_id),
    INDEX idx_payments_status (status),
    INDEX idx_payments_gateway_order (gateway_order_id),
    INDEX idx_payments_gateway_payment (gateway_payment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    razorpay_refund_id VARCHAR(120),
    refund_amount DECIMAL(10,2) NOT NULL,
    refund_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    refund_reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_refunds_payment (payment_id),
    INDEX idx_refunds_status (refund_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_gateway_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    gateway_name VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    environment VARCHAR(10) NOT NULL DEFAULT 'TEST',
    key_id VARCHAR(120),
    key_secret_encrypted TEXT,
    webhook_secret_encrypted TEXT,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    enabled TINYINT(1) NOT NULL DEFAULT 0,
    payment_description VARCHAR(255),
    enable_upi TINYINT(1) NOT NULL DEFAULT 1,
    enable_cards TINYINT(1) NOT NULL DEFAULT 1,
    enable_netbanking TINYINT(1) NOT NULL DEFAULT 1,
    enable_wallets TINYINT(1) NOT NULL DEFAULT 1,
    enable_cod TINYINT(1) NOT NULL DEFAULT 0,
    min_transaction_amount DECIMAL(10,2) NOT NULL DEFAULT 1.00,
    max_transaction_amount DECIMAL(10,2) NOT NULL DEFAULT 1000000.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(255),
    UNIQUE KEY uk_pgs_gateway (gateway_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_gateway_settings_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    gateway_name VARCHAR(30) NOT NULL,
    action VARCHAR(30) NOT NULL,
    changed_by VARCHAR(255),
    changes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_pgsa_gateway (gateway_name),
    INDEX idx_pgsa_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE payment_webhook_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(120) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload TEXT,
    processing_status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    error_message VARCHAR(1000),
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL,
    UNIQUE KEY uk_pwe_event (event_id),
    INDEX idx_pwe_type (event_type),
    INDEX idx_pwe_status (processing_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
