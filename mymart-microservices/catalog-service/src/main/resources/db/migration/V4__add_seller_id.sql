-- Seller ownership for products (multi-vendor marketplace).
-- NULL = platform/admin-owned product (backward compatible).
ALTER TABLE products
    ADD COLUMN seller_id BIGINT NULL AFTER category_id,
    ADD INDEX idx_products_seller_id (seller_id);
