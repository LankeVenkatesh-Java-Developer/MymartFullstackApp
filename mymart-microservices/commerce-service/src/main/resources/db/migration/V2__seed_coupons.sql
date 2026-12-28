-- Seed sample coupons so the coupon feature is usable out of the box.
-- Idempotent: safe to run on databases that already have these codes.

INSERT INTO coupons (code, description, discount_type, discount_value, min_order_amount, max_discount, usage_limit, used_count, start_date, end_date, is_active, created_at, updated_at)
VALUES
    ('WELCOME10', '10% off on orders above ₹500 (max ₹100 off)', 'PERCENTAGE', 10.00, 500.00, 100.00, NULL, 0, NULL, NULL, 1, NOW(), NOW()),
    ('FLAT100', 'Flat ₹100 off on orders above ₹999', 'FIXED', 100.00, 999.00, NULL, NULL, 0, NULL, NULL, 1, NOW(), NOW()),
    ('SAVE15', '15% off on orders above ₹1500 (max ₹200 off)', 'PERCENTAGE', 15.00, 1500.00, 200.00, NULL, 0, NULL, NULL, 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    description = VALUES(description),
    discount_type = VALUES(discount_type),
    discount_value = VALUES(discount_value),
    min_order_amount = VALUES(min_order_amount),
    max_discount = VALUES(max_discount),
    is_active = VALUES(is_active),
    updated_at = NOW();
