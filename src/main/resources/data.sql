-- ====================================================================
-- Product Market Seed Data
-- Database: product_market_db
-- ====================================================================

-- 1. Insert Initial Dashboard Metrics
INSERT INTO dashboard_metrics (
    total_products, total_products_growth, new_products_today,
    total_inventory, total_inventory_growth, new_inventory_units,
    today_sales, today_sales_growth, yesterday_sales,
    today_orders, today_orders_growth, yesterday_orders,
    today_profit, today_profit_growth, yesterday_profit
) VALUES (
    248, 12.0, 27,
    48320, 8.5, 3420,
    485620.00, 16.8, 415230.00,
    1248, 14.3, 1091,
    124850.00, 18.7, 104620.00
);

-- 2. Insert Products
INSERT INTO products (id, name, category, price, stock, today_sold, revenue, status, trend_rate, change_7d, change_30d, is_newly_listed, is_trending, is_declining, icon) VALUES
('p1', 'Smart Watch X1', 'Electronics', 2499.00, 500, 12, 842000.00, 'Growing', 24.5, 18.2, 32.7, TRUE, TRUE, FALSE, 'watch'),
('p2', 'Bluetooth Headphones', 'Electronics', 1899.00, 210, 18, 681000.00, 'Growing', 18.2, 12.8, 26.4, FALSE, TRUE, FALSE, 'headphones'),
('p3', 'Running Shoes', 'Shoes', 2299.00, 320, 28, 592000.00, 'Trending', 16.7, 12.8, 26.4, FALSE, TRUE, FALSE, 'shoes'),
('p4', 'Backpack', 'Accessories', 1499.00, 120, 9, 412000.00, 'Stable', 12.3, 5.2, 12.8, FALSE, FALSE, FALSE, 'backpack'),
('p5', 'T-Shirt', 'Fashion', 799.00, 450, 22, 284000.00, 'Growing', 8.4, 4.7, 11.2, FALSE, FALSE, FALSE, 'tshirt'),
('p6', 'Bluetooth Speaker', 'Electronics', 1599.00, 180, 15, 340000.00, 'Growing', 14.7, 9.5, 21.3, FALSE, TRUE, FALSE, 'speaker'),
('p7', 'Wireless Earbuds', 'Electronics', 1999.00, 300, 0, 150000.00, 'Growing', 9.2, 7.5, 15.0, TRUE, FALSE, FALSE, 'earbuds'),
('p8', 'Smart Lamp', 'Home & Living', 1299.00, 200, 0, 98000.00, 'Growing', 6.4, 5.1, 10.2, TRUE, FALSE, FALSE, 'lamp'),
('p9', 'Old Headphone', 'Electronics', 999.00, 12, 4, 85000.00, 'Declining', -12.4, -9.1, -15.2, FALSE, FALSE, TRUE, 'headphones'),
('p10', 'Classic Bag', 'Accessories', 1199.00, 8, 2, 65000.00, 'Declining', -8.2, -6.0, -11.0, FALSE, FALSE, TRUE, 'bag'),
('p11', 'Formal Shoes', 'Shoes', 2999.00, 15, 3, 90000.00, 'Declining', -5.6, -4.2, -8.0, FALSE, FALSE, TRUE, 'shoes'),
('p12', 'Travel Bottle', 'Accessories', 599.00, 18, 5, 42000.00, 'Growing', 11.0, 8.0, 14.0, TRUE, FALSE, FALSE, 'bottle');

-- 3. Insert Category Performance
INSERT INTO categories (name, share_percentage, revenue_display, trend_rate, color_hex) VALUES
('Electronics', 32, '₹ 1.55L', 18.0, '#3B82F6'),
('Fashion', 21, '₹ 1.02L', -8.0, '#10B981'),
('Shoes', 15, '₹ 0.73L', 3.0, '#F59E0B'),
('Accessories', 12, '₹ 0.58L', 12.0, '#EC4899'),
('Home & Living', 10, '₹ 0.48L', 6.0, '#8B5CF6'),
('Others', 10, '₹ 0.49L', 4.0, '#06B6D4');

-- 4. Insert Sales Performance Curve Points
INSERT INTO sales_performance (period_type, point_label, sales_volume, orders_volume, sort_order) VALUES
('Today', 'Mon', 4.2, 210, 1),
('Today', 'Tue', 5.8, 290, 2),
('Today', 'Wed', 4.8, 240, 3),
('Today', 'Thu', 6.2, 310, 4),
('Today', 'Fri', 6.9, 345, 5),
('Today', 'Sat', 7.8, 390, 6),
('Today', 'Sun', 9.6, 480, 7);

