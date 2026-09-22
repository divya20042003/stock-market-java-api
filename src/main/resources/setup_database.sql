-- ====================================================================
-- Master Database Initialization Script
-- Usage in PostgreSQL psql:
--   psql -U postgres -f setup_database.sql
-- ====================================================================

-- 1. Create Database if not exists
SELECT 'CREATE DATABASE product_market_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'product_market_db')\gexec

-- 2. Connect to the database
\c product_market_db;

-- 3. Run Schema Definition
\i schema.sql;

-- 4. Seed Initial Data
\i data.sql;

-- Confirmation
SELECT 'Database product_market_db successfully created and populated!' as Status;
