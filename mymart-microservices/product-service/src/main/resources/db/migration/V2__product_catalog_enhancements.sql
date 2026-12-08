-- Product catalog enhancements: richer merchandising fields and primary image support.
-- Existing rows are preserved; new columns are nullable or have safe defaults.

ALTER TABLE products
    ADD COLUMN short_description VARCHAR(500) NULL AFTER description,
    ADD COLUMN tax_percent DECIMAL(5,2) NULL AFTER brand,
    ADD COLUMN weight DECIMAL(10,3) NULL AFTER tax_percent,
    ADD COLUMN dimensions VARCHAR(100) NULL AFTER weight,
    ADD COLUMN min_stock_level INT NOT NULL DEFAULT 0 AFTER stock_quantity,
    ADD COLUMN primary_image_url VARCHAR(500) NULL AFTER images;