-- 5. Insert Orders
INSERT INTO orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp) VALUES
('ORD-8821', 'Sanjay Reddy', 'Smart Watch X1 (1)', 2499.00, 'Chennai, TN', 'Shipped', 'Today, 12:40 PM'),
('ORD-8820', 'Deepa Nair', 'Wireless Earbuds (2)', 3998.00, 'Bangalore, KA', 'Processing', 'Today, 12:15 PM'),
('ORD-8819', 'Rahul Sharma', 'Running Shoes (1)', 2299.00, 'Mumbai, MH', 'Delivered', 'Today, 11:30 AM'),
('ORD-8818', 'Ananya Roy', 'Smart Lamp (1)', 1299.00, 'Kolkata, WB', 'Shipped', 'Today, 10:45 AM'),
('ORD-8817', 'Manish Verma', 'Backpack (1)', 1499.00, 'Delhi, DL', 'Delivered', 'Today, 09:20 AM'),
('ORD-8816', 'Karthik Raja', 'Bluetooth Speaker (1)', 1599.00, 'Coimbatore, TN', 'Processing', 'Today, 08:50 AM');

-- 6. Insert Transactions
INSERT INTO transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text) VALUES
('TXN-9021', 'Vignesh K.', 'Smart Watch X1', 2499.00, 'UPI / NetBanking', 'Completed', '10 mins ago'),
('TXN-9020', 'Priya Raman', 'Bluetooth Headphones', 1899.00, 'Credit Card', 'Completed', '25 mins ago'),
('TXN-9019', 'Arun Kumar', 'Running Shoes', 2299.00, 'UPI / GPay', 'Completed', '42 mins ago'),
('TXN-9018', 'Siddharth M.', 'Backpack & T-Shirt', 2298.00, 'Debit Card', 'Completed', '1 hour ago'),
('TXN-9017', 'Kavitha S.', 'Smart Lamp', 1299.00, 'UPI / PhonePe', 'Completed', '1.5 hours ago');

-- 7. Insert Market Highlights
INSERT INTO market_highlights (section_type, product_name, change_value, badge_label, is_positive, icon) VALUES
('TRENDING', 'Smart Watch X1', '+24.5%', NULL, TRUE, 'watch'),
('TRENDING', 'Running Shoes', '+18.2%', NULL, TRUE, 'shoes'),
('TRENDING', 'Bluetooth Speaker', '+14.7%', NULL, TRUE, 'speaker'),
('NEWLY_LISTED', 'Gaming Mouse', NULL, 'NEW', TRUE, 'mouse'),
('NEWLY_LISTED', 'Travel Bottle', NULL, 'NEW', TRUE, 'bottle'),
('NEWLY_LISTED', 'Smart Lamp', NULL, 'NEW', TRUE, 'lamp'),
('DECLINING', 'Old Headphone', '-12.4%', NULL, FALSE, 'headphones'),
('DECLINING', 'Classic Bag', '-8.2%', NULL, FALSE, 'bag'),
('DECLINING', 'Formal Shoes', '-5.6%', NULL, FALSE, 'shoes');

-- 8. Insert Low Stock Alerts
INSERT INTO low_stock_alerts (product_name, remaining_units, threshold, icon, alert_level) VALUES
('Wireless Earbuds', 8, 20, 'earbuds', 'CRITICAL'),
('Old Headphone', 12, 20, 'headphones', 'CRITICAL'),
('Running Shoes', 15, 20, 'shoes', 'WARNING'),
('Travel Bottle', 18, 20, 'bottle', 'WARNING');

-- 9. Insert System Settings
INSERT INTO system_settings (setting_key, setting_value, description) VALUES
('BASE_CURRENCY', 'INR', 'Base operational currency'),
('CURRENCY_SYMBOL', '₹', 'Currency display symbol'),
('LOW_STOCK_THRESHOLD', '20', 'Threshold to trigger low stock warnings'),
('AUTO_SUPPLIER_REORDER', 'true', 'Automatically create PO when units < 15'),
('ADMIN_NAME', 'Admin', 'Platform administrator display name'),
('ADMIN_ROLE', 'Super Admin', 'Admin role clearance');
