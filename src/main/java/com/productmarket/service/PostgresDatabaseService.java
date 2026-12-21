package com.productmarket.service;

import java.net.URI;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Direct PostgreSQL Database Service querying product_market_db.
 */
public class PostgresDatabaseService {
    private static final ThreadLocal<String> LAST_ERROR = new ThreadLocal<>();

    public static String getLastError() {
        String err = LAST_ERROR.get();
        LAST_ERROR.remove();
        return err;
    }

    private static String generateUniqueOrderId(Connection conn) throws SQLException {
        String checkSql = "SELECT 1 FROM orders WHERE id = ?";
        for (int attempt = 0; attempt < 25; attempt++) {
            String candidate = "ORD-" + (1000 + ThreadLocalRandom.current().nextInt(9000));
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return candidate;
                    }
                }
            }
        }
        return "ORD-" + System.currentTimeMillis();
    }
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/product_market_db";
    private static final String DEFAULT_USER = "postgres";
    private static final String DEFAULT_PASS = "postgres";

    private static final String URL;
    private static final String USER;
    private static final String PASS;

    static {
        String envUrl = System.getenv("DB_URL");
        String envDatabaseUrl = System.getenv("DATABASE_URL");
        String envUser = System.getenv("DB_USER");
        String envPass = System.getenv("DB_PASS");

        String resolvedUrl = DEFAULT_URL;
        String resolvedUser = (envUser != null && !envUser.isBlank()) ? envUser : DEFAULT_USER;
        String resolvedPass = (envPass != null && !envPass.isBlank()) ? envPass : DEFAULT_PASS;

        if (envUrl != null && !envUrl.isBlank()) {
            resolvedUrl = envUrl.trim();
        } else if (envDatabaseUrl != null && !envDatabaseUrl.isBlank()) {
            String raw = envDatabaseUrl.trim();
            if (raw.startsWith("jdbc:")) {
                resolvedUrl = raw;
            } else if (raw.startsWith("postgres://") || raw.startsWith("postgresql://")) {
                try {
                    URI uri = new URI(raw);
                    String userInfo = uri.getUserInfo();
                    if (userInfo != null && !userInfo.isEmpty()) {
                        String[] parts = userInfo.split(":", 2);
                        if ((envUser == null || envUser.isBlank()) && parts.length > 0 && !parts[0].isEmpty()) {
                            resolvedUser = parts[0];
                        }
                        if ((envPass == null || envPass.isBlank()) && parts.length > 1) {
                            resolvedPass = parts[1];
                        }
                    }
                    int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                    String path = uri.getPath() != null ? uri.getPath() : "/product_market_db";
                    String query = uri.getQuery() != null ? "?" + uri.getQuery() : "";
                    resolvedUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + path + query;
                } catch (Exception e) {
                    System.err.println("Failed to parse DATABASE_URL, falling back to default: " + e.getMessage());
                }
            }
        }

        URL = resolvedUrl;
        USER = resolvedUser;
        PASS = resolvedPass;
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            // Driver loaded automatically in modern JDBC
        }
        return DriverManager.getConnection(URL, USER, PASS);
    }

    // 1. Fetch Metrics from Database dynamically calculated from products & product_sales_history
    public static String getMetricsJson() {
        initSchema();
        String sql = """
            SELECT 
                (SELECT COUNT(*) FROM products) AS total_products,
                (SELECT COUNT(*) FROM products WHERE is_newly_listed = true OR created_at >= CURRENT_DATE - INTERVAL '1 day') AS new_products_today,
                COALESCE((SELECT SUM(stock) FROM products), 0) AS total_inventory,
                COALESCE((SELECT SUM(stock) FROM products WHERE is_newly_listed = true OR created_at >= CURRENT_DATE - INTERVAL '1 day'), 0) AS new_inventory_units,
                COALESCE((SELECT SUM(total_amount) FROM product_sales_history WHERE sale_date = CURRENT_DATE), 0.0) AS today_sales,
                COALESCE((SELECT COUNT(*) FROM orders WHERE order_date = CURRENT_DATE), 0) AS today_orders,
                COALESCE((SELECT SUM(total_amount) FROM product_sales_history WHERE sale_date = CURRENT_DATE - 1), 0.0) AS yesterday_sales,
                COALESCE((SELECT COUNT(*) FROM orders WHERE order_date = CURRENT_DATE - 1), 0) AS yesterday_orders,
                COALESCE((SELECT COUNT(*) FROM orders), 0) AS total_orders,
                COALESCE((
                    SELECT SUM(
                        CASE 
                            WHEN p.profit_margin IS NOT NULL AND p.profit_margin > 0 
                                THEN psh.total_amount * (p.profit_margin / 100.0)
                            WHEN p.est_profit_amount IS NOT NULL AND p.est_profit_amount > 0 
                                THEN psh.quantity * p.est_profit_amount
                            ELSE psh.total_amount * 0.25
                        END
                    )
                    FROM product_sales_history psh
                    JOIN products p ON psh.product_id = p.id
                    WHERE psh.sale_date = CURRENT_DATE
                ), 0.0) AS today_profit,
                COALESCE((
                    SELECT SUM(
                        CASE 
                            WHEN p.profit_margin IS NOT NULL AND p.profit_margin > 0 
                                THEN psh.total_amount * (p.profit_margin / 100.0)
                            WHEN p.est_profit_amount IS NOT NULL AND p.est_profit_amount > 0 
                                THEN psh.quantity * p.est_profit_amount
                            ELSE psh.total_amount * 0.25
                        END
                    )
                    FROM product_sales_history psh
                    JOIN products p ON psh.product_id = p.id
                    WHERE psh.sale_date = CURRENT_DATE - 1
                ), 0.0) AS yesterday_profit,
                COALESCE(
                    NULLIF(
                        (SELECT SUM(
                            CASE 
                                WHEN p.profit_margin IS NOT NULL AND p.profit_margin > 0 
                                    THEN psh.total_amount * (p.profit_margin / 100.0)
                                WHEN p.est_profit_amount IS NOT NULL AND p.est_profit_amount > 0 
                                    THEN psh.quantity * p.est_profit_amount
                                ELSE psh.total_amount * 0.25
                            END
                        )
                        FROM product_sales_history psh
                        JOIN products p ON psh.product_id = p.id),
                        0.0
                    ),
                    (SELECT SUM(
                        CASE 
                            WHEN p.profit_margin IS NOT NULL AND p.profit_margin > 0 
                                THEN p.revenue * (p.profit_margin / 100.0)
                            WHEN p.est_profit_amount IS NOT NULL AND p.est_profit_amount > 0 
                                THEN p.today_sold * p.est_profit_amount
                            ELSE p.revenue * 0.25
                        END
                    )
                    FROM products p),
                    0.0
                ) AS total_profit
        """;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                int totalProducts = rs.getInt("total_products");
                int newProductsToday = rs.getInt("new_products_today");
                int totalInventory = rs.getInt("total_inventory");
                int newInventoryUnits = rs.getInt("new_inventory_units");
                double todaySales = rs.getDouble("today_sales");
                int todayOrders = rs.getInt("today_orders");
                double yesterdaySales = rs.getDouble("yesterday_sales");
                int yesterdayOrders = rs.getInt("yesterday_orders");
                int totalOrders = rs.getInt("total_orders");

                double todayProfit = rs.getDouble("today_profit");
                double yesterdayProfit = rs.getDouble("yesterday_profit");
                double totalProfit = rs.getDouble("total_profit");

                double totalProductsGrowth = totalProducts > 0 ? ((double) newProductsToday / totalProducts) * 100.0 : 0.0;
                double totalInventoryGrowth = totalInventory > 0 ? ((double) newInventoryUnits / totalInventory) * 100.0 : 0.0;
                
                double todaySalesGrowth = yesterdaySales > 0 
                    ? ((todaySales - yesterdaySales) / yesterdaySales) * 100.0 
                    : (todaySales > 0 ? 100.0 : 0.0);
                
                double todayOrdersGrowth = yesterdayOrders > 0 
                    ? (((double)(todayOrders - yesterdayOrders)) / yesterdayOrders) * 100.0 
                    : (todayOrders > 0 ? 100.0 : 0.0);

                double todayProfitGrowth = yesterdayProfit > 0 
                    ? ((todayProfit - yesterdayProfit) / yesterdayProfit) * 100.0 
                    : (todayProfit > 0 ? 100.0 : 0.0);

                return String.format(Locale.US, """
                {
                    "totalProducts": %d,
                    "totalProductsGrowth": %.1f,
                    "newProductsToday": %d,
                    "totalInventory": %d,
                    "totalInventoryGrowth": %.1f,
                    "newInventoryUnits": %d,
                    "todaySales": %.2f,
                    "todaySalesGrowth": %.1f,
                    "yesterdaySales": %.2f,
                    "todayOrders": %d,
                    "todayOrdersGrowth": %.1f,
                    "yesterdayOrders": %d,
                    "totalOrders": %d,
                    "todayProfit": %.2f,
                    "todayProfitGrowth": %.1f,
                    "yesterdayProfit": %.2f,
                    "totalProfit": %.2f
                }
                """,
                totalProducts, totalProductsGrowth, newProductsToday,
                totalInventory, totalInventoryGrowth, newInventoryUnits,
                todaySales, todaySalesGrowth, yesterdaySales,
                todayOrders, todayOrdersGrowth, yesterdayOrders,
                totalOrders,
                todayProfit, todayProfitGrowth, yesterdayProfit,
                totalProfit
                );
            }
        } catch (Exception e) {
            System.err.println("Postgres getMetricsJson error: " + e.getMessage());
        }
        return """
        { "totalProducts": 0, "totalProductsGrowth": 0.0, "newProductsToday": 0, "totalInventory": 0, "totalInventoryGrowth": 0.0, "newInventoryUnits": 0, "todaySales": 0.0, "todaySalesGrowth": 0.0, "yesterdaySales": 0.0, "todayOrders": 0, "todayOrdersGrowth": 0.0, "yesterdayOrders": 0, "totalOrders": 0, "todayProfit": 0.0, "todayProfitGrowth": 0.0, "yesterdayProfit": 0.0, "totalProfit": 0.0 }
        """;
    }

    private static boolean schemaInitialized = false;

    public static synchronized void initSchema() {
        if (schemaInitialized) return;
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("ALTER TABLE products ADD COLUMN IF NOT EXISTS initial_stock INT DEFAULT 0");
            stmt.executeUpdate("ALTER TABLE products ADD COLUMN IF NOT EXISTS created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS product_sizes (
                    id SERIAL PRIMARY KEY,
                    product_id VARCHAR(50) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                    size_name VARCHAR(50) NOT NULL,
                    stock INT NOT NULL DEFAULT 0,
                    sold INT NOT NULL DEFAULT 0,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE(product_id, size_name)
                )
            """);
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_product_sizes_pid ON product_sizes(product_id)");
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS product_sales_history (
                    id SERIAL PRIMARY KEY,
                    product_id VARCHAR(50) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                    sale_date DATE NOT NULL DEFAULT CURRENT_DATE,
                    size_name VARCHAR(50),
                    quantity INT NOT NULL,
                    unit_price NUMERIC(12, 2) NOT NULL,
                    total_amount NUMERIC(14, 2) NOT NULL,
                    stock_before INT NOT NULL,
                    stock_after INT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    order_id VARCHAR(50)
                )
            """);
            stmt.executeUpdate("ALTER TABLE product_sales_history ADD COLUMN IF NOT EXISTS order_id VARCHAR(50)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_psh_prod_date ON product_sales_history(product_id, sale_date)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_psh_order_id ON product_sales_history(order_id)");
            stmt.executeUpdate("""
                INSERT INTO product_sales_history (product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at)
                SELECT p.id, CURRENT_DATE, COALESCE((SELECT size_name FROM product_sizes WHERE product_id = p.id AND sold > 0 LIMIT 1), 'M'),
                       p.today_sold, p.price, (p.today_sold * p.price), (p.stock + p.today_sold), p.stock, CURRENT_TIMESTAMP
                FROM products p
                WHERE p.today_sold > 0 AND NOT EXISTS (SELECT 1 FROM product_sales_history WHERE product_id = p.id)
            """);
            stmt.executeUpdate("UPDATE products SET initial_stock = stock + today_sold WHERE initial_stock IS NULL OR initial_stock = 0");
            stmt.executeUpdate("UPDATE products SET category = 'BRA' WHERE LOWER(TRIM(name)) = 'hot look' AND (LOWER(TRIM(category)) = 'general' OR category IS NULL)");
            
            stmt.executeUpdate("ALTER TABLE products ADD COLUMN IF NOT EXISTS profit_margin NUMERIC(6, 2) DEFAULT 25.0");
            stmt.executeUpdate("ALTER TABLE products ADD COLUMN IF NOT EXISTS cost_price NUMERIC(12, 2) DEFAULT 0.0");
            stmt.executeUpdate("ALTER TABLE products ADD COLUMN IF NOT EXISTS est_profit_amount NUMERIC(12, 2) DEFAULT 0.0");
            stmt.executeUpdate("UPDATE products SET profit_margin = 25.0 WHERE profit_margin IS NULL OR profit_margin <= 0");
            stmt.executeUpdate("UPDATE products SET est_profit_amount = (price * COALESCE(profit_margin, 25.0) / 100.0) WHERE est_profit_amount IS NULL OR est_profit_amount <= 0");
            
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS paid_amount NUMERIC(12, 2) DEFAULT 0.0");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS balance_amount NUMERIC(12, 2) DEFAULT 0.0");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_status VARCHAR(50) DEFAULT 'Unpaid'");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS product_id VARCHAR(50)");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS order_date DATE DEFAULT CURRENT_DATE");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS billing_type TEXT DEFAULT 'With Bill'");
            stmt.executeUpdate("ALTER TABLE orders ALTER COLUMN billing_type TYPE TEXT");
            stmt.executeUpdate("ALTER TABLE orders ALTER COLUMN delivery_address TYPE TEXT");
            stmt.executeUpdate("ALTER TABLE orders ALTER COLUMN customer_name TYPE TEXT");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50) DEFAULT 'Cash'");
            stmt.executeUpdate("ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_note TEXT DEFAULT ''");
            stmt.executeUpdate("UPDATE orders SET paid_amount = total_amount WHERE paid_amount IS NULL");
            stmt.executeUpdate("UPDATE orders SET balance_amount = GREATEST(0, total_amount - COALESCE(paid_amount, 0.0)) WHERE balance_amount IS NULL");
            stmt.executeUpdate("UPDATE orders SET payment_status = CASE WHEN COALESCE(balance_amount, 0.0) <= 0 THEN 'Paid' WHEN COALESCE(paid_amount, 0.0) > 0 THEN 'Partial' ELSE 'Unpaid' END WHERE payment_status IS NULL");
            stmt.executeUpdate("UPDATE orders SET billing_type = 'With Bill' WHERE billing_type IS NULL OR billing_type = ''");
            stmt.executeUpdate("UPDATE orders SET payment_method = 'Cash' WHERE (payment_method IS NULL OR payment_method = '') AND paid_amount > 0.001");
            stmt.executeUpdate("UPDATE orders SET payment_method = '-' WHERE COALESCE(paid_amount, 0) <= 0.001");
            stmt.executeUpdate("UPDATE orders SET order_date = created_at::date WHERE created_at IS NOT NULL");
            stmt.executeUpdate("UPDATE product_sales_history SET sale_date = created_at::date WHERE created_at IS NOT NULL");
            stmt.executeUpdate("UPDATE products p SET today_sold = COALESCE((SELECT SUM(quantity) FROM product_sales_history WHERE product_id = p.id AND sale_date = CURRENT_DATE), 0)");
            stmt.executeUpdate("UPDATE products p SET revenue = COALESCE((SELECT SUM(total_amount) FROM product_sales_history WHERE product_id = p.id), p.revenue) WHERE EXISTS (SELECT 1 FROM product_sales_history WHERE product_id = p.id)");

            // Multi-Date Payment Installments Table
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS order_payments (
                    id SERIAL PRIMARY KEY,
                    order_id VARCHAR(50) NOT NULL,
                    customer_name VARCHAR(100),
                    payment_date DATE NOT NULL DEFAULT CURRENT_DATE,
                    amount NUMERIC(12, 2) NOT NULL,
                    payment_method VARCHAR(50) DEFAULT 'Cash',
                    note VARCHAR(255),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_order_payments_oid ON order_payments(order_id)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_order_payments_date ON order_payments(payment_date)");
            stmt.executeUpdate("ALTER TABLE order_payments ALTER COLUMN note TYPE TEXT");
            stmt.executeUpdate("ALTER TABLE order_payments ALTER COLUMN customer_name TYPE TEXT");

            // Seed initial payment into order_payments if an order has paid_amount > 0 and no record in order_payments yet
            stmt.executeUpdate("""
                INSERT INTO order_payments (order_id, customer_name, payment_date, amount, payment_method, note, created_at)
                SELECT o.id, o.customer_name, COALESCE(o.order_date, CURRENT_DATE), o.paid_amount, 'Cash', 'Initial payment / opening balance', CURRENT_TIMESTAMP
                FROM orders o
                WHERE o.paid_amount > 0 AND NOT EXISTS (SELECT 1 FROM order_payments op WHERE op.order_id = o.id)
            """);

            // Product Stock Additions / Inward Replenishment Register (tracks every separate restock event)
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS product_stock_additions (
                    id SERIAL PRIMARY KEY,
                    product_id VARCHAR(50) NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                    product_name VARCHAR(100) NOT NULL,
                    addition_date DATE NOT NULL DEFAULT CURRENT_DATE,
                    quantity INT NOT NULL,
                    size_breakdown VARCHAR(255) DEFAULT 'All Sizes',
                    stock_before INT NOT NULL DEFAULT 0,
                    stock_after INT NOT NULL DEFAULT 0,
                    cost_price NUMERIC(12, 2) DEFAULT 0.0,
                    supplier VARCHAR(100) DEFAULT 'Main Warehouse',
                    note VARCHAR(255) DEFAULT 'Stock Replenishment',
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_psa_prod_date ON product_stock_additions(product_id, addition_date)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_psa_date ON product_stock_additions(addition_date)");

            // Seed initial stocking record for existing products if not present
            stmt.executeUpdate("""
                INSERT INTO product_stock_additions (product_id, product_name, addition_date, quantity, size_breakdown, stock_before, stock_after, supplier, note, created_at)
                SELECT p.id, p.name, CURRENT_DATE - INTERVAL '1 day', COALESCE(p.initial_stock, p.stock), 'All Sizes (Initial Catalog)', 0, COALESCE(p.initial_stock, p.stock), 'Initial Stock Setup', 'Opening Inventory', CURRENT_TIMESTAMP - INTERVAL '1 day'
                FROM products p
                WHERE (p.initial_stock > 0 OR p.stock > 0) AND NOT EXISTS (SELECT 1 FROM product_stock_additions psa WHERE psa.product_id = p.id)
            """);

            schemaInitialized = true;
        } catch (Exception e) {
            System.err.println("Init schema error: " + e.getMessage());
        }
    }

    // Delete single order from PostgreSQL
    public static boolean deleteOrder(String id) {
        return deleteOrder(id, false);
    }

    public static boolean deleteOrder(String id, boolean restock) {
        if (id == null || id.trim().isEmpty()) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Fetch order details before deleting
                String ordSql = "SELECT product_id, items_summary, total_amount, paid_amount, order_date FROM orders WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
                String productId = null;
                String itemsSummary = null;
                double totalAmount = 0.0;
                double paidAmount = 0.0;
                java.sql.Date orderDate = null;
                try (PreparedStatement pstmt = conn.prepareStatement(ordSql)) {
                    pstmt.setString(1, id.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            productId = rs.getString("product_id");
                            itemsSummary = rs.getString("items_summary");
                            totalAmount = rs.getDouble("total_amount");
                            paidAmount = rs.getDouble("paid_amount");
                            orderDate = rs.getDate("order_date");
                        }
                    }
                }

                // If productId is not stored on the order, resolve it from items_summary or name
                if (productId == null || productId.trim().isEmpty()) {
                    if (itemsSummary != null && !itemsSummary.trim().isEmpty()) {
                        int pIdx = itemsSummary.indexOf(" (");
                        String prodName = (pIdx > 0) ? itemsSummary.substring(0, pIdx).trim() : itemsSummary.trim();
                        try (PreparedStatement pstmt = conn.prepareStatement("SELECT id FROM products WHERE LOWER(TRIM(name)) = LOWER(TRIM(?)) LIMIT 1")) {
                            pstmt.setString(1, prodName);
                            try (ResultSet rs = pstmt.executeQuery()) {
                                if (rs.next()) {
                                    productId = rs.getString("id");
                                }
                            }
                        }
                    }
                }

                // 2. Restock if requested
                if (restock) {
                    restoreStockForOrder(conn, id);
                }

                // 3. Find sales history linked to this order
                double pshRevRemoved = 0.0;
                int pshQtyRemoved = 0;
                String pshSumSql = "SELECT COALESCE(SUM(total_amount), 0.0) as rev, COALESCE(SUM(quantity), 0) as qty FROM product_sales_history WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?))";
                try (PreparedStatement pstmt = conn.prepareStatement(pshSumSql)) {
                    pstmt.setString(1, id.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            pshRevRemoved = rs.getDouble("rev");
                            pshQtyRemoved = rs.getInt("qty");
                        }
                    }
                }

                if (pshRevRemoved > 0.001 || pshQtyRemoved > 0) {
                    // Delete order's sales history records
                    try (PreparedStatement delPsh = conn.prepareStatement("DELETE FROM product_sales_history WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?))")) {
                        delPsh.setString(1, id.trim());
                        delPsh.executeUpdate();
                    }
                } else if (productId != null && !productId.trim().isEmpty()) {
                    // Fallback for older orders without order_id recorded in product_sales_history
                    int extractedQty = 0;
                    if (itemsSummary != null) {
                        if (itemsSummary.contains("- Total:")) {
                            int tIdx = itemsSummary.indexOf("- Total:");
                            int pcsIdx = itemsSummary.indexOf("pcs", tIdx);
                            if (pcsIdx > tIdx) {
                                try { extractedQty = Integer.parseInt(itemsSummary.substring(tIdx + 8, pcsIdx).trim()); } catch (Exception ignored) {}
                            }
                        } else if (itemsSummary.contains("Qty:")) {
                            int qIdx = itemsSummary.indexOf("Qty:");
                            int commaIdx = itemsSummary.indexOf(",", qIdx);
                            int closeIdx = itemsSummary.indexOf(")", qIdx);
                            int endIdx = (commaIdx > qIdx && commaIdx < (closeIdx > 0 ? closeIdx : itemsSummary.length())) ? commaIdx : closeIdx;
                            if (endIdx > qIdx) {
                                try { extractedQty = Integer.parseInt(itemsSummary.substring(qIdx + 4, endIdx).trim()); } catch (Exception ignored) {}
                            }
                        }
                    }
                    pshQtyRemoved = extractedQty;
                    pshRevRemoved = totalAmount;

                    if (orderDate != null) {
                        String delOldPsh = "DELETE FROM product_sales_history WHERE id IN (SELECT id FROM product_sales_history WHERE product_id = ? AND sale_date = ? AND (order_id IS NULL OR order_id = '') ORDER BY id DESC LIMIT 5)";
                        try (PreparedStatement delStmt = conn.prepareStatement(delOldPsh)) {
                            delStmt.setString(1, productId);
                            delStmt.setDate(2, orderDate);
                            delStmt.executeUpdate();
                        } catch (Exception ignored) {}
                    }
                }

                // 4. Deduct revenue and today_sold from products table
                double revToDeduct = (pshRevRemoved > 0.001) ? pshRevRemoved : totalAmount;
                if (productId != null && !productId.trim().isEmpty()) {
                    String updProdSql = """
                        UPDATE products p
                        SET revenue = COALESCE(
                                (SELECT SUM(total_amount) FROM product_sales_history WHERE product_id = p.id),
                                GREATEST(0.0, p.revenue - ?)
                            ),
                            today_sold = COALESCE(
                                (SELECT SUM(quantity) FROM product_sales_history WHERE product_id = p.id AND sale_date = CURRENT_DATE),
                                CASE WHEN ? = CURRENT_DATE THEN GREATEST(0, p.today_sold - ?) ELSE p.today_sold END
                            ),
                            updated_at = CURRENT_TIMESTAMP
                        WHERE p.id = ?
                    """;
                    try (PreparedStatement pstmt = conn.prepareStatement(updProdSql)) {
                        pstmt.setDouble(1, revToDeduct);
                        pstmt.setDate(2, orderDate != null ? orderDate : new java.sql.Date(System.currentTimeMillis()));
                        pstmt.setInt(3, pshQtyRemoved);
                        pstmt.setString(4, productId);
                        pstmt.executeUpdate();
                    }
                }

                // 5. Update dashboard_metrics if the order was placed today
                boolean isToday = (orderDate != null && orderDate.toLocalDate().equals(java.time.LocalDate.now()));
                if (isToday) {
                    String updMetricsSql = """
                        UPDATE dashboard_metrics
                        SET today_sales = GREATEST(0.0, COALESCE(
                                (SELECT SUM(total_amount) FROM product_sales_history WHERE sale_date = CURRENT_DATE),
                                today_sales - ?
                            )),
                            today_orders = GREATEST(0, today_orders - 1),
                            today_profit = GREATEST(0.0, COALESCE(
                                (SELECT SUM(
                                    CASE 
                                        WHEN p.profit_margin IS NOT NULL AND p.profit_margin > 0 
                                            THEN psh.total_amount * (p.profit_margin / 100.0)
                                        WHEN p.est_profit_amount IS NOT NULL AND p.est_profit_amount > 0 
                                            THEN psh.quantity * p.est_profit_amount
                                        ELSE psh.total_amount * 0.25
                                    END
                                 )
                                 FROM product_sales_history psh
                                 JOIN products p ON psh.product_id = p.id
                                 WHERE psh.sale_date = CURRENT_DATE),
                                today_profit - (? * 0.25)
                            ))
                    """;
                    try (PreparedStatement pstmt = conn.prepareStatement(updMetricsSql)) {
                        pstmt.setDouble(1, revToDeduct);
                        pstmt.setDouble(2, revToDeduct);
                        pstmt.executeUpdate();
                    }
                }

                // 6. Delete all payment records linked to this order
                try (PreparedStatement delPay = conn.prepareStatement("DELETE FROM order_payments WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?))")) {
                    delPay.setString(1, id.trim());
                    delPay.executeUpdate();
                }

                // 7. Delete the order itself
                String sql = "DELETE FROM orders WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
                boolean deleted = false;
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, id.trim());
                    deleted = pstmt.executeUpdate() > 0;
                }

                conn.commit();
                return deleted;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres deleteOrder transaction error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres deleteOrder connection error: " + e.getMessage());
            return false;
        }
    }

    // Delete all orders from PostgreSQL
    public static boolean deleteAllOrders() {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("DELETE FROM order_payments");
                stmt.executeUpdate("DELETE FROM orders");
                stmt.executeUpdate("DELETE FROM product_sales_history WHERE order_id IS NOT NULL");
                stmt.executeUpdate("UPDATE products p SET revenue = COALESCE((SELECT SUM(total_amount) FROM product_sales_history WHERE product_id = p.id), 0.0), today_sold = COALESCE((SELECT SUM(quantity) FROM product_sales_history WHERE product_id = p.id AND sale_date = CURRENT_DATE), 0)");
                stmt.executeUpdate("UPDATE dashboard_metrics SET today_orders = 0, today_sales = COALESCE((SELECT SUM(total_amount) FROM product_sales_history WHERE sale_date = CURRENT_DATE), 0.0)");
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres deleteAllOrders error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres deleteAllOrders error: " + e.getMessage());
            return false;
        }
    }

    public static void ensureProductSizes(Connection conn, String productId, String category, int totalStock) {
        String checkSql = "SELECT COUNT(*) FROM product_sizes WHERE product_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
            pstmt.setString(1, productId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next() && rs.getInt(1) == 0 && totalStock > 0) {
                if ("Shoes".equalsIgnoreCase(category)) {
                    insertSize(conn, productId, "UK 7", (int) Math.round(totalStock * 0.20));
                    insertSize(conn, productId, "UK 8", (int) Math.round(totalStock * 0.35));
                    insertSize(conn, productId, "UK 9", (int) Math.round(totalStock * 0.30));
                    int rem = totalStock - (int) Math.round(totalStock * 0.20) - (int) Math.round(totalStock * 0.35) - (int) Math.round(totalStock * 0.30);
                    insertSize(conn, productId, "UK 10", Math.max(0, rem));
                } else if ("Fashion".equalsIgnoreCase(category) || "Apparel".equalsIgnoreCase(category)) {
                    insertSize(conn, productId, "S", (int) Math.round(totalStock * 0.20));
                    insertSize(conn, productId, "M", (int) Math.round(totalStock * 0.40));
                    insertSize(conn, productId, "L", (int) Math.round(totalStock * 0.30));
                    int rem = totalStock - (int) Math.round(totalStock * 0.20) - (int) Math.round(totalStock * 0.40) - (int) Math.round(totalStock * 0.30);
                    insertSize(conn, productId, "XL", Math.max(0, rem));
                } else {
                    insertSize(conn, productId, "S", (int) Math.round(totalStock * 0.25));
                    insertSize(conn, productId, "M", (int) Math.round(totalStock * 0.50));
                    int rem = totalStock - (int) Math.round(totalStock * 0.25) - (int) Math.round(totalStock * 0.50);
                    insertSize(conn, productId, "L", Math.max(0, rem));
                }
            }
        } catch (Exception e) {
            System.err.println("Error ensuring product sizes: " + e.getMessage());
        }
    }

    private static void insertSize(Connection conn, String productId, String sizeName, int stock) throws SQLException {
        String sql = "INSERT INTO product_sizes (product_id, size_name, stock, sold) VALUES (?, ?, ?, 0) ON CONFLICT (product_id, size_name) DO NOTHING";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            pstmt.setString(2, sizeName);
            pstmt.setInt(3, stock);
            pstmt.executeUpdate();
        }
    }

    public static String getSizesForProductJson(Connection conn, String productId) {
        String sql = "SELECT id, size_name, stock, sold FROM product_sizes WHERE product_id = ? ORDER BY id ASC";
        StringBuilder sb = new StringBuilder("[");
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, productId);
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    sb.append(String.format(Locale.US, """
                    {"id":%d,"size":"%s","name":"%s","stock":%d,"sold":%d}
                    """, rs.getInt("id"), rs.getString("size_name"), rs.getString("size_name"), rs.getInt("stock"), rs.getInt("sold")));
                    first = false;
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching sizes for " + productId + ": " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 2. Fetch All Products from Database
    public static String getProductsJson() {
        return getProductsJson(null);
    }

    public static String getProductsJson(String dateFilter) {
        initSchema();
        String sql = "SELECT * FROM products ORDER BY id ASC";
        StringBuilder sb = new StringBuilder("[");

        java.time.LocalDate targetDate = null;
        java.sql.Date targetSqlDate = null;
        boolean hasDateFilter = dateFilter != null && !dateFilter.trim().isEmpty() && !"all".equalsIgnoreCase(dateFilter);
        if (hasDateFilter) {
            try {
                targetDate = java.time.LocalDate.parse(dateFilter.trim());
                targetSqlDate = java.sql.Date.valueOf(targetDate);
            } catch (Exception ignored) {
                hasDateFilter = false;
            }
        }

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                String pId = rs.getString("id");
                String cat = rs.getString("category");
                int curStock = rs.getInt("stock");
                int sold = rs.getInt("today_sold");
                int initStock = rs.getInt("initial_stock");
                if (initStock <= 0) {
                    initStock = curStock + sold;
                }
                Timestamp ts = null;
                try {
                    ts = rs.getTimestamp("created_at");
                } catch (Exception ignored) {}
                String createdAtStr = (ts != null)
                    ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(ts)
                    : "12 Sep 2026, 10:00 AM";

                ensureProductSizes(conn, pId, cat, curStock);
                String sizesJson = getSizesForProductJson(conn, pId);

                int soldOnDate = sold;
                int stockAsOfDate = curStock;
                double revOnDate = rs.getDouble("revenue");

                if (hasDateFilter && targetSqlDate != null) {
                    String dateQuery = "SELECT COALESCE(SUM(quantity), 0) as s_on, COALESCE(SUM(total_amount), 0.0) as r_on FROM product_sales_history WHERE product_id = ? AND sale_date = ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(dateQuery)) {
                        pstmt.setString(1, pId);
                        pstmt.setDate(2, targetSqlDate);
                        try (ResultSet drs = pstmt.executeQuery()) {
                            if (drs.next()) {
                                soldOnDate = drs.getInt("s_on");
                                revOnDate = drs.getDouble("r_on");
                            }
                        }
                    }

                    String afterQuery = "SELECT COALESCE(SUM(quantity), 0) as s_after FROM product_sales_history WHERE product_id = ? AND sale_date > ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(afterQuery)) {
                        pstmt.setString(1, pId);
                        pstmt.setDate(2, targetSqlDate);
                        try (ResultSet ars = pstmt.executeQuery()) {
                            if (ars.next()) {
                                stockAsOfDate = curStock + ars.getInt("s_after");
                            }
                        }
                    }
                }

                double pMargin = rs.getDouble("profit_margin");
                if (rs.wasNull() || pMargin <= 0) pMargin = 25.0;
                double cPrice = rs.getDouble("cost_price");
                double estAmt = rs.getDouble("est_profit_amount");
                if (estAmt <= 0) estAmt = rs.getDouble("price") * (pMargin / 100.0);

                if (!first) sb.append(",");
                sb.append(String.format(Locale.US, """
                {"id":"%s","name":"%s","category":"%s","price":%.2f,"stock":%d,"todaySold":%d,"initialStock":%d,"revenue":%.2f,"status":"%s","trendRate":%.2f,"change7Days":%.2f,"change30Days":%.2f,"isNewlyListed":%b,"isTrending":%b,"isDeclining":%b,"icon":"%s","createdAt":"%s","profitMargin":%.2f,"costPrice":%.2f,"estProfitAmount":%.2f,"sizes":%s,"dateFilter":%s,"soldOnDate":%d,"stockAsOfDate":%d,"revenueOnDate":%.2f}
                """,
                pId, rs.getString("name"), cat,
                rs.getDouble("price"), curStock, sold, initStock,
                rs.getDouble("revenue"), rs.getString("status"), rs.getDouble("trend_rate"),
                rs.getDouble("change_7d"), rs.getDouble("change_30d"), rs.getBoolean("is_newly_listed"),
                rs.getBoolean("is_trending"), rs.getBoolean("is_declining"), rs.getString("icon"),
                createdAtStr, pMargin, cPrice, estAmt, sizesJson,
                hasDateFilter ? ("\"" + targetDate.toString() + "\"") : "null",
                soldOnDate, stockAsOfDate, revOnDate
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getProductsJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // Helper: Fetch Date-Wise Payments for a Given Order
    public static String getOrderPaymentsJson(Connection conn, String orderId) {
        if (orderId == null || orderId.trim().isEmpty()) return "[]";
        String sql = "SELECT id, order_id, customer_name, payment_date, amount, payment_method, note, created_at FROM order_payments WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?)) ORDER BY payment_date ASC, id ASC";
        StringBuilder sb = new StringBuilder("[");
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, orderId.trim());
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    sb.append(String.format(Locale.US, """
                    {"id":%d,"orderId":"%s","customerName":"%s","date":"%s","amount":%.2f,"method":"%s","note":"%s"}
                    """,
                    rs.getInt("id"),
                    rs.getString("order_id"),
                    rs.getString("customer_name") != null ? rs.getString("customer_name").replace("\"", "\\\"") : "",
                    rs.getString("payment_date"),
                    rs.getDouble("amount"),
                    rs.getString("payment_method") != null ? rs.getString("payment_method").replace("\"", "\\\"") : "Cash",
                    rs.getString("note") != null ? rs.getString("note").replace("\"", "\\\"") : ""
                    ));
                    first = false;
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching payments for " + orderId + ": " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 3. Fetch Orders from Database
    public static String getOrdersJson() {
        initSchema();
        String sql = "SELECT * FROM orders ORDER BY id DESC";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                double total = rs.getDouble("total_amount");
                double paid = rs.getDouble("paid_amount");
                double balance = rs.getDouble("balance_amount");
                String payStatus = rs.getString("payment_status");
                if (payStatus == null || payStatus.trim().isEmpty()) {
                    payStatus = balance <= 0 ? "Paid" : (paid > 0 ? "Partial" : "Unpaid");
                }
                String paymentsJson = getOrderPaymentsJson(conn, rs.getString("id"));
                String bType = rs.getString("billing_type");
                if (bType == null || bType.trim().isEmpty()) bType = "With Bill";
                String pMethod = rs.getString("payment_method");
                if (paid <= 0.001) {
                    pMethod = "-";
                } else if (pMethod == null || pMethod.trim().isEmpty() || pMethod.equalsIgnoreCase("None")) {
                    pMethod = "Cash";
                }
                String pNote = rs.getString("payment_note");
                if (pNote == null || pNote.trim().equals("0") || paid <= 0.001) {
                    pNote = "";
                }
                Timestamp cat = rs.getTimestamp("created_at");
                java.sql.Date ordDate = rs.getDate("order_date");
                if (ordDate == null && cat != null) {
                    ordDate = new java.sql.Date(cat.getTime());
                }
                String ordDateStr = (ordDate != null) ? ordDate.toString() : "";

                String displayTimestamp;
                if (cat != null) {
                    java.time.LocalDateTime ldt = cat.toLocalDateTime();
                    java.time.LocalDate orderLocalDate = ldt.toLocalDate();
                    java.time.LocalDate today = java.time.LocalDate.now();
                    java.time.format.DateTimeFormatter timeFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a");
                    
                    if (orderLocalDate.equals(today)) {
                        displayTimestamp = "Today, " + ldt.format(timeFmt);
                    } else if (orderLocalDate.equals(today.minusDays(1))) {
                        displayTimestamp = "Yesterday, " + ldt.format(timeFmt);
                    } else {
                        java.time.format.DateTimeFormatter dateFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
                        displayTimestamp = ldt.format(dateFmt);
                    }
                } else {
                    displayTimestamp = rs.getString("order_timestamp");
                }

                sb.append(String.format(Locale.US, """
                {"id":"%s","customer":"%s","items":"%s","total":%.2f,"paid":%.2f,"balance":%.2f,"paymentStatus":"%s","address":"%s","status":"%s","date":"%s","orderDate":"%s","createdAt":"%s","payments":%s,"billingType":"%s","paymentMethod":"%s","paymentNote":"%s"}
                """,
                rs.getString("id"), rs.getString("customer_name"), rs.getString("items_summary"),
                total, paid, balance, payStatus,
                rs.getString("delivery_address"), rs.getString("fulfillment_status"),
                displayTimestamp,
                ordDateStr,
                cat != null ? cat.toString() : "",
                paymentsJson,
                bType,
                pMethod,
                pNote.replace("\"", "\\\"")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getOrdersJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 4. Fetch Transactions from Database
    public static String getTransactionsJson() {
        initSchema();
        String sql = "SELECT * FROM transactions ORDER BY created_at DESC, id DESC";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                Timestamp cat = rs.getTimestamp("created_at");
                String displayTime;
                if (cat != null) {
                    java.time.LocalDateTime ldt = cat.toLocalDateTime();
                    java.time.LocalDate txDate = ldt.toLocalDate();
                    java.time.LocalDate today = java.time.LocalDate.now();
                    java.time.format.DateTimeFormatter timeFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a");
                    long diffMillis = System.currentTimeMillis() - cat.getTime();
                    long diffMins = Math.max(0, diffMillis / (60 * 1000));
                    
                    if (diffMins < 1) {
                        displayTime = "Just now";
                    } else if (diffMins < 60) {
                        displayTime = diffMins + " mins ago";
                    } else if (txDate.equals(today)) {
                        displayTime = "Today, " + ldt.format(timeFmt);
                    } else if (txDate.equals(today.minusDays(1))) {
                        displayTime = "Yesterday, " + ldt.format(timeFmt);
                    } else {
                        java.time.format.DateTimeFormatter dateFmt = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
                        displayTime = ldt.format(dateFmt);
                    }
                } else {
                    displayTime = rs.getString("timestamp_text");
                }

                sb.append(String.format(Locale.US, """
                {"id":"%s","customer":"%s","item":"%s","amount":%.2f,"method":"%s","status":"%s","time":"%s","createdAt":"%s"}
                """,
                rs.getString("id"), rs.getString("customer_name"), rs.getString("purchased_items"),
                rs.getDouble("amount"), rs.getString("payment_method"), rs.getString("payment_status"),
                displayTime,
                cat != null ? cat.toString() : ""
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getTransactionsJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 4b. Delete Transaction and optionally restore stock & adjust revenue
    public static boolean deleteTransaction(String txnId, boolean restoreStock) {
        initSchema();
        if (txnId == null || txnId.trim().isEmpty()) return false;
        String selectSql = "SELECT * FROM transactions WHERE id = ?";
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            String purchasedItems = "";
            double amount = 0.0;
            try (PreparedStatement pstmt = conn.prepareStatement(selectSql)) {
                pstmt.setString(1, txnId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        purchasedItems = rs.getString("purchased_items");
                        amount = rs.getDouble("amount");
                    } else {
                        conn.rollback();
                        return false;
                    }
                }
            }

            // If restoreStock, reverse product and size stock
            if (restoreStock && purchasedItems != null && !purchasedItems.isEmpty()) {
                try {
                    int pIdx = purchasedItems.indexOf(" (");
                    String prodName = (pIdx > 0) ? purchasedItems.substring(0, pIdx).trim() : purchasedItems.trim();
                    
                    String findProdSql = "SELECT id, stock, today_sold, revenue FROM products WHERE LOWER(TRIM(name)) = LOWER(?) LIMIT 1";
                    String productId = null;
                    try (PreparedStatement pstmt = conn.prepareStatement(findProdSql)) {
                        pstmt.setString(1, prodName);
                        try (ResultSet rs = pstmt.executeQuery()) {
                            if (rs.next()) {
                                productId = rs.getString("id");
                            }
                        }
                    }

                    if (productId != null) {
                        int totalQty = 0;
                        if (purchasedItems.contains("- Total:")) {
                            int tIdx = purchasedItems.indexOf("- Total:");
                            int pcsIdx = purchasedItems.indexOf("pcs", tIdx);
                            if (pcsIdx > tIdx) {
                                String qtyStr = purchasedItems.substring(tIdx + 8, pcsIdx).trim();
                                totalQty = Integer.parseInt(qtyStr);
                            }
                        } else if (purchasedItems.contains("Qty:")) {
                            int qIdx = purchasedItems.indexOf("Qty:");
                            int commaIdx = purchasedItems.indexOf(",", qIdx);
                            int closeIdx = purchasedItems.indexOf(")", qIdx);
                            int endIdx = (commaIdx > qIdx) ? commaIdx : closeIdx;
                            if (endIdx > qIdx) {
                                String qtyStr = purchasedItems.substring(qIdx + 4, endIdx).trim();
                                totalQty = Integer.parseInt(qtyStr);
                            }
                        }

                        // Parse individual sizes if present in parenthesis
                        if (pIdx > 0 && purchasedItems.contains(":") && purchasedItems.contains(")")) {
                            String inner = purchasedItems.substring(pIdx + 2, purchasedItems.lastIndexOf(")"));
                            if (inner.contains("- Total:")) {
                                inner = inner.substring(0, inner.indexOf("- Total:")).trim();
                            }
                            String[] sizeParts = inner.split(",");
                            for (String sp : sizeParts) {
                                if (sp.contains(":")) {
                                    String[] kv = sp.split(":");
                                    if (kv.length >= 2) {
                                        String sName = kv[0].replace("Size", "").trim();
                                        try {
                                            int sQty = Integer.parseInt(kv[1].trim());
                                            if (sQty > 0) {
                                                String updSizeSql = "UPDATE product_sizes SET stock = stock + ?, sold = GREATEST(0, sold - ?) WHERE product_id = ? AND LOWER(TRIM(size_name)) = LOWER(?)";
                                                try (PreparedStatement pstmt = conn.prepareStatement(updSizeSql)) {
                                                    pstmt.setInt(1, sQty);
                                                    pstmt.setInt(2, sQty);
                                                    pstmt.setString(3, productId);
                                                    pstmt.setString(4, sName);
                                                    pstmt.executeUpdate();
                                                }
                                            }
                                        } catch (Exception ignored) {}
                                    }
                                }
                            }
                        }

                        if (totalQty > 0) {
                            String updProdSql = "UPDATE products SET stock = stock + ?, today_sold = GREATEST(0, today_sold - ?), revenue = GREATEST(0.0, revenue - ?) WHERE id = ?";
                            try (PreparedStatement pstmt = conn.prepareStatement(updProdSql)) {
                                pstmt.setInt(1, totalQty);
                                pstmt.setInt(2, totalQty);
                                pstmt.setDouble(3, amount);
                                pstmt.setString(4, productId);
                                pstmt.executeUpdate();
                            }
                        } else {
                            String updProdSql = "UPDATE products SET revenue = GREATEST(0.0, revenue - ?) WHERE id = ?";
                            try (PreparedStatement pstmt = conn.prepareStatement(updProdSql)) {
                                pstmt.setDouble(1, amount);
                                pstmt.setString(2, productId);
                                pstmt.executeUpdate();
                            }
                        }
                    }
                } catch (Exception ex) {
                    System.err.println("Notice: Could not auto-restore stock on txn delete: " + ex.getMessage());
                }
            }

            // Delete from transactions
            String delSql = "DELETE FROM transactions WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(delSql)) {
                pstmt.setString(1, txnId);
                pstmt.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (Exception e) {
            System.err.println("Postgres deleteTransaction error: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteAllTransactions() {
        initSchema();
        String sql = "DELETE FROM transactions";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
            return true;
        } catch (Exception e) {
            System.err.println("Postgres deleteAllTransactions error: " + e.getMessage());
            return false;
        }
    }

    // 5. Fetch Categories dynamically based on products in the database
    public static String getCategoriesJson() {
        initSchema();
        String totalStockSql = "SELECT COALESCE(SUM(stock), 0) as total_stock, COALESCE(SUM(revenue), 0.0) as total_rev FROM products";
        int totalStock = 0;
        double totalRev = 0.0;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(totalStockSql)) {
            if (rs.next()) {
                totalStock = rs.getInt("total_stock");
                totalRev = rs.getDouble("total_rev");
            }
        } catch (Exception e) {
            System.err.println("Categories total error: " + e.getMessage());
        }

        // Query categories along with actual live product stats
        String sql = """
            SELECT 
                c.id, c.name, c.color_hex, c.trend_rate as def_trend,
                COALESCE(COUNT(p.id), 0) as prod_count,
                COALESCE(SUM(p.stock), 0) as cat_stock,
                COALESCE(SUM(p.revenue), 0.0) as cat_revenue,
                COALESCE(AVG(p.trend_rate), c.trend_rate) as cat_trend
            FROM categories c
            LEFT JOIN products p ON LOWER(TRIM(p.category)) = LOWER(TRIM(c.name))
            GROUP BY c.id, c.name, c.color_hex, c.trend_rate
            ORDER BY cat_stock DESC, c.id ASC
        """;

        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                int catStock = rs.getInt("cat_stock");
                double catRevenue = rs.getDouble("cat_revenue");
                double trendRate = rs.getDouble("cat_trend");
                int percentage = totalStock > 0 ? (int) Math.round(((double) catStock / totalStock) * 100.0) : 0;
                
                String revDisplay;
                if (catRevenue >= 100000.0) {
                    revDisplay = String.format(Locale.US, "₹ %.2fL", catRevenue / 100000.0);
                } else if (catRevenue > 0) {
                    revDisplay = String.format(Locale.US, "₹ %.0f", catRevenue);
                } else {
                    revDisplay = "₹ 0";
                }

                sb.append(String.format(Locale.US, """
                {"id":%d,"category":"%s","name":"%s","percentage":%d,"revenue":"%s","trendRate":%.2f,"trend":%.2f,"color":"%s","stock":%d,"productCount":%d}
                """,
                rs.getInt("id"), rs.getString("name"), rs.getString("name"), percentage,
                revDisplay, trendRate, trendRate, rs.getString("color_hex"), catStock, rs.getInt("prod_count")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getCategoriesJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 6. Fetch Sales Performance from Database dynamically from product_sales_history
    public static String getSalesPerformanceJson() {
        initSchema();
        String sql = """
            WITH days AS (
                SELECT (CURRENT_DATE - i) as d, 
                       TO_CHAR((CURRENT_DATE - i), 'Dy') as day_label,
                       (7 - i) as ord
                FROM generate_series(6, 0, -1) AS i
            )
            SELECT 
                d.day_label as label,
                d.d as full_date,
                COALESCE((SELECT SUM(psh.total_amount) FROM product_sales_history psh WHERE psh.sale_date = d.d), 0.0) as sales_val,
                COALESCE((SELECT COUNT(*) FROM orders o WHERE o.order_date = d.d), 0) as orders_val
            FROM days d
            ORDER BY d.ord ASC
        """;
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                double sales = rs.getDouble("sales_val");
                int orders = rs.getInt("orders_val");
                sb.append(String.format(Locale.US, """
                {"label":"%s","date":"%s","sales":%.2f,"orders":%d}
                """,
                rs.getString("label"), rs.getDate("full_date").toString(), sales, orders
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getSalesPerformanceJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 7. Fetch Market Highlights directly and dynamically from products table
    public static String getMarketHighlightsJson() {
        initSchema();
        StringBuilder trending = new StringBuilder("[");
        StringBuilder newlyListed = new StringBuilder("[");
        StringBuilder declining = new StringBuilder("[");

        try (Connection conn = getConnection()) {
            // 1. Trending Now: Products with sales today or highest trend
            String trendSql = "SELECT name, trend_rate, today_sold, icon FROM products WHERE today_sold > 0 OR is_trending = true ORDER BY today_sold DESC, trend_rate DESC LIMIT 3";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(trendSql)) {
                boolean fT = true;
                while (rs.next()) {
                    if (!fT) trending.append(",");
                    trending.append(String.format(Locale.US, """
                    {"name":"%s","change":"+%.1f%%","isPositive":true,"icon":"%s"}
                    """, rs.getString("name"), rs.getDouble("trend_rate"), rs.getString("icon")));
                    fT = false;
                }
            }

            // 2. Newly Listed: Products marked newly listed or recently created
            String newSql = "SELECT name, icon FROM products WHERE is_newly_listed = true OR created_at >= CURRENT_DATE - INTERVAL '7 days' ORDER BY created_at DESC LIMIT 3";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(newSql)) {
                boolean fN = true;
                while (rs.next()) {
                    if (!fN) newlyListed.append(",");
                    newlyListed.append(String.format("""
                    {"name":"%s","badge":"NEW","icon":"%s"}
                    """, rs.getString("name"), rs.getString("icon")));
                    fN = false;
                }
            }

            // 3. Declining: Products with is_declining = true or negative trend
            String decSql = "SELECT name, trend_rate, icon FROM products WHERE is_declining = true OR trend_rate < 0 ORDER BY trend_rate ASC LIMIT 3";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(decSql)) {
                boolean fD = true;
                while (rs.next()) {
                    if (!fD) declining.append(",");
                    declining.append(String.format(Locale.US, """
                    {"name":"%s","change":"%.1f%%","isPositive":false,"icon":"%s"}
                    """, rs.getString("name"), rs.getDouble("trend_rate"), rs.getString("icon")));
                    fD = false;
                }
            }
        } catch (Exception e) {
            System.err.println("Postgres getMarketHighlightsJson error: " + e.getMessage());
        }

        trending.append("]");
        newlyListed.append("]");
        declining.append("]");

        return String.format("""
        {"trending":%s,"trendingNow":%s,"newlyListed":%s,"declining":%s}
        """, trending.toString(), trending.toString(), newlyListed.toString(), declining.toString());
    }

    // 8. Fetch Low Stock Alerts directly and dynamically from products table where stock < 20
    public static String getLowStockJson() {
        initSchema();
        String sql = "SELECT id, name, stock, icon FROM products WHERE stock < 20 ORDER BY stock ASC";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append(String.format(Locale.US, """
                {"id":"%s","name":"%s","product":"%s","remaining":%d,"remainingUnits":%d,"icon":"%s"}
                """,
                rs.getString("id"), rs.getString("name"), rs.getString("name"),
                rs.getInt("stock"), rs.getInt("stock"), rs.getString("icon")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getLowStockJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 8b. Fetch Top Performing Products from Database
    public static String getTopProductsJson() {
        initSchema();
        String sql = "SELECT id, name, category, price, stock, today_sold, revenue, trend_rate, icon FROM products ORDER BY revenue DESC, today_sold DESC, stock DESC LIMIT 5";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append(String.format(Locale.US, """
                {"id":"%s","name":"%s","category":"%s","price":%.2f,"stock":%d,"sold":%d,"revenue":%.2f,"growth":%.1f,"icon":"%s"}
                """,
                rs.getString("id"), rs.getString("name"), rs.getString("category"),
                rs.getDouble("price"), rs.getInt("stock"), rs.getInt("today_sold"),
                rs.getDouble("revenue"), rs.getDouble("trend_rate"), rs.getString("icon")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getTopProductsJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 8c. Fetch Newly Listed Products from Database
    public static String getNewlyListedJson() {
        initSchema();
        String sql = "SELECT id, name, category, price, stock, today_sold, revenue, icon FROM products WHERE is_newly_listed = true OR created_at >= CURRENT_DATE - INTERVAL '7 days' ORDER BY created_at DESC LIMIT 6";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append(String.format(Locale.US, """
                {"id":"%s","name":"%s","category":"%s","price":%.2f,"stock":%d,"sales":%d,"revenue":%.2f,"icon":"%s"}
                """,
                rs.getString("id"), rs.getString("name"), rs.getString("category"),
                rs.getDouble("price"), rs.getInt("stock"), rs.getInt("today_sold"),
                rs.getDouble("revenue"), rs.getString("icon")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getNewlyListedJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 8d. Fetch Market Movement from Database
    public static String getMarketMovementJson() {
        initSchema();
        String sql = "SELECT id, name, category, trend_rate, change_7d, change_30d, icon FROM products ORDER BY revenue DESC, today_sold DESC LIMIT 6";
        StringBuilder sb = new StringBuilder("[");
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            boolean first = true;
            while (rs.next()) {
                if (!first) sb.append(",");
                sb.append(String.format(Locale.US, """
                {"name":"%s","category":"%s","today":%.1f,"sevenDays":%.1f,"thirtyDays":%.1f,"icon":"%s"}
                """,
                rs.getString("name"), rs.getString("category"),
                rs.getDouble("trend_rate"), rs.getDouble("change_7d"), rs.getDouble("change_30d"),
                rs.getString("icon")
                ));
                first = false;
            }
        } catch (Exception e) {
            System.err.println("Postgres getMarketMovementJson error: " + e.getMessage());
        }
        sb.append("]");
        return sb.toString();
    }

    // 9. Add New Product in PostgreSQL
    public static void addProduct(String name, String category, double price, int stock, Map<String, Integer> customSizes) {
        initSchema();
        String id = "p_" + System.currentTimeMillis();
        int calculatedStock = stock;
        if (customSizes != null && !customSizes.isEmpty()) {
            int sum = 0;
            for (int q : customSizes.values()) sum += q;
            if (sum > 0) calculatedStock = sum;
        }

        String sql = "INSERT INTO products (id, name, category, price, stock, today_sold, revenue, status, trend_rate, change_7d, change_30d, is_newly_listed, icon, initial_stock, created_at) VALUES (?, ?, ?, ?, ?, 0, 0, 'Growing', 10.0, 5.0, 12.0, true, 'box', ?, CURRENT_TIMESTAMP)";
        try (Connection conn = getConnection()) {
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, id);
                pstmt.setString(2, name);
                pstmt.setString(3, category);
                pstmt.setDouble(4, price);
                pstmt.setInt(5, calculatedStock);
                pstmt.setInt(6, calculatedStock);
                pstmt.executeUpdate();
            }
            
            // Increment metrics
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("UPDATE dashboard_metrics SET total_products = total_products + 1, total_inventory = total_inventory + " + calculatedStock);
            }

            if (customSizes != null && !customSizes.isEmpty()) {
                for (Map.Entry<String, Integer> entry : customSizes.entrySet()) {
                    String sz = entry.getKey().trim();
                    int q = entry.getValue();
                    if (!sz.isEmpty()) {
                        insertSize(conn, id, sz, Math.max(0, q));
                    }
                }
            } else {
                ensureProductSizes(conn, id, category, calculatedStock);
            }
        } catch (Exception e) {
            System.err.println("Postgres addProduct error: " + e.getMessage());
        }
    }

    public static void addProduct(String name, String category, double price, int stock) {
        addProduct(name, category, price, stock, null);
    }

    // 10. Record Stock Addition (Restock) with separate audit record
    public static boolean recordStockAddition(String productId, String productName, int quantity, String sizeBreakdown, String additionDateStr, String supplier, String note) {
        initSchema();
        if (quantity <= 0) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String realId = null;
                String realName = null;
                int curStock = 0;
                int initStock = 0;
                String cat = "General";
                String findSql = "SELECT id, name, stock, initial_stock, category FROM products WHERE (id IS NOT NULL AND LOWER(TRIM(id)) = LOWER(TRIM(?))) OR LOWER(TRIM(name)) = LOWER(TRIM(?)) FOR UPDATE";
                try (PreparedStatement pstmt = conn.prepareStatement(findSql)) {
                    pstmt.setString(1, productId != null ? productId.trim() : "");
                    pstmt.setString(2, productName != null ? productName.trim() : (productId != null ? productId.trim() : ""));
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            realId = rs.getString("id");
                            realName = rs.getString("name");
                            curStock = rs.getInt("stock");
                            initStock = rs.getInt("initial_stock");
                            cat = rs.getString("category");
                        } else {
                            conn.rollback();
                            return false;
                        }
                    }
                }

                int newStock = curStock + quantity;
                int newInitStock = Math.max(initStock, newStock);

                java.time.LocalDate now = java.time.LocalDate.now();
                java.time.LocalDate chosenDate = now;
                if (additionDateStr != null && !additionDateStr.trim().isEmpty()) {
                    try {
                        chosenDate = java.time.LocalDate.parse(additionDateStr.trim());
                    } catch (Exception ignored) {}
                }
                java.sql.Date addSqlDate = java.sql.Date.valueOf(chosenDate);

                ensureProductSizes(conn, realId, cat, curStock);
                Map<String, Integer> multiSizes = parseSizeQuantities(sizeBreakdown);
                if (!multiSizes.isEmpty()) {
                    for (Map.Entry<String, Integer> entry : multiSizes.entrySet()) {
                        String sz = entry.getKey();
                        int q = entry.getValue();
                        if (q <= 0) continue;
                        String upSize = "UPDATE product_sizes SET stock = stock + ? WHERE product_id = ? AND LOWER(TRIM(size_name)) = LOWER(TRIM(?))";
                        int updatedRows = 0;
                        try (PreparedStatement sp = conn.prepareStatement(upSize)) {
                            sp.setInt(1, q);
                            sp.setString(2, realId);
                            sp.setString(3, sz);
                            updatedRows = sp.executeUpdate();
                        }
                        if (updatedRows == 0) {
                            insertSize(conn, realId, sz, q);
                        }
                    }
                } else if (sizeBreakdown != null && !sizeBreakdown.trim().isEmpty() && !sizeBreakdown.equalsIgnoreCase("All Sizes") && !sizeBreakdown.equalsIgnoreCase("General")) {
                    String sz = sizeBreakdown.trim();
                    String upSize = "UPDATE product_sizes SET stock = stock + ? WHERE product_id = ? AND LOWER(TRIM(size_name)) = LOWER(TRIM(?))";
                    int updatedRows = 0;
                    try (PreparedStatement sp = conn.prepareStatement(upSize)) {
                        sp.setInt(1, quantity);
                        sp.setString(2, realId);
                        sp.setString(3, sz);
                        updatedRows = sp.executeUpdate();
                    }
                    if (updatedRows == 0) {
                        insertSize(conn, realId, sz, quantity);
                    }
                }

                String upProdSql = "UPDATE products SET stock = ?, initial_stock = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(upProdSql)) {
                    pstmt.setInt(1, newStock);
                    pstmt.setInt(2, newInitStock);
                    pstmt.setString(3, realId);
                    pstmt.executeUpdate();
                }

                String insAddSql = "INSERT INTO product_stock_additions (product_id, product_name, addition_date, quantity, size_breakdown, stock_before, stock_after, supplier, note, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
                try (PreparedStatement pstmt = conn.prepareStatement(insAddSql)) {
                    pstmt.setString(1, realId);
                    pstmt.setString(2, realName);
                    pstmt.setDate(3, addSqlDate);
                    pstmt.setInt(4, quantity);
                    pstmt.setString(5, (sizeBreakdown != null && !sizeBreakdown.trim().isEmpty()) ? sizeBreakdown : "All Sizes");
                    pstmt.setInt(6, curStock);
                    pstmt.setInt(7, newStock);
                    pstmt.setString(8, (supplier != null && !supplier.trim().isEmpty()) ? supplier : "Main Warehouse");
                    pstmt.setString(9, (note != null && !note.trim().isEmpty()) ? note : "Stock Replenishment / Restock Batch");
                    pstmt.executeUpdate();
                }

                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("UPDATE dashboard_metrics SET total_inventory = total_inventory + " + quantity + ", new_inventory_units = new_inventory_units + " + quantity);
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("recordStockAddition error: " + e.getMessage());
                return false;
            }
        } catch (Exception e) {
            System.err.println("recordStockAddition connection error: " + e.getMessage());
            return false;
        }
    }

    public static void addStock(String productName, int quantity) {
        recordStockAddition(null, productName, quantity, "All Sizes", null, "Direct Restock", "Inventory Restock");
    }

    // 11. Update Price in PostgreSQL
    public static void updatePrice(String productName, double newPrice) {
        String sql = "UPDATE products SET price = ? WHERE LOWER(name) = LOWER(?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setDouble(1, newPrice);
            pstmt.setString(2, productName);
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.err.println("Postgres updatePrice error: " + e.getMessage());
        }
    }

    // 11b. Update Product Category in PostgreSQL
    public static boolean updateProductCategory(String productId, String productName, String newCategory) {
        if (newCategory == null || newCategory.trim().isEmpty()) return false;
        String sql = "UPDATE products SET category = ? WHERE (id IS NOT NULL AND id = ?) OR LOWER(TRIM(name)) = LOWER(TRIM(?))";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newCategory.trim());
            pstmt.setString(2, productId != null ? productId.trim() : "");
            pstmt.setString(3, productName != null ? productName.trim() : "");
            return pstmt.executeUpdate() > 0;
        } catch (Exception e) {
            System.err.println("Postgres updateProductCategory error: " + e.getMessage());
            return false;
        }
    }

    // 12. Delete Product from PostgreSQL
    public static boolean deleteProduct(String id) {
        String getStockSql = "SELECT stock FROM products WHERE id = ?";
        String deleteSql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = getConnection()) {
            int stock = 0;
            try (PreparedStatement pstmt = conn.prepareStatement(getStockSql)) {
                pstmt.setString(1, id);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    stock = rs.getInt("stock");
                } else {
                    return false;
                }
            }
            try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {
                pstmt.setString(1, id);
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    try (Statement stmt = conn.createStatement()) {
                        // Preserving orders and transactions so past customer orders, bills & payment history remain intact!
                        stmt.executeUpdate("UPDATE dashboard_metrics SET total_products = (SELECT COUNT(*) FROM products), total_inventory = COALESCE((SELECT SUM(stock) FROM products), 0)");
                    }
                    return true;
                }
            }
        } catch (Exception e) {
            System.err.println("Postgres deleteProduct error: " + e.getMessage());
        }
        return false;
    }

    // 13. Add Category in PostgreSQL
    public static void addCategory(String name, String color, int percentage, String revenue, double trendRate) {
        String sql = "INSERT INTO categories (name, share_percentage, revenue_display, trend_rate, color_hex) VALUES (?, ?, ?, ?, ?) ON CONFLICT (name) DO UPDATE SET color_hex = EXCLUDED.color_hex, share_percentage = EXCLUDED.share_percentage";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, percentage > 0 ? percentage : 10);
            pstmt.setString(3, revenue != null && !revenue.isEmpty() ? revenue : "₹ 0.50L");
            pstmt.setDouble(4, trendRate);
            pstmt.setString(5, color != null && !color.isEmpty() ? color : "#3B82F6");
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.err.println("Postgres addCategory error: " + e.getMessage());
        }
    }

    // 14. Delete Category from PostgreSQL
    public static boolean deleteCategory(String idOrName) {
        if (idOrName == null || idOrName.trim().isEmpty()) return false;
        String target = idOrName.trim();
        try (Connection conn = getConnection()) {
            try {
                int id = Integer.parseInt(target);
                String sql = "DELETE FROM categories WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, id);
                    if (pstmt.executeUpdate() > 0) return true;
                }
            } catch (NumberFormatException ignored) {}

            String sql = "DELETE FROM categories WHERE LOWER(TRIM(name)) = LOWER(TRIM(?))";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, target);
                return pstmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            System.err.println("Postgres deleteCategory error: " + e.getMessage());
        }
        return false;
    }

    // 15. Record Product Sale and Deduct Stock in PostgreSQL
    public static boolean recordSale(String productId, int quantity, String sizeName) {
        return recordSale(productId, quantity, sizeName, null, null, null, null, -1.0);
    }

    public static boolean recordSale(String productId, int quantity, String sizeName, String saleDateStr) {
        return recordSale(productId, quantity, sizeName, saleDateStr, null, null, null, -1.0);
    }

    public static boolean recordSale(String productId, int quantity, String sizeName, String saleDateStr, String customerName, String deliveryAddress, String fulfillmentStatus, double paidAmount) {
        return recordSale(productId, quantity, sizeName, saleDateStr, customerName, deliveryAddress, fulfillmentStatus, paidAmount, "With Bill");
    }

    public static boolean recordSale(String productId, int quantity, String sizeName, String saleDateStr, String customerName, String deliveryAddress, String fulfillmentStatus, double paidAmount, String billingType) {
        return recordSale(productId, quantity, sizeName, saleDateStr, customerName, deliveryAddress, fulfillmentStatus, paidAmount, billingType, "Cash", "");
    }

    // Helper to parse multi-size string like "S: 10, M: 10, L: 10, XL: 10"
    public static Map<String, Integer> parseSizeQuantities(String sizeStr) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (sizeStr == null || !sizeStr.contains(":")) return map;
        String[] parts = sizeStr.split(",");
        for (String part : parts) {
            String[] kv = part.split(":");
            if (kv.length == 2) {
                String s = kv[0].trim();
                try {
                    int q = Integer.parseInt(kv[1].trim());
                    if (q > 0) {
                        map.put(s, q);
                    }
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    public static boolean recordSale(String productId, int quantity, String sizeName, String saleDateStr, String customerName, String deliveryAddress, String fulfillmentStatus, double paidAmount, String billingType, String paymentMethod, String paymentNote) {
        return recordSale(productId, quantity, sizeName, saleDateStr, customerName, deliveryAddress, fulfillmentStatus, paidAmount, billingType, paymentMethod, paymentNote, -1.0, 0.0, -1.0);
    }

    public static boolean recordSale(String productId, int quantity, String sizeName, String saleDateStr, String customerName, String deliveryAddress, String fulfillmentStatus, double paidAmount, String billingType, String paymentMethod, String paymentNote, double customUnitPrice, double customGstRate, double customTotalAmount) {
        LAST_ERROR.remove();
        initSchema();
        if (productId == null || productId.trim().isEmpty()) {
            LAST_ERROR.set("Product ID is required.");
            return false;
        }
        String pId = productId.trim();

        Map<String, Integer> multiSizes = parseSizeQuantities(sizeName);
        if (!multiSizes.isEmpty()) {
            int calcQty = 0;
            for (int q : multiSizes.values()) {
                calcQty += q;
            }
            if (calcQty > 0) {
                quantity = calcQty;
            }
        }
        if (quantity <= 0) {
            LAST_ERROR.set("Order quantity must be greater than zero.");
            return false;
        }

        java.time.LocalDate now = java.time.LocalDate.now();
        java.time.LocalDate chosenDate = now;
        if (saleDateStr != null && !saleDateStr.trim().isEmpty()) {
            try {
                chosenDate = java.time.LocalDate.parse(saleDateStr.trim());
            } catch (Exception ignored) {}
        }
        java.sql.Date saleSqlDate = java.sql.Date.valueOf(chosenDate);
        boolean isToday = chosenDate.equals(now);

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String getProdSql = "SELECT id, name, price, stock, today_sold, revenue, initial_stock, profit_margin FROM products WHERE LOWER(TRIM(id)) = LOWER(TRIM(?)) FOR UPDATE";
                String realId = pId;
                String name = "";
                double price = 0.0;
                int currentStock = 0;
                int currentSold = 0;
                double currentRev = 0.0;
                int initialStock = 0;
                double prodProfitMargin = 25.0;

                try (PreparedStatement pstmt = conn.prepareStatement(getProdSql)) {
                    pstmt.setString(1, pId);
                    ResultSet rs = pstmt.executeQuery();
                    if (rs.next()) {
                        realId = rs.getString("id");
                        name = rs.getString("name");
                        price = rs.getDouble("price");
                        currentStock = rs.getInt("stock");
                        currentSold = rs.getInt("today_sold");
                        currentRev = rs.getDouble("revenue");
                        initialStock = rs.getInt("initial_stock");
                        double pm = rs.getDouble("profit_margin");
                        if (!rs.wasNull() && pm > 0) prodProfitMargin = pm;
                    } else {
                        LAST_ERROR.set("Product not found with ID: " + pId);
                        System.err.println("recordSale: Product not found with id: " + pId);
                        conn.rollback();
                        return false;
                    }
                }

                // Verify stock per size if multi-size order
                if (!multiSizes.isEmpty()) {
                    for (Map.Entry<String, Integer> entry : multiSizes.entrySet()) {
                        String sz = entry.getKey();
                        int q = entry.getValue();
                        if (q <= 0) continue;
                        int szStock = 0;
                        try (PreparedStatement sp = conn.prepareStatement("SELECT stock FROM product_sizes WHERE product_id = ? AND LOWER(size_name) = LOWER(?)")) {
                            sp.setString(1, realId);
                            sp.setString(2, sz.trim());
                            try (ResultSet srs = sp.executeQuery()) {
                                if (srs.next()) szStock = srs.getInt("stock");
                            }
                        }
                        if (szStock < q) {
                            LAST_ERROR.set("Insufficient stock for size " + sz + " (available: " + szStock + ", requested: " + q + ").");
                            System.err.println("recordSale: Insufficient stock for size " + sz + ". current=" + szStock + ", requested=" + q);
                            conn.rollback();
                            return false;
                        }
                    }
                } else if (sizeName != null && !sizeName.trim().isEmpty()) {
                    int szStock = 0;
                    try (PreparedStatement sp = conn.prepareStatement("SELECT stock FROM product_sizes WHERE product_id = ? AND LOWER(size_name) = LOWER(?)")) {
                        sp.setString(1, realId);
                        sp.setString(2, sizeName.trim());
                        try (ResultSet srs = sp.executeQuery()) {
                            if (srs.next()) szStock = srs.getInt("stock");
                        }
                    }
                    if (szStock > 0 && szStock < quantity) {
                        LAST_ERROR.set("Insufficient stock for size " + sizeName + " (available: " + szStock + ", requested: " + quantity + ").");
                        System.err.println("recordSale: Insufficient stock for size " + sizeName + ". current=" + szStock + ", requested=" + quantity);
                        conn.rollback();
                        return false;
                    }
                }

                if (currentStock < quantity) {
                    LAST_ERROR.set("Insufficient total stock (available: " + currentStock + ", requested: " + quantity + ").");
                    System.err.println("recordSale: Insufficient stock. current=" + currentStock + ", requested=" + quantity);
                    conn.rollback();
                    return false; // Insufficient stock
                }

                if (customUnitPrice > 0) {
                    price = customUnitPrice;
                }

                int newStock = currentStock - quantity;
                int newSold = isToday ? (currentSold + quantity) : currentSold;
                double baseRevenue = quantity * price;
                double addedRevenue = baseRevenue;
                if (customTotalAmount > 0) {
                    addedRevenue = customTotalAmount;
                } else if (customGstRate > 0) {
                    addedRevenue = baseRevenue + (baseRevenue * (customGstRate / 100.0));
                }
                // Product sales revenue must ALWAYS exclude GST!
                double newRev = currentRev + baseRevenue;
                if (initialStock <= 0) {
                    initialStock = currentStock + currentSold;
                }

                // 2. Update products table
                String updateProdSql = "UPDATE products SET stock = ?, today_sold = ?, revenue = ?, initial_stock = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateProdSql)) {
                    pstmt.setInt(1, newStock);
                    pstmt.setInt(2, newSold);
                    pstmt.setDouble(3, newRev);
                    pstmt.setInt(4, initialStock);
                    pstmt.setString(5, realId);
                    pstmt.executeUpdate();
                }

                String orderId = generateUniqueOrderId(conn);

                // 3 & 4. Deduct size stocks and insert sales history
                if (!multiSizes.isEmpty()) {
                    for (Map.Entry<String, Integer> entry : multiSizes.entrySet()) {
                        String sz = entry.getKey();
                        int q = entry.getValue();
                        if (q <= 0) continue;

                        String updateSizeSql = "UPDATE product_sizes SET stock = GREATEST(0, stock - ?), sold = sold + ? WHERE product_id = ? AND LOWER(size_name) = LOWER(?)";
                        try (PreparedStatement pstmt = conn.prepareStatement(updateSizeSql)) {
                            pstmt.setInt(1, q);
                            pstmt.setInt(2, q);
                            pstmt.setString(3, realId);
                            pstmt.setString(4, sz.trim());
                            pstmt.executeUpdate();
                        }

                        String insertHistorySql = "INSERT INTO product_sales_history (product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                        try (PreparedStatement pstmt = conn.prepareStatement(insertHistorySql)) {
                            pstmt.setString(1, realId);
                            pstmt.setDate(2, saleSqlDate);
                            pstmt.setString(3, sz.trim());
                            pstmt.setInt(4, q);
                            pstmt.setDouble(5, price);
                            pstmt.setDouble(6, q * price);
                            pstmt.setInt(7, currentStock);
                            pstmt.setInt(8, newStock);
                            Timestamp histTs = isToday 
                                ? new Timestamp(System.currentTimeMillis()) 
                                : Timestamp.valueOf(chosenDate.atTime(12, 0, 0));
                            pstmt.setTimestamp(9, histTs);
                            pstmt.setString(10, orderId);
                            pstmt.executeUpdate();
                        }
                    }
                } else {
                    if (sizeName != null && !sizeName.trim().isEmpty()) {
                        String updateSizeSql = "UPDATE product_sizes SET stock = GREATEST(0, stock - ?), sold = sold + ? WHERE product_id = ? AND LOWER(size_name) = LOWER(?)";
                        try (PreparedStatement pstmt = conn.prepareStatement(updateSizeSql)) {
                            pstmt.setInt(1, quantity);
                            pstmt.setInt(2, quantity);
                            pstmt.setString(3, realId);
                            pstmt.setString(4, sizeName.trim());
                            pstmt.executeUpdate();
                        }
                    }

                    String insertHistorySql = "INSERT INTO product_sales_history (product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pstmt = conn.prepareStatement(insertHistorySql)) {
                        pstmt.setString(1, realId);
                        pstmt.setDate(2, saleSqlDate);
                        pstmt.setString(3, (sizeName != null && !sizeName.trim().isEmpty()) ? sizeName.trim() : "All");
                        pstmt.setInt(4, quantity);
                        pstmt.setDouble(5, price);
                        pstmt.setDouble(6, baseRevenue);
                        pstmt.setInt(7, currentStock);
                        pstmt.setInt(8, newStock);
                        Timestamp histTs = isToday 
                            ? new Timestamp(System.currentTimeMillis()) 
                            : Timestamp.valueOf(chosenDate.atTime(12, 0, 0));
                        pstmt.setTimestamp(9, histTs);
                        pstmt.setString(10, orderId);
                        pstmt.executeUpdate();
                    }
                }

                String itemSummary;
                if (!multiSizes.isEmpty()) {
                    StringBuilder ssb = new StringBuilder();
                    boolean firstSz = true;
                    for (Map.Entry<String, Integer> e : multiSizes.entrySet()) {
                        if (e.getValue() > 0) {
                            if (!firstSz) ssb.append(", ");
                            ssb.append(e.getKey()).append(": ").append(e.getValue());
                            firstSz = false;
                        }
                    }
                    itemSummary = String.format("%s (%s - Total: %d pcs)", name, ssb.toString(), quantity);
                } else {
                    itemSummary = String.format("%s (Qty: %d%s)", name, quantity, (sizeName != null && !sizeName.isEmpty()) ? ", Size: " + sizeName : "");
                }
                if (customGstRate > 0) {
                    itemSummary = itemSummary + String.format(" [Rate: ₹%.2f + %.1f%% GST]", price, customGstRate);
                } else if (customUnitPrice > 0) {
                    itemSummary = itemSummary + String.format(" [Rate: ₹%.2f/pc]", price);
                }
                // 5. Record real order in PostgreSQL
                String[] sampleAddresses = {"Chennai, TN", "Bangalore, KA", "Mumbai, MH", "Coimbatore, TN", "Hyderabad, TS", "Delhi, DL"};
                String[] sampleCustomers = {"Sanjay Reddy", "Deepa Nair", "Rahul Sharma", "Ananya Roy", "Karthik Raja", "Priya Raman"};
                String custName = (customerName != null && !customerName.trim().isEmpty()) 
                    ? customerName.trim() 
                    : sampleCustomers[(int)(System.currentTimeMillis() % sampleCustomers.length)];
                String addr = (deliveryAddress != null && !deliveryAddress.trim().isEmpty())
                    ? deliveryAddress.trim()
                    : sampleAddresses[(int)((System.currentTimeMillis() / 7) % sampleAddresses.length)];
                String ordStatus = (fulfillmentStatus != null && !fulfillmentStatus.trim().isEmpty())
                    ? fulfillmentStatus.trim()
                    : (isToday ? "Processing" : "Delivered");
                String ordTimeStr = isToday 
                    ? "Today, " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("hh:mm a")) 
                    : (chosenDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")) + ", 12:00 PM");

                double finalPaid = paidAmount >= 0 ? paidAmount : addedRevenue;
                double finalBalance = Math.max(0.0, addedRevenue - finalPaid);
                String payStatus = finalBalance <= 0.001 ? "Paid" : (finalPaid > 0.001 ? "Partial" : "Unpaid");
                String finalPayMethod = (finalPaid > 0.001 && paymentMethod != null && !paymentMethod.trim().isEmpty() && !paymentMethod.equalsIgnoreCase("None") && !paymentMethod.equals("-")) 
                    ? paymentMethod.trim() 
                    : "-";
                String finalPayNote = (finalPaid > 0.001 && paymentNote != null && !paymentNote.trim().equals("0")) 
                    ? paymentNote.trim() 
                    : "";

                String insertOrdSql = "INSERT INTO orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertOrdSql)) {
                    pstmt.setString(1, orderId);
                    pstmt.setString(2, custName);
                    pstmt.setString(3, itemSummary);
                    pstmt.setDouble(4, addedRevenue);
                    pstmt.setString(5, addr);
                    pstmt.setString(6, ordStatus);
                    pstmt.setString(7, ordTimeStr);
                    pstmt.setDouble(8, finalPaid);
                    pstmt.setDouble(9, finalBalance);
                    pstmt.setString(10, payStatus);
                    pstmt.setString(11, realId);
                    pstmt.setDate(12, saleSqlDate);
                    pstmt.setString(13, (billingType != null && !billingType.trim().isEmpty()) ? billingType.trim() : "With Bill");
                    pstmt.setString(14, finalPayMethod);
                    pstmt.setString(15, finalPayNote);
                    pstmt.executeUpdate();
                }

                // Record financial transaction ONLY when actual payment was made!
                if (finalPaid > 0.001) {
                    String txnId = "txn_" + System.currentTimeMillis();
                    String txnStatus = finalBalance <= 0.001 ? "Completed" : "Partial";
                    String insertTxnSql = "INSERT INTO transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text) VALUES (?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement pstmt = conn.prepareStatement(insertTxnSql)) {
                        pstmt.setString(1, txnId);
                        pstmt.setString(2, custName);
                        pstmt.setString(3, itemSummary);
                        pstmt.setDouble(4, finalPaid);
                        pstmt.setString(5, finalPayMethod);
                        pstmt.setString(6, txnStatus);
                        pstmt.setString(7, isToday ? "Just Now" : (chosenDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")) + ", 12:00 PM"));
                        pstmt.executeUpdate();
                    }

                    // Record initial payment into order_payments
                    String insertPaySql = """
                        INSERT INTO order_payments (order_id, customer_name, payment_date, amount, payment_method, note)
                        VALUES (?, ?, ?, ?, ?, ?)
                    """;
                    try (PreparedStatement payStmt = conn.prepareStatement(insertPaySql)) {
                        payStmt.setString(1, orderId);
                        payStmt.setString(2, custName);
                        payStmt.setDate(3, saleSqlDate);
                        payStmt.setDouble(4, finalPaid);
                        payStmt.setString(5, finalPayMethod);
                        payStmt.setString(6, !finalPayNote.isEmpty() ? finalPayNote : "Initial payment at order creation");
                        payStmt.executeUpdate();
                    }
                }

                // 6. Update dashboard metrics using product's configured profit margin
                String updateMetricsSql = "UPDATE dashboard_metrics SET total_inventory = (SELECT COALESCE(SUM(stock), 0) FROM products), today_sales = today_sales + ?, today_orders = today_orders + 1, today_profit = today_profit + ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updateMetricsSql)) {
                    pstmt.setDouble(1, baseRevenue);
                    pstmt.setDouble(2, baseRevenue * (prodProfitMargin / 100.0));
                    pstmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                LAST_ERROR.set("Database error while creating order: " + e.getMessage());
                System.err.println("Postgres recordSale error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            LAST_ERROR.set("Database connection error: " + e.getMessage());
            System.err.println("Postgres connection error in recordSale: " + e.getMessage());
            return false;
        }
    }

    // 15b. Create Direct Customer Order in PostgreSQL
    public static boolean createCustomerOrder(String productId, String customerName, int quantity, String sizeName, String address, String fulfillmentStatus) {
        return createCustomerOrder(productId, customerName, quantity, sizeName, address, fulfillmentStatus, -1.0, "With Bill", "Cash", "");
    }

    public static boolean createCustomerOrder(String productId, String customerName, int quantity, String sizeName, String address, String fulfillmentStatus, double paidAmount) {
        return createCustomerOrder(productId, customerName, quantity, sizeName, address, fulfillmentStatus, paidAmount, "With Bill", "Cash", "");
    }

    public static boolean createCustomerOrder(String productId, String customerName, int quantity, String sizeName, String address, String fulfillmentStatus, double paidAmount, String billingType) {
        return createCustomerOrder(productId, customerName, quantity, sizeName, address, fulfillmentStatus, paidAmount, billingType, "Cash", "");
    }

    public static boolean createCustomerOrder(String productId, String customerName, int quantity, String sizeName, String address, String fulfillmentStatus, double paidAmount, String billingType, String paymentMethod, String paymentNote) {
        return createCustomerOrder(productId, customerName, quantity, sizeName, address, fulfillmentStatus, paidAmount, billingType, paymentMethod, paymentNote, -1.0, 0.0, -1.0);
    }

    public static boolean createCustomerOrder(String productId, String customerName, int quantity, String sizeName, String address, String fulfillmentStatus, double paidAmount, String billingType, String paymentMethod, String paymentNote, double customUnitPrice, double customGstRate, double customTotalAmount) {
        if (productId == null || productId.trim().isEmpty()) return false;
        Map<String, Integer> multi = parseSizeQuantities(sizeName);
        if (!multi.isEmpty()) {
            int qSum = 0;
            for (int q : multi.values()) qSum += q;
            if (qSum > 0) quantity = qSum;
        }
        if (quantity <= 0) return false;
        return recordSale(productId, quantity, sizeName, null, customerName, address, fulfillmentStatus, paidAmount, billingType, paymentMethod, paymentNote, customUnitPrice, customGstRate, customTotalAmount);
    }

    // 15c. Update Order Details and Payment Status in PostgreSQL
    public static boolean updateOrder(String orderId, String customerName, String itemsSummary, double totalAmount, double paidAmount, double balanceAmount, String paymentStatus, String fulfillmentStatus, String deliveryAddress) {
        return updateOrder(orderId, customerName, itemsSummary, totalAmount, paidAmount, balanceAmount, paymentStatus, fulfillmentStatus, deliveryAddress, null, null, null);
    }

    public static boolean updateOrder(String orderId, String customerName, String itemsSummary, double totalAmount, double paidAmount, double balanceAmount, String paymentStatus, String fulfillmentStatus, String deliveryAddress, String billingType) {
        return updateOrder(orderId, customerName, itemsSummary, totalAmount, paidAmount, balanceAmount, paymentStatus, fulfillmentStatus, deliveryAddress, billingType, null, null);
    }

    public static boolean updateOrder(String orderId, String customerName, String itemsSummary, double totalAmount, double paidAmount, double balanceAmount, String paymentStatus, String fulfillmentStatus, String deliveryAddress, String billingType, String paymentMethod, String paymentNote) {
        if (orderId == null || orderId.trim().isEmpty()) return false;
        initSchema();
        if (balanceAmount < 0) {
            balanceAmount = Math.max(0.0, totalAmount - paidAmount);
        }
        if (paymentStatus == null || paymentStatus.trim().isEmpty()) {
            paymentStatus = balanceAmount <= 0.001 ? "Paid" : (paidAmount > 0 ? "Partial" : "Unpaid");
        }
        if (paidAmount <= 0.001) {
            paymentMethod = "-";
            paymentNote = "";
        }
        String sql = """
            UPDATE orders
            SET customer_name = COALESCE(NULLIF(?, ''), customer_name),
                items_summary = COALESCE(NULLIF(?, ''), items_summary),
                total_amount = CASE WHEN ? > 0 THEN ? ELSE total_amount END,
                paid_amount = ?,
                balance_amount = ?,
                payment_status = ?,
                fulfillment_status = COALESCE(NULLIF(?, ''), fulfillment_status),
                delivery_address = COALESCE(NULLIF(?, ''), delivery_address),
                billing_type = COALESCE(NULLIF(?, ''), billing_type),
                payment_method = COALESCE(NULLIF(?, ''), payment_method),
                payment_note = COALESCE(?, payment_note)
            WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))
        """;
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, customerName != null ? customerName.trim() : "");
            pstmt.setString(2, itemsSummary != null ? itemsSummary.trim() : "");
            pstmt.setDouble(3, totalAmount);
            pstmt.setDouble(4, totalAmount);
            pstmt.setDouble(5, paidAmount);
            pstmt.setDouble(6, balanceAmount);
            pstmt.setString(7, paymentStatus.trim());
            pstmt.setString(8, fulfillmentStatus != null ? fulfillmentStatus.trim() : "");
            pstmt.setString(9, deliveryAddress != null ? deliveryAddress.trim() : "");
            pstmt.setString(10, billingType != null ? billingType.trim() : "");
            pstmt.setString(11, paymentMethod != null ? paymentMethod.trim() : "");
            pstmt.setString(12, paymentNote != null ? paymentNote.trim() : "");
            pstmt.setString(13, orderId.trim());
            return pstmt.executeUpdate() > 0;
        } catch (Exception e) {
            System.err.println("Postgres updateOrder error: " + e.getMessage());
            return false;
        }
    }

    // 15d. Record Date-Wise Payment Installment for an Order
    public static boolean addOrderPayment(String orderId, String customerName, String paymentDate, double amount, String paymentMethod, String note) {
        if (orderId == null || orderId.trim().isEmpty() || amount <= 0) return false;
        initSchema();
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String cust = customerName != null ? customerName.trim() : "";
                double orderTotal = 0.0;
                String checkSql = "SELECT customer_name, total_amount FROM orders WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
                try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                    pstmt.setString(1, orderId.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            if (cust.isEmpty() && rs.getString("customer_name") != null) {
                                cust = rs.getString("customer_name");
                            }
                            orderTotal = rs.getDouble("total_amount");
                        }
                    }
                }

                String insertSql = """
                    INSERT INTO order_payments (order_id, customer_name, payment_date, amount, payment_method, note)
                    VALUES (?, ?, CASE WHEN ? IS NOT NULL AND ? != '' THEN ?::DATE ELSE CURRENT_DATE END, ?, ?, ?)
                """;
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    pstmt.setString(1, orderId.trim());
                    pstmt.setString(2, cust);
                    pstmt.setString(3, paymentDate != null ? paymentDate.trim() : "");
                    pstmt.setString(4, paymentDate != null ? paymentDate.trim() : "");
                    pstmt.setString(5, paymentDate != null ? paymentDate.trim() : "");
                    pstmt.setDouble(6, amount);
                    pstmt.setString(7, (paymentMethod != null && !paymentMethod.trim().isEmpty()) ? paymentMethod.trim() : "Cash");
                    pstmt.setString(8, note != null ? note.trim() : "Installment payment");
                    pstmt.executeUpdate();
                }

                // Sum up all payments for this order
                double totalPaidSoFar = 0.0;
                String sumSql = "SELECT COALESCE(SUM(amount), 0.0) AS sum_paid FROM order_payments WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?))";
                try (PreparedStatement pstmt = conn.prepareStatement(sumSql)) {
                    pstmt.setString(1, orderId.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            totalPaidSoFar = rs.getDouble("sum_paid");
                        }
                    }
                }

                double newBalance = Math.max(0.0, orderTotal - totalPaidSoFar);
                String newStatus = newBalance <= 0.001 ? "Paid" : (totalPaidSoFar > 0 ? "Partial" : "Unpaid");

                String updateSql = """
                    UPDATE orders
                    SET paid_amount = ?,
                        balance_amount = ?,
                        payment_status = ?,
                        payment_method = CASE WHEN payment_method IS NULL OR payment_method = '-' OR payment_method = '' OR payment_method = 'None' THEN ? ELSE payment_method END
                    WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))
                """;
                try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                    pstmt.setDouble(1, totalPaidSoFar);
                    pstmt.setDouble(2, newBalance);
                    pstmt.setString(3, newStatus);
                    pstmt.setString(4, (paymentMethod != null && !paymentMethod.trim().isEmpty()) ? paymentMethod.trim() : "Cash");
                    pstmt.setString(5, orderId.trim());
                    pstmt.executeUpdate();
                }

                // Log payment installment into transactions stream
                String txnId = "txn_" + System.currentTimeMillis();
                String txnStatus = newBalance <= 0.001 ? "Completed" : "Partial";
                String insertTxnSql = "INSERT INTO transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text) VALUES (?, ?, ?, ?, ?, ?, 'Just Now')";
                try (PreparedStatement pstmt = conn.prepareStatement(insertTxnSql)) {
                    pstmt.setString(1, txnId);
                    pstmt.setString(2, cust);
                    pstmt.setString(3, "Installment Payment for Order " + orderId.trim());
                    pstmt.setDouble(4, amount);
                    pstmt.setString(5, (paymentMethod != null && !paymentMethod.trim().isEmpty()) ? paymentMethod.trim() : "Cash");
                    pstmt.setString(6, txnStatus);
                    pstmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres addOrderPayment error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres connection error in addOrderPayment: " + e.getMessage());
            return false;
        }
    }

    // Helper: Restore stock to products and product_sizes from an order's items_summary
    public static void restoreStockForOrder(Connection conn, String orderId) {
        if (orderId == null || orderId.trim().isEmpty()) return;
        try {
            String sql = "SELECT items_summary, total_amount FROM orders WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
            String itemsSummary = null;
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, orderId.trim());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        itemsSummary = rs.getString("items_summary");
                    }
                }
            }

            if (itemsSummary == null || itemsSummary.trim().isEmpty()) return;

            int pIdx = itemsSummary.indexOf(" (");
            String prodName = (pIdx > 0) ? itemsSummary.substring(0, pIdx).trim() : itemsSummary.trim();

            String findProdSql = "SELECT id, stock, category FROM products WHERE LOWER(TRIM(name)) = LOWER(TRIM(?)) LIMIT 1";
            String productId = null;
            try (PreparedStatement pstmt = conn.prepareStatement(findProdSql)) {
                pstmt.setString(1, prodName);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        productId = rs.getString("id");
                    }
                }
            }

            if (productId == null) return;

            int totalQty = 0;
            if (itemsSummary.contains("- Total:")) {
                int tIdx = itemsSummary.indexOf("- Total:");
                int pcsIdx = itemsSummary.indexOf("pcs", tIdx);
                if (pcsIdx > tIdx) {
                    try {
                        totalQty = Integer.parseInt(itemsSummary.substring(tIdx + 8, pcsIdx).trim());
                    } catch (Exception ignored) {}
                }
            } else if (itemsSummary.contains("Qty:")) {
                int qIdx = itemsSummary.indexOf("Qty:");
                int commaIdx = itemsSummary.indexOf(",", qIdx);
                int closeIdx = itemsSummary.indexOf(")", qIdx);
                int endIdx = (commaIdx > qIdx && commaIdx < (closeIdx > 0 ? closeIdx : itemsSummary.length())) ? commaIdx : closeIdx;
                if (endIdx > qIdx) {
                    try {
                        totalQty = Integer.parseInt(itemsSummary.substring(qIdx + 4, endIdx).trim());
                    } catch (Exception ignored) {}
                }
            }

            // Restore individual sizes if formatted like (32: 1, 34: 1, 36: 1 ...)
            if (pIdx > 0 && itemsSummary.contains(":") && itemsSummary.contains(")")) {
                int closeParen = itemsSummary.indexOf(")", pIdx);
                if (closeParen > pIdx) {
                    String inner = itemsSummary.substring(pIdx + 2, closeParen);
                    if (inner.contains("- Total:")) {
                        inner = inner.substring(0, inner.indexOf("- Total:")).trim();
                    }
                    String[] sizeParts = inner.split(",");
                    int parsedQtySum = 0;
                    for (String sp : sizeParts) {
                        if (sp.contains(":")) {
                            String[] kv = sp.split(":");
                            if (kv.length >= 2) {
                                String sName = kv[0].replace("Size", "").trim();
                                try {
                                    int sQty = Integer.parseInt(kv[1].trim());
                                    if (sQty > 0) {
                                        parsedQtySum += sQty;
                                        String updSizeSql = "UPDATE product_sizes SET stock = stock + ?, sold = GREATEST(0, sold - ?) WHERE product_id = ? AND LOWER(TRIM(size_name)) = LOWER(TRIM(?))";
                                        try (PreparedStatement pstmt = conn.prepareStatement(updSizeSql)) {
                                            pstmt.setInt(1, sQty);
                                            pstmt.setInt(2, sQty);
                                            pstmt.setString(3, productId);
                                            pstmt.setString(4, sName);
                                            pstmt.executeUpdate();
                                        }
                                    }
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                    if (totalQty <= 0 && parsedQtySum > 0) {
                        totalQty = parsedQtySum;
                    }
                }
            }

            // Restore products table stock
            if (totalQty > 0) {
                String updProdSql = "UPDATE products SET stock = stock + ?, today_sold = GREATEST(0, today_sold - ?) WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updProdSql)) {
                    pstmt.setInt(1, totalQty);
                    pstmt.setInt(2, totalQty);
                    pstmt.setString(3, productId);
                    pstmt.executeUpdate();
                }

                // Log into product_stock_additions
                String addSql = """
                    INSERT INTO product_stock_additions (product_id, product_name, quantity, size_breakdown, supplier, note)
                    VALUES (?, ?, ?, ?, 'Order Restock', ?)
                """;
                try (PreparedStatement pstmt = conn.prepareStatement(addSql)) {
                    pstmt.setString(1, productId);
                    pstmt.setString(2, prodName);
                    pstmt.setInt(3, totalQty);
                    pstmt.setString(4, itemsSummary);
                    pstmt.setString(5, "Restocked on payment removal for order " + orderId.trim());
                    pstmt.executeUpdate();
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            System.err.println("Error restoring stock for order " + orderId + ": " + e.getMessage());
        }
    }

    // Delete single order payment from PostgreSQL and update the corresponding order (with optional restock)
    public static boolean deleteOrderPayment(int paymentId, boolean restock) {
        if (paymentId <= 0) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String orderId = null;
                double paymentAmount = 0.0;
                String checkSql = "SELECT order_id, amount FROM order_payments WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                    pstmt.setInt(1, paymentId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            orderId = rs.getString("order_id");
                            paymentAmount = rs.getDouble("amount");
                        }
                    }
                }

                if (orderId == null || orderId.trim().isEmpty()) {
                    conn.rollback();
                    return false;
                }

                // If restock requested, return order items to inventory
                if (restock) {
                    restoreStockForOrder(conn, orderId);
                }

                // Delete the payment entry
                String delSql = "DELETE FROM order_payments WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(delSql)) {
                    pstmt.setInt(1, paymentId);
                    pstmt.executeUpdate();
                }

                // Get original order total
                double orderTotal = 0.0;
                String ordSql = "SELECT total_amount FROM orders WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
                try (PreparedStatement pstmt = conn.prepareStatement(ordSql)) {
                    pstmt.setString(1, orderId.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            orderTotal = rs.getDouble("total_amount");
                        }
                    }
                }

                // Recalculate remaining payments for this order
                double totalPaidSoFar = 0.0;
                String sumSql = "SELECT COALESCE(SUM(amount), 0.0) AS sum_paid FROM order_payments WHERE LOWER(TRIM(order_id)) = LOWER(TRIM(?))";
                try (PreparedStatement pstmt = conn.prepareStatement(sumSql)) {
                    pstmt.setString(1, orderId.trim());
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            totalPaidSoFar = rs.getDouble("sum_paid");
                        }
                    }
                }

                double newBalance = Math.max(0.0, orderTotal - totalPaidSoFar);
                String newStatus = newBalance <= 0.001 ? "Paid" : (totalPaidSoFar > 0 ? "Partial" : "Unpaid");

                String updateSql = """
                    UPDATE orders
                    SET paid_amount = ?,
                        balance_amount = ?,
                        payment_status = ?
                    WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))
                """;
                try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                    pstmt.setDouble(1, totalPaidSoFar);
                    pstmt.setDouble(2, newBalance);
                    pstmt.setString(3, newStatus);
                    pstmt.setString(4, orderId.trim());
                    pstmt.executeUpdate();
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres deleteOrderPayment error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres connection error in deleteOrderPayment: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteOrderPayment(int paymentId) {
        return deleteOrderPayment(paymentId, false);
    }

    // 15e. Fetch Customer Order History and Payment Ledger
    public static String getCustomerHistoryJson(String customerName) {
        initSchema();
        if (customerName == null || customerName.trim().isEmpty()) {
            return "{\"orders\":[],\"allPayments\":[],\"totalSpent\":0.0,\"totalPaid\":0.0,\"totalBalance\":0.0,\"orderCount\":0}";
        }
        String cust = customerName.trim();
        String sql = "SELECT * FROM orders WHERE LOWER(TRIM(customer_name)) = LOWER(TRIM(?)) ORDER BY id DESC";
        StringBuilder ordersSb = new StringBuilder("[");
        double totalSpent = 0.0;
        double totalPaid = 0.0;
        double totalBalance = 0.0;
        int orderCount = 0;
        String latestAddress = "";

        try (Connection conn = getConnection()) {
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, cust);
                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) ordersSb.append(",");
                        double total = rs.getDouble("total_amount");
                        double paid = rs.getDouble("paid_amount");
                        double balance = rs.getDouble("balance_amount");
                        String payStatus = rs.getString("payment_status");
                        if (payStatus == null || payStatus.trim().isEmpty()) {
                            payStatus = balance <= 0.001 ? "Paid" : (paid > 0 ? "Partial" : "Unpaid");
                        }
                        totalSpent += total;
                        totalPaid += paid;
                        totalBalance += balance;
                        orderCount++;
                        if (latestAddress.isEmpty() && rs.getString("delivery_address") != null) {
                            latestAddress = rs.getString("delivery_address");
                        }

                        String paymentsJson = getOrderPaymentsJson(conn, rs.getString("id"));
                        String cName = rs.getString("customer_name");
                        String bType = rs.getString("billing_type");
                        if (bType == null || bType.trim().isEmpty()) bType = "With Bill";
                        String pMethod = rs.getString("payment_method");
                        if (pMethod == null || pMethod.trim().isEmpty()) pMethod = "Cash";
                        String pNote = rs.getString("payment_note");
                        if (pNote == null) pNote = "";

                        ordersSb.append(String.format(Locale.US, """
                        {"id":"%s","customer":"%s","items":"%s","total":%.2f,"paid":%.2f,"balance":%.2f,"paymentStatus":"%s","status":"%s","address":"%s","date":"%s","payments":%s,"billingType":"%s","paymentMethod":"%s","paymentNote":"%s"}
                        """,
                        rs.getString("id"),
                        cName.replace("\"", "\\\""),
                        rs.getString("items_summary"),
                        total, paid, balance, payStatus,
                        rs.getString("fulfillment_status"), rs.getString("delivery_address"),
                        rs.getString("order_timestamp"),
                        paymentsJson,
                        bType,
                        pMethod,
                        pNote.replace("\"", "\\\"")
                        ));
                        first = false;
                    }
                }
            }

            // Fetch all payments made by this customer across dates
            StringBuilder allPaymentsSb = new StringBuilder("[");
            String allPaySql = "SELECT id, order_id, customer_name, payment_date, amount, payment_method, note, created_at FROM order_payments WHERE LOWER(TRIM(customer_name)) = LOWER(TRIM(?)) ORDER BY payment_date DESC, id DESC";
            try (PreparedStatement payPstmt = conn.prepareStatement(allPaySql)) {
                payPstmt.setString(1, cust);
                try (ResultSet payRs = payPstmt.executeQuery()) {
                    boolean first = true;
                    while (payRs.next()) {
                        if (!first) allPaymentsSb.append(",");
                        allPaymentsSb.append(String.format(Locale.US, """
                        {"id":%d,"orderId":"%s","date":"%s","amount":%.2f,"method":"%s","note":"%s"}
                        """,
                        payRs.getInt("id"),
                        payRs.getString("order_id"),
                        payRs.getString("payment_date"),
                        payRs.getDouble("amount"),
                        payRs.getString("payment_method") != null ? payRs.getString("payment_method").replace("\"", "\\\"") : "Cash",
                        payRs.getString("note") != null ? payRs.getString("note").replace("\"", "\\\"") : ""
                        ));
                        first = false;
                    }
                }
            } catch (Exception e) {
                System.err.println("Error querying all payments for customer: " + e.getMessage());
            }
            allPaymentsSb.append("]");

            ordersSb.append("]");

            return String.format(Locale.US, """
            {
                "customerName": "%s",
                "orderCount": %d,
                "totalSpent": %.2f,
                "totalPaid": %.2f,
                "totalBalance": %.2f,
                "deliveryAddress": "%s",
                "orders": %s,
                "allPayments": %s
            }
            """,
            cust.replace("\"", "\\\""), orderCount, totalSpent, totalPaid, totalBalance,
            latestAddress.replace("\"", "\\\""), ordersSb.toString(), allPaymentsSb.toString());
        } catch (Exception e) {
            System.err.println("Postgres getCustomerHistoryJson error: " + e.getMessage());
            ordersSb.append("]");
            return "{\"orders\":[],\"allPayments\":[],\"totalSpent\":0.0,\"totalPaid\":0.0,\"totalBalance\":0.0,\"orderCount\":0}";
        }
    }

    // 16. Update Individual Size Stock
    public static boolean updateSizeStock(String productId, String sizeName, int newStock) {
        if (newStock < 0 || productId == null || sizeName == null || sizeName.trim().isEmpty()) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "UPDATE product_sizes SET stock = ? WHERE product_id = ? AND LOWER(size_name) = LOWER(?)";
                int rows = 0;
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, newStock);
                    pstmt.setString(2, productId);
                    pstmt.setString(3, sizeName.trim());
                    rows = pstmt.executeUpdate();
                }

                if (rows == 0) {
                    String insertSql = "INSERT INTO product_sizes (product_id, size_name, stock, sold) VALUES (?, ?, ?, 0) ON CONFLICT (product_id, size_name) DO UPDATE SET stock = EXCLUDED.stock";
                    try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                        pstmt.setString(1, productId);
                        pstmt.setString(2, sizeName.trim());
                        pstmt.setInt(3, newStock);
                        pstmt.executeUpdate();
                    }
                }

                // Recalculate total product stock
                String sumSql = "UPDATE products SET stock = (SELECT COALESCE(SUM(stock), 0) FROM product_sizes WHERE product_id = ?), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sumSql)) {
                    pstmt.setString(1, productId);
                    pstmt.setString(2, productId);
                    pstmt.executeUpdate();
                }

                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("UPDATE dashboard_metrics SET total_inventory = (SELECT COALESCE(SUM(stock), 0) FROM products)");
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres updateSizeStock error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres error in updateSizeStock: " + e.getMessage());
            return false;
        }
    }

    // 17. Add Size Variant to Product
    public static boolean addSizeToProduct(String productId, String sizeName, int initialStock) {
        if (sizeName == null || sizeName.trim().isEmpty() || initialStock < 0 || productId == null) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "INSERT INTO product_sizes (product_id, size_name, stock, sold) VALUES (?, ?, ?, 0) ON CONFLICT (product_id, size_name) DO UPDATE SET stock = EXCLUDED.stock";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, productId);
                    pstmt.setString(2, sizeName.trim());
                    pstmt.setInt(3, initialStock);
                    pstmt.executeUpdate();
                }

                String sumSql = "UPDATE products SET stock = (SELECT COALESCE(SUM(stock), 0) FROM product_sizes WHERE product_id = ?), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sumSql)) {
                    pstmt.setString(1, productId);
                    pstmt.setString(2, productId);
                    pstmt.executeUpdate();
                }

                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("UPDATE dashboard_metrics SET total_inventory = (SELECT COALESCE(SUM(stock), 0) FROM products)");
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres addSizeToProduct error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres error in addSizeToProduct: " + e.getMessage());
            return false;
        }
    }

    // 17b. Delete Size Variant from Product
    public static boolean deleteSizeFromProduct(String productId, String sizeName, int sizeId) {
        if (productId == null || productId.trim().isEmpty()) return false;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (sizeId > 0) {
                    String sql = "DELETE FROM product_sizes WHERE id = ? AND product_id = ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        pstmt.setInt(1, sizeId);
                        pstmt.setString(2, productId.trim());
                        pstmt.executeUpdate();
                    }
                } else if (sizeName != null && !sizeName.trim().isEmpty()) {
                    String sql = "DELETE FROM product_sizes WHERE product_id = ? AND LOWER(size_name) = LOWER(?)";
                    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        pstmt.setString(1, productId.trim());
                        pstmt.setString(2, sizeName.trim());
                        pstmt.executeUpdate();
                    }
                } else {
                    conn.rollback();
                    return false;
                }

                // Recalculate total product stock
                String sumSql = "UPDATE products SET stock = (SELECT COALESCE(SUM(stock), 0) FROM product_sizes WHERE product_id = ?), updated_at = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sumSql)) {
                    pstmt.setString(1, productId.trim());
                    pstmt.setString(2, productId.trim());
                    pstmt.executeUpdate();
                }

                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("UPDATE dashboard_metrics SET total_inventory = (SELECT COALESCE(SUM(stock), 0) FROM products)");
                }

                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.err.println("Postgres deleteSizeFromProduct error: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception e) {
            System.err.println("Postgres error in deleteSizeFromProduct: " + e.getMessage());
            return false;
        }
    }

    // 18. Fetch Product Sales & Stock History Date-Wise
    public static String getProductSalesHistoryJson(String productId, String dateFilter) {
        initSchema();
        if (productId == null || productId.trim().isEmpty()) {
            return "{}";
        }
        String pId = productId.trim();
        java.time.LocalDate now = java.time.LocalDate.now();
        java.time.LocalDate yesterday = now.minusDays(1);

        java.time.LocalDate targetDate = now;
        boolean isAllTime = "all".equalsIgnoreCase(dateFilter);
        if (dateFilter != null && !dateFilter.trim().isEmpty() && !isAllTime) {
            try {
                targetDate = java.time.LocalDate.parse(dateFilter.trim());
            } catch (Exception ignored) {}
        }

        java.sql.Date targetSqlDate = java.sql.Date.valueOf(targetDate);
        String targetDateStr = targetDate.toString();
        String targetDateLabel = targetDate.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy"));
        boolean isToday = targetDate.equals(now);
        boolean isYesterday = targetDate.equals(yesterday);

        try (Connection conn = getConnection()) {
            // 1. Get Product Basics
            String prodSql = "SELECT id, name, category, price, stock, today_sold, initial_stock, revenue, created_at, profit_margin, cost_price, est_profit_amount FROM products WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
            String realId = pId;
            String prodName = "Product";
            double unitPrice = 0.0;
            int currentStock = 0;
            int todaySold = 0;
            int initialStock = 0;
            double totalRevenue = 0.0;
            String createdAtStr = "";
            double profitMargin = 25.0;
            double costPrice = 0.0;
            double estProfitAmount = 0.0;

            try (PreparedStatement pstmt = conn.prepareStatement(prodSql)) {
                pstmt.setString(1, pId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        realId = rs.getString("id");
                        prodName = rs.getString("name");
                        unitPrice = rs.getDouble("price");
                        currentStock = rs.getInt("stock");
                        todaySold = rs.getInt("today_sold");
                        initialStock = rs.getInt("initial_stock");
                        totalRevenue = rs.getDouble("revenue");
                        Timestamp ts = rs.getTimestamp("created_at");
                        createdAtStr = ts != null ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(ts) : "";
                        double pm = rs.getDouble("profit_margin");
                        if (!rs.wasNull() && pm > 0) profitMargin = pm;
                        costPrice = rs.getDouble("cost_price");
                        estProfitAmount = rs.getDouble("est_profit_amount");
                        if (estProfitAmount <= 0) {
                            estProfitAmount = unitPrice * (profitMargin / 100.0);
                        }
                    } else {
                        return "{\"error\": \"Product not found\"}";
                    }
                }
            }

            if (initialStock <= 0) {
                initialStock = currentStock + todaySold;
            }

            // 2. Sales and Revenue on Target Date (Excluding GST)
            int soldOnDate = 0;
            double revenueOnDate = 0.0;
            if (isAllTime) {
                String allTimeSql = "SELECT COALESCE(SUM(quantity), 0) as sold_cnt, COALESCE(SUM(total_amount), 0.0) as rev_amt FROM product_sales_history WHERE product_id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(allTimeSql)) {
                    pstmt.setString(1, realId);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            soldOnDate = rs.getInt("sold_cnt");
                            revenueOnDate = rs.getDouble("rev_amt");
                        }
                    }
                }
                if (soldOnDate == 0 && todaySold > 0) {
                    soldOnDate = todaySold;
                    revenueOnDate = totalRevenue;
                }
            } else {
                String dateMetricsSql = "SELECT COALESCE(SUM(quantity), 0) as sold_cnt, COALESCE(SUM(total_amount), 0.0) as rev_amt FROM product_sales_history WHERE product_id = ? AND sale_date = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(dateMetricsSql)) {
                    pstmt.setString(1, realId);
                    pstmt.setDate(2, targetSqlDate);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            soldOnDate = rs.getInt("sold_cnt");
                            revenueOnDate = rs.getDouble("rev_amt");
                        }
                    }
                }
            }

            double estProfitOnDate = revenueOnDate * (profitMargin / 100.0);

            // 3. Units sold after target date (to accurately deduce stock as of end of target date)
            int soldAfter = 0;
            String afterSql = "SELECT COALESCE(SUM(quantity), 0) as sold_after FROM product_sales_history WHERE product_id = ? AND sale_date > ?";
            try (PreparedStatement pstmt = conn.prepareStatement(afterSql)) {
                pstmt.setString(1, realId);
                pstmt.setDate(2, targetSqlDate);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        soldAfter = rs.getInt("sold_after");
                    }
                }
            }

            int stockAsOfDate = currentStock + soldAfter;
            int stockStartOfDate = stockAsOfDate + soldOnDate;

            // 4. Size Breakdown for Target Date
            StringBuilder sizesSb = new StringBuilder("[");
            String sizeSql = "SELECT size_name, COALESCE(SUM(quantity), 0) as size_sold, COALESCE(SUM(total_amount), 0.0) as size_rev FROM product_sales_history WHERE product_id = ? " +
                (isAllTime ? "" : "AND sale_date = ? ") +
                "GROUP BY size_name ORDER BY size_name ASC";
            try (PreparedStatement pstmt = conn.prepareStatement(sizeSql)) {
                pstmt.setString(1, realId);
                if (!isAllTime) {
                    pstmt.setDate(2, targetSqlDate);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) sizesSb.append(",");
                        sizesSb.append(String.format(Locale.US, """
                        {"size":"%s","sold":%d,"revenue":%.2f}
                        """, rs.getString("size_name"), rs.getInt("size_sold"), rs.getDouble("size_rev")));
                        first = false;
                    }
                }
            }
            sizesSb.append("]");

            // 5. Detailed Sales Audit Logs for Target Date (or all logs)
            StringBuilder logsSb = new StringBuilder("[");
            String logsSql = "SELECT id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at FROM product_sales_history WHERE product_id = ? " +
                (isAllTime ? "" : "AND sale_date = ? ") +
                "ORDER BY id DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(logsSql)) {
                pstmt.setString(1, realId);
                if (!isAllTime) {
                    pstmt.setDate(2, targetSqlDate);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) logsSb.append(",");
                        Timestamp ts = rs.getTimestamp("created_at");
                        String timeStr = ts != null ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(ts) : rs.getDate("sale_date").toString();
                        logsSb.append(String.format(Locale.US, """
                        {"id":%d,"saleDate":"%s","sizeName":"%s","quantity":%d,"unitPrice":%.2f,"totalAmount":%.2f,"stockBefore":%d,"stockAfter":%d,"time":"%s"}
                        """,
                        rs.getInt("id"), rs.getDate("sale_date").toString(),
                        rs.getString("size_name") != null ? rs.getString("size_name") : "All",
                        rs.getInt("quantity"), rs.getDouble("unit_price"), rs.getDouble("total_amount"),
                        rs.getInt("stock_before"), rs.getInt("stock_after"), timeStr));
                        first = false;
                    }
                }
            }
            logsSb.append("]");

            // 6. All Dates Summary (Daily historical aggregates for the product)
            StringBuilder allDatesSb = new StringBuilder("[");
            String allDatesSql = "SELECT sale_date, SUM(quantity) as day_sold, SUM(total_amount) as day_rev, MIN(stock_after) as end_stock FROM product_sales_history WHERE product_id = ? GROUP BY sale_date ORDER BY sale_date DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(allDatesSql)) {
                pstmt.setString(1, realId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) allDatesSb.append(",");
                        allDatesSb.append(String.format(Locale.US, """
                        {"date":"%s","sold":%d,"revenue":%.2f,"stockAfter":%d}
                        """, rs.getDate("sale_date").toString(), rs.getInt("day_sold"), rs.getDouble("day_rev"), rs.getInt("end_stock")));
                        first = false;
                    }
                }
            }
            allDatesSb.append("]");

            // 7. Stock Additions / Inward Replenishments (Separate records for each restock event)
            StringBuilder additionsSb = new StringBuilder("[");
            String addSql = "SELECT id, addition_date, quantity, size_breakdown, stock_before, stock_after, supplier, note, created_at FROM product_stock_additions WHERE product_id = ? " +
                (isAllTime ? "" : "AND addition_date = ? ") +
                "ORDER BY addition_date DESC, id DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(addSql)) {
                pstmt.setString(1, realId);
                if (!isAllTime) {
                    pstmt.setDate(2, targetSqlDate);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    boolean first = true;
                    while (rs.next()) {
                        if (!first) additionsSb.append(",");
                        Timestamp ts = rs.getTimestamp("created_at");
                        String timeStr = ts != null ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(ts) : rs.getDate("addition_date").toString();
                        additionsSb.append(String.format(Locale.US, """
                        {"id":%d,"additionDate":"%s","quantity":%d,"sizeBreakdown":"%s","stockBefore":%d,"stockAfter":%d,"supplier":"%s","note":"%s","time":"%s"}
                        """,
                        rs.getInt("id"), rs.getDate("addition_date").toString(),
                        rs.getInt("quantity"),
                        escapeJson(rs.getString("size_breakdown")),
                        rs.getInt("stock_before"), rs.getInt("stock_after"),
                        escapeJson(rs.getString("supplier")),
                        escapeJson(rs.getString("note")),
                        timeStr));
                        first = false;
                    }
                }
            }
            additionsSb.append("]");

            return String.format(Locale.US, """
            {
                "productId": "%s",
                "productName": "%s",
                "targetDate": "%s",
                "targetDateLabel": "%s",
                "isTargetToday": %b,
                "isTargetYesterday": %b,
                "isAllTime": %b,
                "initialStock": %d,
                "currentStock": %d,
                "stockStartOfDate": %d,
                "stockAsOfDate": %d,
                "soldOnDate": %d,
                "revenueOnDate": %.2f,
                "profitMargin": %.2f,
                "costPrice": %.2f,
                "estProfitAmount": %.2f,
                "estProfitOnDate": %.2f,
                "totalSoldAllTime": %d,
                "totalRevenueAllTime": %.2f,
                "createdAt": "%s",
                "sizeBreakdown": %s,
                "historyLogs": %s,
                "allDatesSummary": %s,
                "stockAdditions": %s
            }
            """,
            realId, prodName, targetDateStr, targetDateLabel, isToday, isYesterday, isAllTime,
            initialStock, currentStock, stockStartOfDate, stockAsOfDate, soldOnDate, revenueOnDate,
            profitMargin, costPrice, estProfitAmount, estProfitOnDate,
            todaySold, totalRevenue, createdAtStr,
            sizesSb.toString(), logsSb.toString(), allDatesSb.toString(), additionsSb.toString());

        } catch (Exception e) {
            System.err.println("Postgres getProductSalesHistoryJson error: " + e.getMessage());
            return "{\"error\": \"" + e.getMessage() + "\"}";
        }
    }

    // 19. Update Product Estimated Profit Margin & Amount
    public static boolean updateProductProfitMargin(String productId, double profitMargin, double estProfitAmount, double costPrice) {
        if (productId == null || productId.trim().isEmpty()) return false;
        initSchema();
        try (Connection conn = getConnection()) {
            double currentPrice = 0.0;
            String pSql = "SELECT price FROM products WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
            try (PreparedStatement pstmt = conn.prepareStatement(pSql)) {
                pstmt.setString(1, productId.trim());
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    currentPrice = rs.getDouble("price");
                }
            }

            if (currentPrice > 0) {
                if (profitMargin <= 0 && estProfitAmount > 0) {
                    profitMargin = (estProfitAmount / currentPrice) * 100.0;
                } else if (estProfitAmount <= 0 && profitMargin > 0) {
                    estProfitAmount = currentPrice * (profitMargin / 100.0);
                }
                if (costPrice <= 0 && estProfitAmount > 0) {
                    costPrice = Math.max(0.0, currentPrice - estProfitAmount);
                }
            }

            String sql = "UPDATE products SET profit_margin = ?, est_profit_amount = ?, cost_price = ?, updated_at = CURRENT_TIMESTAMP WHERE LOWER(TRIM(id)) = LOWER(TRIM(?))";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setDouble(1, profitMargin);
                pstmt.setDouble(2, estProfitAmount);
                pstmt.setDouble(3, costPrice);
                pstmt.setString(4, productId.trim());
                return pstmt.executeUpdate() > 0;
            }
        } catch (Exception e) {
            System.err.println("Postgres updateProductProfitMargin error: " + e.getMessage());
            return false;
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // 20. Executive Product Sales & Stock Report (Overall or Date-Range Filtered)
    public static String getProductReportJson(String fromDateStr, String toDateStr) {
        initSchema();
        java.sql.Date fromSqlDate = null;
        java.sql.Date toSqlDate = null;
        boolean hasFilter = false;

        if (fromDateStr != null && !fromDateStr.trim().isEmpty() && !"all".equalsIgnoreCase(fromDateStr.trim())) {
            try {
                fromSqlDate = java.sql.Date.valueOf(fromDateStr.trim());
                hasFilter = true;
            } catch (Exception ignored) {}
        }
        if (toDateStr != null && !toDateStr.trim().isEmpty() && !"all".equalsIgnoreCase(toDateStr.trim())) {
            try {
                toSqlDate = java.sql.Date.valueOf(toDateStr.trim());
                hasFilter = true;
            } catch (Exception ignored) {}
        }

        String filterLabel = "Overall (All Dates)";
        if (fromSqlDate != null && toSqlDate != null) {
            if (fromSqlDate.equals(toSqlDate)) {
                filterLabel = fromSqlDate.toString();
            } else {
                filterLabel = fromSqlDate.toString() + " to " + toSqlDate.toString();
            }
        } else if (fromSqlDate != null) {
            filterLabel = "From " + fromSqlDate.toString();
        } else if (toSqlDate != null) {
            filterLabel = "Up to " + toSqlDate.toString();
        }

        try (Connection conn = getConnection()) {
            StringBuilder pSql = new StringBuilder();
            pSql.append("SELECT p.id, p.name, p.category, p.price, p.stock, p.initial_stock, p.status, ")
                .append("p.profit_margin, p.cost_price, p.est_profit_amount, p.today_sold, p.revenue, ")
                .append("COALESCE(SUM(psh.quantity), 0) as period_sold, ")
                .append("COALESCE(SUM(psh.total_amount), 0.0) as period_revenue ")
                .append("FROM products p ")
                .append("LEFT JOIN product_sales_history psh ON psh.product_id = p.id ");

            if (fromSqlDate != null) {
                pSql.append(" AND psh.sale_date >= ? ");
            }
            if (toSqlDate != null) {
                pSql.append(" AND psh.sale_date <= ? ");
            }

            pSql.append("GROUP BY p.id, p.name, p.category, p.price, p.stock, p.initial_stock, p.status, ")
                .append("p.profit_margin, p.cost_price, p.est_profit_amount, p.today_sold, p.revenue ")
                .append("ORDER BY period_revenue DESC, p.stock ASC, p.name ASC");

            List<Map<String, Object>> prodList = new ArrayList<>();
            int totalInventory = 0;
            int totalSold = 0;
            double totalRevenue = 0.0;
            double totalEstProfit = 0.0;

            try (PreparedStatement pstmt = conn.prepareStatement(pSql.toString())) {
                int paramIdx = 1;
                if (fromSqlDate != null) pstmt.setDate(paramIdx++, fromSqlDate);
                if (toSqlDate != null) pstmt.setDate(paramIdx++, toSqlDate);

                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        String pId = rs.getString("id");
                        String pName = rs.getString("name");
                        String cat = rs.getString("category");
                        double price = rs.getDouble("price");
                        int curStock = rs.getInt("stock");
                        int initStock = rs.getInt("initial_stock");
                        String status = rs.getString("status");
                        double pMargin = rs.getDouble("profit_margin");
                        if (rs.wasNull() || pMargin <= 0) pMargin = 25.0;
                        double cPrice = rs.getDouble("cost_price");
                        if (cPrice <= 0) cPrice = Math.max(0.0, price * (1.0 - pMargin / 100.0));

                        int pSold = rs.getInt("period_sold");
                        double pRev = rs.getDouble("period_revenue");

                        // If overall and no sales history rows, fallback to today_sold/revenue
                        if (!hasFilter && pSold == 0 && rs.getInt("today_sold") > 0) {
                            pSold = rs.getInt("today_sold");
                            pRev = rs.getDouble("revenue");
                        }

                        double estProfit = pRev * (pMargin / 100.0);

                        totalInventory += curStock;
                        totalSold += pSold;
                        totalRevenue += pRev;
                        totalEstProfit += estProfit;

                        // Fetch size sales breakdown
                        Map<String, Integer> sizeSoldMap = new LinkedHashMap<>();
                        Map<String, Double> sizeRevMap = new LinkedHashMap<>();
                        StringBuilder sSql = new StringBuilder("SELECT size_name, COALESCE(SUM(quantity), 0) as s_qty, COALESCE(SUM(total_amount), 0.0) as s_rev FROM product_sales_history WHERE product_id = ? ");
                        if (fromSqlDate != null) sSql.append(" AND sale_date >= ? ");
                        if (toSqlDate != null) sSql.append(" AND sale_date <= ? ");
                        sSql.append("GROUP BY size_name ORDER BY size_name ASC");

                        try (PreparedStatement sp = conn.prepareStatement(sSql.toString())) {
                            int spIdx = 1;
                            sp.setString(spIdx++, pId);
                            if (fromSqlDate != null) sp.setDate(spIdx++, fromSqlDate);
                            if (toSqlDate != null) sp.setDate(spIdx++, toSqlDate);
                            try (ResultSet srs = sp.executeQuery()) {
                                while (srs.next()) {
                                    String sn = srs.getString("size_name");
                                    if (sn != null && !sn.isEmpty()) {
                                        sizeSoldMap.put(sn, srs.getInt("s_qty"));
                                        sizeRevMap.put(sn, srs.getDouble("s_rev"));
                                    }
                                }
                            }
                        }

                        // Fetch available sizes & current stock
                        ensureProductSizes(conn, pId, cat, curStock);
                        StringBuilder sizesSb = new StringBuilder("[");
                        String psSql = "SELECT size_name, stock FROM product_sizes WHERE product_id = ? ORDER BY id ASC";
                        Set<String> seenSizes = new HashSet<>();
                        boolean firstSz = true;
                        try (PreparedStatement psp = conn.prepareStatement(psSql)) {
                            psp.setString(1, pId);
                            try (ResultSet psrs = psp.executeQuery()) {
                                while (psrs.next()) {
                                    String sName = psrs.getString("size_name");
                                    if (sName == null || sName.isEmpty()) continue;
                                    seenSizes.add(sName);
                                    if (!firstSz) sizesSb.append(",");
                                    int szStock = psrs.getInt("stock");
                                    int szSold = sizeSoldMap.getOrDefault(sName, 0);
                                    double szRev = sizeRevMap.getOrDefault(sName, 0.0);
                                    sizesSb.append(String.format(Locale.US,
                                        "{\"size\":\"%s\",\"currentStock\":%d,\"sold\":%d,\"revenue\":%.2f}",
                                        escapeJson(sName), szStock, szSold, szRev));
                                    firstSz = false;
                                }
                            }
                        }
                        // Also include any sizes sold that were not in product_sizes
                        for (Map.Entry<String, Integer> entry : sizeSoldMap.entrySet()) {
                            if (!seenSizes.contains(entry.getKey())) {
                                if (!firstSz) sizesSb.append(",");
                                sizesSb.append(String.format(Locale.US,
                                    "{\"size\":\"%s\",\"currentStock\":0,\"sold\":%d,\"revenue\":%.2f}",
                                    escapeJson(entry.getKey()), entry.getValue(), sizeRevMap.getOrDefault(entry.getKey(), 0.0)));
                                firstSz = false;
                            }
                        }
                        sizesSb.append("]");

                        Map<String, Object> map = new HashMap<>();
                        map.put("id", pId);
                        map.put("name", escapeJson(pName));
                        map.put("category", escapeJson(cat));
                        map.put("price", price);
                        map.put("currentStock", curStock);
                        map.put("initialStock", initStock > 0 ? initStock : (curStock + pSold));
                        map.put("status", status != null ? status : "IN_STOCK");
                        map.put("profitMargin", pMargin);
                        map.put("costPrice", cPrice);
                        map.put("periodSold", pSold);
                        map.put("periodRevenue", pRev);
                        map.put("estProfit", estProfit);
                        map.put("sizesJson", sizesSb.toString());
                        prodList.add(map);
                    }
                }
            }

            // Build full JSON response
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append(String.format(Locale.US,
                "\"success\":true,\"filterLabel\":\"%s\",\"fromDate\":\"%s\",\"toDate\":\"%s\",\"isOverall\":%b,",
                escapeJson(filterLabel),
                fromSqlDate != null ? fromSqlDate.toString() : "",
                toSqlDate != null ? toSqlDate.toString() : "",
                !hasFilter
            ));
            sb.append(String.format(Locale.US,
                "\"summary\":{\"totalProducts\":%d,\"totalInventory\":%d,\"totalSold\":%d,\"totalRevenue\":%.2f,\"totalEstProfit\":%.2f},",
                prodList.size(), totalInventory, totalSold, totalRevenue, totalEstProfit
            ));
            sb.append("\"products\":[");
            boolean firstProd = true;
            for (Map<String, Object> p : prodList) {
                if (!firstProd) sb.append(",");
                sb.append(String.format(Locale.US,
                    "{\"id\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"price\":%.2f,\"currentStock\":%d,\"initialStock\":%d,\"status\":\"%s\",\"profitMargin\":%.2f,\"costPrice\":%.2f,\"periodSold\":%d,\"periodRevenue\":%.2f,\"estProfit\":%.2f,\"sizes\":%s}",
                    p.get("id"), p.get("name"), p.get("category"), (Double)p.get("price"),
                    (Integer)p.get("currentStock"), (Integer)p.get("initialStock"), p.get("status"),
                    (Double)p.get("profitMargin"), (Double)p.get("costPrice"), (Integer)p.get("periodSold"),
                    (Double)p.get("periodRevenue"), (Double)p.get("estProfit"), (String)p.get("sizesJson")
                ));
                firstProd = false;
            }
            sb.append("]}");
            return sb.toString();

        } catch (Exception e) {
            System.err.println("Postgres getProductReportJson error: " + e.getMessage());
            return "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}";
        }
    }

    // 21. Fetch Stock Additions / Inward Replenishment Records (Date-wise or Overall)
    public static String getStockAdditionsJson(String fromDateStr, String toDateStr, String productId) {
        initSchema();
        java.sql.Date fromSqlDate = null;
        java.sql.Date toSqlDate = null;
        if (fromDateStr != null && !fromDateStr.trim().isEmpty() && !"all".equalsIgnoreCase(fromDateStr.trim())) {
            try { fromSqlDate = java.sql.Date.valueOf(fromDateStr.trim()); } catch (Exception ignored) {}
        }
        if (toDateStr != null && !toDateStr.trim().isEmpty() && !"all".equalsIgnoreCase(toDateStr.trim())) {
            try { toSqlDate = java.sql.Date.valueOf(toDateStr.trim()); } catch (Exception ignored) {}
        }

        StringBuilder sql = new StringBuilder("SELECT psa.id, psa.product_id, psa.product_name, psa.addition_date, psa.quantity, psa.size_breakdown, psa.stock_before, psa.stock_after, psa.cost_price, psa.supplier, psa.note, psa.created_at, p.category, p.price FROM product_stock_additions psa LEFT JOIN products p ON p.id = psa.product_id WHERE 1=1 ");

        if (productId != null && !productId.trim().isEmpty() && !"all".equalsIgnoreCase(productId.trim())) {
            sql.append(" AND (LOWER(TRIM(psa.product_id)) = LOWER(TRIM(?)) OR LOWER(TRIM(psa.product_name)) = LOWER(TRIM(?))) ");
        }
        if (fromSqlDate != null) {
            sql.append(" AND psa.addition_date >= ? ");
        }
        if (toSqlDate != null) {
            sql.append(" AND psa.addition_date <= ? ");
        }
        sql.append(" ORDER BY psa.addition_date DESC, psa.id DESC");

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString())) {
            int pIdx = 1;
            if (productId != null && !productId.trim().isEmpty() && !"all".equalsIgnoreCase(productId.trim())) {
                pstmt.setString(pIdx++, productId.trim());
                pstmt.setString(pIdx++, productId.trim());
            }
            if (fromSqlDate != null) pstmt.setDate(pIdx++, fromSqlDate);
            if (toSqlDate != null) pstmt.setDate(pIdx++, toSqlDate);

            StringBuilder sb = new StringBuilder("[");
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) sb.append(",");
                    Timestamp ts = rs.getTimestamp("created_at");
                    String timeStr = ts != null ? new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a").format(ts) : rs.getDate("addition_date").toString();
                    sb.append(String.format(Locale.US, """
                    {"id":%d,"productId":"%s","productName":"%s","category":"%s","price":%.2f,"additionDate":"%s","quantity":%d,"sizeBreakdown":"%s","stockBefore":%d,"stockAfter":%d,"supplier":"%s","note":"%s","time":"%s"}
                    """,
                    rs.getInt("id"),
                    escapeJson(rs.getString("product_id")),
                    escapeJson(rs.getString("product_name")),
                    escapeJson(rs.getString("category") != null ? rs.getString("category") : "General"),
                    rs.getDouble("price"),
                    rs.getDate("addition_date").toString(),
                    rs.getInt("quantity"),
                    escapeJson(rs.getString("size_breakdown")),
                    rs.getInt("stock_before"),
                    rs.getInt("stock_after"),
                    escapeJson(rs.getString("supplier")),
                    escapeJson(rs.getString("note")),
                    timeStr));
                    first = false;
                }
            }
            sb.append("]");
            return sb.toString();
        } catch (Exception e) {
            System.err.println("Postgres getStockAdditionsJson error: " + e.getMessage());
            return "[]";
        }
    }

    // Fetch live metadata and actual table row counts from product_market_db
    public static String getTablesJson() {
        initSchema();
        int prodCount = 0, catCount = 0, ordCount = 0, txnCount = 0, lsCount = 0, mhCount = 0, pshCount = 0, psaCount = 0, psCount = 0;
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM products")) { if (rs.next()) prodCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM categories")) { if (rs.next()) catCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM orders")) { if (rs.next()) ordCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM transactions")) { if (rs.next()) txnCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM product_sizes")) { if (rs.next()) psCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM product_sales_history")) { if (rs.next()) pshCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM product_stock_additions")) { if (rs.next()) psaCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM products WHERE stock < 20")) { if (rs.next()) lsCount = rs.getInt(1); }
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM products WHERE is_trending = true OR is_newly_listed = true OR is_declining = true")) { if (rs.next()) mhCount = rs.getInt(1); }
        } catch (Exception e) {
            System.err.println("Postgres getTablesJson error: " + e.getMessage());
        }

        return String.format(Locale.US, """
        [
            { "name": "products", "rowCount": %d, "description": "Product stock catalog, prices, and velocities", "columns": ["id", "name", "category", "price", "stock", "today_sold", "revenue", "status", "trend_rate"] },
            { "name": "dashboard_metrics", "rowCount": %d, "description": "Aggregated daily KPI metrics", "columns": ["id", "total_products", "total_inventory", "today_sales", "today_orders", "today_profit"] },
            { "name": "categories", "rowCount": %d, "description": "Product category market share breakdown", "columns": ["id", "name", "share_percentage", "revenue", "trend_rate", "color"] },
            { "name": "sales_performance", "rowCount": 7, "description": "Dual-curve sales timeseries points", "columns": ["id", "period", "point_label", "sales_volume", "orders_volume"] },
            { "name": "orders", "rowCount": %d, "description": "Customer order dispatches and status", "columns": ["id", "customer_name", "items_summary", "total_amount", "fulfillment_status", "delivery_address"] },
            { "name": "transactions", "rowCount": %d, "description": "Real-time payment logs and gateway transactions", "columns": ["id", "customer_name", "purchased_items", "amount", "payment_method", "payment_status"] },
            { "name": "market_highlights", "rowCount": %d, "description": "Trending, newly listed, and declining market highlights", "columns": ["id", "section_type", "product_name", "change_value", "badge_label"] },
            { "name": "low_stock_alerts", "rowCount": %d, "description": "Buffer stock shortages and critical unit alerts", "columns": ["id", "product_name", "remaining_units", "threshold", "alert_level"] },
            { "name": "product_sizes", "rowCount": %d, "description": "Product size variant inventory breakdown", "columns": ["id", "product_id", "size_name", "stock", "sold"] },
            { "name": "product_sales_history", "rowCount": %d, "description": "Date-wise sales audit logs and transactions", "columns": ["id", "product_id", "sale_date", "size_name", "quantity", "total_amount"] },
            { "name": "product_stock_additions", "rowCount": %d, "description": "Inward replenishment and restock register", "columns": ["id", "product_id", "addition_date", "quantity", "supplier"] },
            { "name": "system_settings", "rowCount": 6, "description": "Platform rules, thresholds, and admin configurations", "columns": ["id", "setting_key", "setting_value", "description"] }
        ]
        """, prodCount, prodCount > 0 ? 1 : 0, catCount, ordCount, txnCount, mhCount, lsCount, psCount, pshCount, psaCount);
    }

    public static String getSystemSetting(String key) {
        if (key == null || key.isBlank()) return null;
        String sql = "SELECT setting_value FROM system_settings WHERE setting_key = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
            }
        } catch (Exception e) {
            System.err.println("Postgres getSystemSetting error: " + e.getMessage());
        }
        return null;
    }

    public static void upsertSystemSetting(String key, String value, String description) throws SQLException {
        String ensureTable = """
            CREATE TABLE IF NOT EXISTS system_settings (
                id SERIAL PRIMARY KEY,
                setting_key VARCHAR(100) UNIQUE NOT NULL,
                setting_value TEXT NOT NULL,
                description VARCHAR(255)
            )
        """;
        String upsertSql = """
            INSERT INTO system_settings (setting_key, setting_value, description)
            VALUES (?, ?, ?)
            ON CONFLICT (setting_key) DO UPDATE
            SET setting_value = EXCLUDED.setting_value,
                description = EXCLUDED.description
        """;
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(ensureTable);
            try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
                ps.setString(1, key);
                ps.setString(2, value);
                ps.setString(3, description);
                ps.executeUpdate();
            }
        }
    }
}
