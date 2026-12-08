-- MyMart microservices - per-service logical databases
-- Each service owns exactly one schema. Run once on a fresh MySQL instance.

CREATE DATABASE IF NOT EXISTS mymart_user_db;
CREATE DATABASE IF NOT EXISTS mymart_admin_db;
CREATE DATABASE IF NOT EXISTS mymart_category_db;
CREATE DATABASE IF NOT EXISTS mymart_product_db;
CREATE DATABASE IF NOT EXISTS mymart_cart_db;
CREATE DATABASE IF NOT EXISTS mymart_order_db;
CREATE DATABASE IF NOT EXISTS mymart_payment_db;
CREATE DATABASE IF NOT EXISTS mymart_inventory_db;
CREATE DATABASE IF NOT EXISTS mymart_notification_db;
CREATE DATABASE IF NOT EXISTS mymart_review_db;
