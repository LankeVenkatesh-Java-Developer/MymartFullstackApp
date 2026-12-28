-- MyMart consolidated services - one logical database per deployable app
-- Run once on a fresh MySQL instance.

CREATE DATABASE IF NOT EXISTS mymart_identity_db;
CREATE DATABASE IF NOT EXISTS mymart_catalog_db;
CREATE DATABASE IF NOT EXISTS mymart_commerce_db;
CREATE DATABASE IF NOT EXISTS mymart_platform_db;
