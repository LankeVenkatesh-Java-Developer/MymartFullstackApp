-- Inventory service schema: inventory_transactions ledger.
-- Migrated from monolith migration V13.
-- NOTE: product_id and order_id are plain ID references (no FK,
-- database-per-service rule). product_name, sku and order_number are
-- denormalized so the ledger remains readable without cross-service joins.

CREATE TABLE inventory_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200),
    sku VARCHAR(80),
    order_id BIGINT NULL,
    order_number VARCHAR(30),
    type VARCHAR(20) NOT NULL,
    quantity INT NOT NULL,
    reference VARCHAR(120),
    created_by VARCHAR(200),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_it_product (product_id),
    INDEX idx_it_order (order_id),
    INDEX idx_it_type (type),
    INDEX idx_it_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
