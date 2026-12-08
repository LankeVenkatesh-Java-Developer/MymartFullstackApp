-- Product service schema: products
-- Migrated from monolith migration V3.
-- NOTE: category_id is a plain ID reference to category-service (no FK,
-- database-per-service rule). stock_quantity remains here for now;
-- inventory-service will own authoritative stock in a later phase.

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(220) NOT NULL UNIQUE,
    description TEXT,
    sku VARCHAR(80) NOT NULL UNIQUE,
    category_id BIGINT NOT NULL,
    brand VARCHAR(100),
    price DECIMAL(10,2) NOT NULL,
    original_price DECIMAL(10,2),
    stock_quantity INT NOT NULL DEFAULT 0,
    images JSON,
    specifications JSON,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    is_featured TINYINT(1) NOT NULL DEFAULT 0,
    is_trending TINYINT(1) NOT NULL DEFAULT 0,
    is_best_seller TINYINT(1) NOT NULL DEFAULT 0,
    is_latest TINYINT(1) NOT NULL DEFAULT 0,
    rating DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    review_count INT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_products_category (category_id),
    INDEX idx_products_status (status),
    INDEX idx_products_price (price),
    INDEX idx_products_brand (brand),
    INDEX idx_products_sku (sku),
    INDEX idx_products_featured (is_featured),
    INDEX idx_products_trending (is_trending),
    INDEX idx_products_bestseller (is_best_seller),
    INDEX idx_products_latest (is_latest),
    FULLTEXT INDEX ft_products_name (name, description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
