-- ====================================================================
-- Product Market & Stock Management Database Schema
-- Compatible with PostgreSQL 14+, MySQL 8+, and ANSI SQL
-- Database: product_market_db
-- ====================================================================

-- 1. Products Table (Tracks products, stock, pricing, and market velocities)
CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(100) NOT NULL,
    price NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    stock INT NOT NULL DEFAULT 0,
    today_sold INT NOT NULL DEFAULT 0,
    revenue NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(50) NOT NULL DEFAULT 'Growing', -- 'Growing', 'Trending', 'Stable', 'Declining'
    trend_rate NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    change_7d NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    change_30d NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    is_newly_listed BOOLEAN NOT NULL DEFAULT FALSE,
    is_trending BOOLEAN NOT NULL DEFAULT FALSE,
    is_declining BOOLEAN NOT NULL DEFAULT FALSE,
    icon VARCHAR(50) DEFAULT 'box',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_products_category ON products(category);
CREATE INDEX IF NOT EXISTS idx_products_status ON products(status);

-- 2. Category Performance Table
CREATE TABLE IF NOT EXISTS categories (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    share_percentage INT NOT NULL DEFAULT 0,
    revenue_display VARCHAR(50) NOT NULL,
    trend_rate NUMERIC(6, 2) NOT NULL DEFAULT 0.00,
    color_hex VARCHAR(20) NOT NULL
);

-- 3. Dashboard KPI Metrics Table
CREATE TABLE IF NOT EXISTS dashboard_metrics (
    id SERIAL PRIMARY KEY,
    metric_date DATE NOT NULL DEFAULT CURRENT_DATE,
    total_products INT NOT NULL,
    total_products_growth NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    new_products_today INT NOT NULL DEFAULT 0,
    total_inventory INT NOT NULL,
    total_inventory_growth NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    new_inventory_units INT NOT NULL DEFAULT 0,
    today_sales NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    today_sales_growth NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    yesterday_sales NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    today_orders INT NOT NULL DEFAULT 0,
    today_orders_growth NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    yesterday_orders INT NOT NULL DEFAULT 0,
    today_profit NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    today_profit_growth NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    yesterday_profit NUMERIC(14, 2) NOT NULL DEFAULT 0.00,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. Sales Performance Timeseries Table
CREATE TABLE IF NOT EXISTS sales_performance (
    id SERIAL PRIMARY KEY,
    period_type VARCHAR(20) NOT NULL DEFAULT 'Today', -- 'Today', '7 Days', '30 Days', '6 Months', '1 Year'
    point_label VARCHAR(50) NOT NULL,
    sales_volume NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    orders_volume INT NOT NULL DEFAULT 0,
    sort_order INT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sales_period ON sales_performance(period_type);

-- 5. Customer Orders Fulfillment Table
CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(50) PRIMARY KEY,
    customer_name VARCHAR(150) NOT NULL,
    items_summary TEXT NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    delivery_address VARCHAR(255) NOT NULL,
    fulfillment_status VARCHAR(50) NOT NULL DEFAULT 'Processing', -- 'Delivered', 'Shipped', 'Processing'
    order_timestamp VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. Financial Transactions Log Table
CREATE TABLE IF NOT EXISTS transactions (
    id VARCHAR(50) PRIMARY KEY,
    customer_name VARCHAR(150) NOT NULL,
    purchased_items TEXT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    payment_method VARCHAR(100) NOT NULL,
    payment_status VARCHAR(50) NOT NULL DEFAULT 'Completed',
    timestamp_text VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 7. Market Highlights & Sentiment Table
CREATE TABLE IF NOT EXISTS market_highlights (
    id SERIAL PRIMARY KEY,
    section_type VARCHAR(50) NOT NULL, -- 'TRENDING', 'NEWLY_LISTED', 'DECLINING'
    product_name VARCHAR(150) NOT NULL,
    change_value VARCHAR(50),
    badge_label VARCHAR(50),
    is_positive BOOLEAN DEFAULT TRUE,
    icon VARCHAR(50) DEFAULT 'box'
);

-- 8. Low Stock & Warehouse Alerts Table
CREATE TABLE IF NOT EXISTS low_stock_alerts (
    id SERIAL PRIMARY KEY,
    product_name VARCHAR(150) NOT NULL,
    remaining_units INT NOT NULL,
    threshold INT NOT NULL DEFAULT 20,
    icon VARCHAR(50) DEFAULT 'box',
    alert_level VARCHAR(20) DEFAULT 'CRITICAL'
);

-- 9. System & Store Configuration Table
CREATE TABLE IF NOT EXISTS system_settings (
    id SERIAL PRIMARY KEY,
    setting_key VARCHAR(100) UNIQUE NOT NULL,
    setting_value TEXT NOT NULL,
    description VARCHAR(255)
);
