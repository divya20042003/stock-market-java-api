package com.productmarket.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.productmarket.auth.AdminAuth;
import com.productmarket.service.PostgresDatabaseService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Direct Standalone HTTP Server running on Java's built-in HttpServer.
 * Connects directly to PostgreSQL product_market_db via JDBC!
 */
public class DirectApiServer {

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String responseJson) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        byte[] bytes = responseJson.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private static void registerProtected(HttpServer server, String path, HttpHandler handler) {
        server.createContext(path, exchange -> {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            String user = AdminAuth.verifyAuthorizationHeader(exchange.getRequestHeaders().getFirst("Authorization"));
            if (user == null) {
                sendJsonResponse(exchange, 401, "{\"error\":\"Unauthorized\"}");
                return;
            }
            handler.handle(exchange);
        });
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        PostgresDatabaseService.initSchema();

        // 1. Live Metrics Endpoint (from PostgreSQL dashboard_metrics)
        registerProtected(server, "/api/dashboard/metrics", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getMetricsJson());
        });

        // 2. Sales Performance Endpoint (from PostgreSQL sales_performance)
        registerProtected(server, "/api/dashboard/sales-performance", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getSalesPerformanceJson());
        });

        // 3. Top Products Endpoint (from PostgreSQL products)
        registerProtected(server, "/api/dashboard/top-products", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getTopProductsJson());
        });

        // 4. Category Performance (from PostgreSQL categories)
        registerProtected(server, "/api/dashboard/category-performance", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getCategoriesJson());
        });

        // 4b. Live Categories Endpoint (GET all, POST new, DELETE by id/name)
        registerProtected(server, "/api/categories", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String rawQuery = exchange.getRequestURI().getRawQuery();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 204, "");
                return;
            }

            if ("DELETE".equalsIgnoreCase(method)) {
                String targetToDelete = null;
                if (rawQuery != null && !rawQuery.isEmpty()) {
                    for (String param : rawQuery.split("&")) {
                        int eq = param.indexOf('=');
                        if (eq > 0) {
                            String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                            String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                            if ("id".equalsIgnoreCase(key) || "name".equalsIgnoreCase(key) || "category".equalsIgnoreCase(key)) {
                                targetToDelete = val;
                                break;
                            }
                        }
                    }
                }
                if (targetToDelete == null && path.length() > "/api/categories/".length()) {
                    targetToDelete = java.net.URLDecoder.decode(path.substring("/api/categories/".length()), StandardCharsets.UTF_8);
                }
                if (targetToDelete == null) {
                    try (InputStream is = exchange.getRequestBody()) {
                        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8).trim();
                        if (!body.isEmpty() && body.startsWith("{")) {
                            targetToDelete = extractJsonString(body, "id", "");
                            if (targetToDelete.isEmpty()) {
                                targetToDelete = extractJsonString(body, "name", "");
                            }
                            if (targetToDelete.isEmpty()) {
                                targetToDelete = extractJsonString(body, "category", "");
                            }
                        }
                    } catch (Exception ignored) {}
                }
                if (targetToDelete != null && !targetToDelete.trim().isEmpty()) {
                    boolean ok = PostgresDatabaseService.deleteCategory(targetToDelete.trim());
                    sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Category deleted successfully\", \"deleted\": \"" + targetToDelete.trim() + "\"}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Missing category id or name\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                try (InputStream is = exchange.getRequestBody()) {
                    String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    if (path.endsWith("/delete")) {
                        String targetToDelete = extractJsonString(body, "id", "");
                        if (targetToDelete.isEmpty()) {
                            targetToDelete = extractJsonString(body, "name", "");
                        }
                        if (targetToDelete.isEmpty()) {
                            targetToDelete = extractJsonString(body, "category", "");
                        }
                        if (!targetToDelete.trim().isEmpty()) {
                            PostgresDatabaseService.deleteCategory(targetToDelete.trim());
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Category deleted successfully\", \"deleted\": \"" + targetToDelete.trim() + "\"}");
                            return;
                        }
                    } else {
                        String name = extractJsonString(body, "name", "").trim();
                        if (name.isEmpty()) {
                            name = extractJsonString(body, "category", "").trim();
                        }
                        if (name.isEmpty()) {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Category name cannot be empty\"}");
                            return;
                        }
                        String color = extractJsonString(body, "color", "");
                        if (color.isEmpty()) {
                            color = extractJsonString(body, "color_hex", "#3B82F6");
                        }
                        int percentage = extractJsonInt(body, "percentage", 10);
                        String revenue = extractJsonString(body, "revenue", "₹ 0.50L");
                        double trendRate = extractJsonDouble(body, "trendRate", 5.0);

                        PostgresDatabaseService.addCategory(name, color, percentage, revenue, trendRate);
                        sendJsonResponse(exchange, 201, "{\"status\": \"success\", \"message\": \"Category created successfully\"}");
                        return;
                    }
                } catch (Exception err) {
                    System.err.println("API categories error: " + err.getMessage());
                }
                sendJsonResponse(exchange, 200, "{\"status\": \"success\"}");
            } else {
                sendJsonResponse(exchange, 200, PostgresDatabaseService.getCategoriesJson());
            }
        });

        // 5. Newly Listed (from PostgreSQL products)
        registerProtected(server, "/api/dashboard/newly-listed", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getNewlyListedJson());
        });

        // 6. Recent Products (from PostgreSQL products)
        registerProtected(server, "/api/dashboard/recent-products", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getProductsJson());
        });

        // 7. Market Movement (from PostgreSQL products)
        registerProtected(server, "/api/dashboard/market-movement", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getMarketMovementJson());
        });

        // 8. Low Stock (from PostgreSQL low_stock_alerts)
        registerProtected(server, "/api/dashboard/low-stock", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getLowStockJson());
        });

        // 9. Market Highlights (from PostgreSQL market_highlights)
        registerProtected(server, "/api/dashboard/market-highlights", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getMarketHighlightsJson());
        });

        // 10. Live Products Endpoint (GET all, POST new, DELETE by id)
        registerProtected(server, "/api/products", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String query = exchange.getRequestURI().getQuery();

            if ("DELETE".equalsIgnoreCase(method)) {
                String idToDelete = null;
                if (query != null && query.contains("id=")) {
                    for (String param : query.split("&")) {
                        if (param.startsWith("id=")) {
                            idToDelete = param.substring(3);
                            break;
                        }
                    }
                }
                if (idToDelete == null && path.length() > "/api/products/".length()) {
                    idToDelete = path.substring("/api/products/".length());
                }
                if (idToDelete != null) {
                    boolean ok = PostgresDatabaseService.deleteProduct(idToDelete);
                    sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Product deleted successfully\", \"deletedId\": \"" + idToDelete + "\"}");
                } else {
                    sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Missing product id\"}");
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                try (InputStream is = exchange.getRequestBody()) {
                    String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    if (path.endsWith("/sizes/delete")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        String size = extractJsonString(body, "size", "");
                        int sizeId = extractJsonInt(body, "sizeId", 0);
                        if (sizeId == 0) sizeId = extractJsonInt(body, "id", 0);
                        boolean ok = PostgresDatabaseService.deleteSizeFromProduct(prodId, size, sizeId);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Size variant deleted successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to delete size variant\"}");
                        }
                        return;
                    } else if (path.equals("/api/products/delete") || (path.endsWith("/delete") && !path.contains("/sizes/"))) {
                        String idToDelete = extractJsonString(body, "id", "");
                        if (!idToDelete.isEmpty()) {
                            PostgresDatabaseService.deleteProduct(idToDelete);
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Product deleted successfully\", \"deletedId\": \"" + idToDelete + "\"}");
                            return;
                        }
                    } else if (path.endsWith("/sale")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        int qty = extractJsonInt(body, "quantity", 1);
                        String size = extractJsonString(body, "size", "");
                        String saleDate = extractJsonString(body, "saleDate", "");
                        System.out.println("API /sale received: prodId=" + prodId + ", qty=" + qty + ", size=" + size + ", saleDate=" + saleDate + ", rawBody=" + body);
                        boolean ok = PostgresDatabaseService.recordSale(prodId, qty, size, saleDate);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Sale recorded and stock deducted successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Insufficient stock or product not found\"}");
                        }
                        return;
                    } else if (path.endsWith("/size-stock")) {
                        String prodId = extractJsonString(body, "productId", "");
                        String size = extractJsonString(body, "size", "");
                        int newStock = extractJsonInt(body, "stock", 0);
                        boolean ok = PostgresDatabaseService.updateSizeStock(prodId, size, newStock);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Size stock updated successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to update size stock\"}");
                        }
                        return;
                    } else if (path.endsWith("/sizes/add")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        String size = extractJsonString(body, "size", "");
                        int initStock = extractJsonInt(body, "stock", 0);
                        boolean ok = PostgresDatabaseService.addSizeToProduct(prodId, size, initStock);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Size variant added successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to add size variant\"}");
                        }
                        return;
                    } else if (path.endsWith("/stock")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        String pName = extractJsonString(body, "productName", "");
                        if (pName.isEmpty()) pName = extractJsonString(body, "name", "");
                        int qty = extractJsonInt(body, "quantity", 50);
                        String sizeBreakdown = extractJsonString(body, "sizeBreakdown", "");
                        if (sizeBreakdown.isEmpty()) sizeBreakdown = extractJsonString(body, "size", "All Sizes");
                        String additionDate = extractJsonString(body, "additionDate", "");
                        if (additionDate.isEmpty()) additionDate = extractJsonString(body, "date", "");
                        String supplier = extractJsonString(body, "supplier", "Main Warehouse / Factory");
                        String note = extractJsonString(body, "note", "Stock Replenishment");

                        boolean ok = PostgresDatabaseService.recordStockAddition(prodId, pName, qty, sizeBreakdown, additionDate, supplier, note);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Stock addition recorded successfully as a separate record\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to add stock\"}");
                        }
                        return;
                    } else if (path.endsWith("/price")) {
                        String pName = extractJsonString(body, "productName", "Smart Watch X1");
                        double pr = extractJsonDouble(body, "newPrice", 1999.0);
                        PostgresDatabaseService.updatePrice(pName, pr);
                    } else if (path.endsWith("/category")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        String pName = extractJsonString(body, "productName", "");
                        if (pName.isEmpty()) pName = extractJsonString(body, "name", "");
                        String newCat = extractJsonString(body, "category", "");
                        boolean ok = PostgresDatabaseService.updateProductCategory(prodId, pName, newCat);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Category updated successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to update category\"}");
                        }
                        return;
                    } else if (path.endsWith("/profit-margin") || path.endsWith("/est-amount")) {
                        String prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        double profitMargin = extractJsonDouble(body, "profitMargin", 0.0);
                        double estProfitAmount = extractJsonDouble(body, "estProfitAmount", 0.0);
                        double costPrice = extractJsonDouble(body, "costPrice", 0.0);
                        boolean ok = PostgresDatabaseService.updateProductProfitMargin(prodId, profitMargin, estProfitAmount, costPrice);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Estimated profit margin updated successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to update estimated profit margin\"}");
                        }
                        return;
                    } else {
                        String name = extractJsonString(body, "name", "New Product");
                        String category = extractJsonString(body, "category", "Electronics");
                        double price = extractJsonDouble(body, "price", 999.0);
                        int stock = extractJsonInt(body, "stock", 50);
                        String sizeBreakdown = extractJsonString(body, "sizeBreakdown", "");
                        if (sizeBreakdown.isEmpty()) {
                            sizeBreakdown = extractJsonString(body, "sizes", "");
                        }
                        Map<String, Integer> sizeMap = new LinkedHashMap<>();
                        if (!sizeBreakdown.isEmpty()) {
                            String[] parts = sizeBreakdown.split(",");
                            for (String part : parts) {
                                String[] kv = part.split(":");
                                if (kv.length == 2) {
                                    String s = kv[0].trim();
                                    try {
                                        int q = Integer.parseInt(kv[1].trim());
                                        if (!s.isEmpty() && q >= 0) {
                                            sizeMap.put(s, q);
                                        }
                                    } catch (Exception ignored) {}
                                }
                            }
                        }
                        if (!sizeMap.isEmpty()) {
                            PostgresDatabaseService.addProduct(name, category, price, stock, sizeMap);
                        } else {
                            PostgresDatabaseService.addProduct(name, category, price, stock);
                        }
                    }
                } catch (Exception err) {
                    System.err.println("API error: " + err.getMessage());
                }
                sendJsonResponse(exchange, 201, "{\"status\": \"success\", \"message\": \"Database updated successfully\"}");
            } else {
                String rawQuery = exchange.getRequestURI().getRawQuery();
                String dateFilter = null;
                if (rawQuery != null && !rawQuery.isEmpty()) {
                    for (String param : rawQuery.split("&")) {
                        int eq = param.indexOf('=');
                        if (eq > 0) {
                            String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                            String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                            if ("date".equalsIgnoreCase(key) || "saleDate".equalsIgnoreCase(key)) {
                                dateFilter = val;
                                break;
                            }
                        }
                    }
                }
                sendJsonResponse(exchange, 200, PostgresDatabaseService.getProductsJson(dateFilter));
            }
        });

        // 10b. Product Sales & Stock History Endpoint
        registerProtected(server, "/api/products/history", exchange -> {
            String method = exchange.getRequestMethod();
            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String prodId = "";
            String dateFilter = "";
            if (rawQuery != null && !rawQuery.isEmpty()) {
                for (String param : rawQuery.split("&")) {
                    int eq = param.indexOf('=');
                    if (eq > 0) {
                        String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                        String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                        if ("productId".equalsIgnoreCase(key) || "id".equalsIgnoreCase(key)) {
                            prodId = val;
                        } else if ("date".equalsIgnoreCase(key) || "saleDate".equalsIgnoreCase(key)) {
                            dateFilter = val;
                        }
                    }
                }
            }
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getProductSalesHistoryJson(prodId, dateFilter));
        });

        // 11. Live Orders Endpoint (from PostgreSQL orders table)
        registerProtected(server, "/api/orders", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            if ("DELETE".equalsIgnoreCase(method)) {
                String rawQuery = exchange.getRequestURI().getRawQuery();
                // Check if deleting a payment receipt
                if (path.contains("/payment") || (rawQuery != null && (rawQuery.contains("paymentId=") || rawQuery.contains("payment_id=")))) {
                    int paymentId = -1;
                    boolean restock = false;
                    if (rawQuery != null) {
                        for (String param : rawQuery.split("&")) {
                            if (param.startsWith("id=") || param.startsWith("paymentId=") || param.startsWith("payment_id=")) {
                                try {
                                    paymentId = Integer.parseInt(param.substring(param.indexOf("=") + 1));
                                } catch (Exception ignored) {}
                            } else if (param.startsWith("restock=")) {
                                restock = "true".equalsIgnoreCase(param.substring(8));
                            }
                        }
                    }
                    if (paymentId > 0) {
                        boolean ok = PostgresDatabaseService.deleteOrderPayment(paymentId, restock);
                        sendJsonResponse(exchange, 200, "{\"status\": \"" + (ok ? "success" : "not_found") + "\", \"message\": \"Payment installment deleted\"}");
                        return;
                    }
                }

                String orderId = null;
                boolean restock = false;
                if (rawQuery != null) {
                    for (String param : rawQuery.split("&")) {
                        if (param.startsWith("id=")) {
                            orderId = param.substring(3);
                        } else if (param.startsWith("restock=")) {
                            restock = "true".equalsIgnoreCase(param.substring(8));
                        }
                    }
                }
                if (orderId != null && !orderId.trim().isEmpty()) {
                    boolean ok = PostgresDatabaseService.deleteOrder(orderId, restock);
                    sendJsonResponse(exchange, 200, "{\"status\": \"" + (ok ? "success" : "not_found") + "\"}");
                } else {
                    boolean ok = PostgresDatabaseService.deleteAllOrders();
                    sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"All orders deleted\"}");
                }
                return;
            }
            if ("POST".equalsIgnoreCase(method)) {
                try (InputStream is = exchange.getRequestBody()) {
                    String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    if (path.endsWith("/payment/delete") || path.endsWith("/delete-payment")) {
                        int paymentId = extractJsonInt(body, "paymentId", -1);
                        if (paymentId <= 0) paymentId = extractJsonInt(body, "id", -1);
                        boolean restock = body.contains("\"restock\":true") || body.contains("\"restock\": true");
                        boolean ok = PostgresDatabaseService.deleteOrderPayment(paymentId, restock);
                        sendJsonResponse(exchange, 200, "{\"status\": \"" + (ok ? "success" : "not_found") + "\"}");
                        return;
                    }

                    if (path.endsWith("/update")) {
                        String orderId = extractJsonString(body, "orderId", "");
                        if (orderId.isEmpty()) orderId = extractJsonString(body, "id", "");
                        String custName = extractJsonString(body, "customerName", "");
                        if (custName.isEmpty()) custName = extractJsonString(body, "customer", "");
                        String items = extractJsonString(body, "items", "");
                        if (items.isEmpty()) items = extractJsonString(body, "itemsSummary", "");
                        double total = extractJsonDouble(body, "total", 0.0);
                        if (total <= 0) total = extractJsonDouble(body, "totalAmount", 0.0);
                        double paid = extractJsonDouble(body, "paidAmount", -1.0);
                        if (paid < 0) paid = extractJsonDouble(body, "paid", -1.0);
                        double balance = extractJsonDouble(body, "balanceAmount", -1.0);
                        if (balance < 0) balance = extractJsonDouble(body, "balance", -1.0);
                        String payStatus = extractJsonString(body, "paymentStatus", "");
                        String status = extractJsonString(body, "status", "");
                        if (status.isEmpty()) status = extractJsonString(body, "fulfillmentStatus", "");
                        String addr = extractJsonString(body, "address", "");
                        if (addr.isEmpty()) addr = extractJsonString(body, "deliveryAddress", "");
                        String billingType = extractJsonString(body, "billingType", "");
                        if (billingType.isEmpty()) billingType = extractJsonString(body, "billType", "");
                        String paymentMethod = extractJsonString(body, "paymentMethod", "");
                        if (paymentMethod.isEmpty()) paymentMethod = extractJsonString(body, "method", "");
                        String paymentNote = extractJsonString(body, "paymentNote", "");
                        if (paymentNote.isEmpty()) paymentNote = extractJsonString(body, "note", "");

                        boolean ok = PostgresDatabaseService.updateOrder(orderId, custName, items, total, paid >= 0 ? paid : 0.0, balance, payStatus, status, addr, billingType, paymentMethod, paymentNote);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Order updated successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to update order\"}");
                        }
                        return;
                    }

                    if (path.endsWith("/payment") || path.endsWith("/payment-installment")) {
                        String orderId = extractJsonString(body, "orderId", "");
                        if (orderId.isEmpty()) orderId = extractJsonString(body, "id", "");
                        String custName = extractJsonString(body, "customerName", "");
                        if (custName.isEmpty()) custName = extractJsonString(body, "customer", "");
                        String paymentDate = extractJsonString(body, "paymentDate", "");
                        if (paymentDate.isEmpty()) paymentDate = extractJsonString(body, "date", "");
                        double amount = extractJsonDouble(body, "amount", 0.0);
                        if (amount <= 0) amount = extractJsonDouble(body, "paidAmount", 0.0);
                        String paymentMethod = extractJsonString(body, "paymentMethod", "Cash");
                        if (paymentMethod.isEmpty()) paymentMethod = extractJsonString(body, "method", "Cash");
                        String note = extractJsonString(body, "note", "");

                        boolean ok = PostgresDatabaseService.addOrderPayment(orderId, custName, paymentDate, amount, paymentMethod, note);
                        if (ok) {
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"Payment installment recorded successfully\"}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Failed to record payment installment\"}");
                        }
                        return;
                    }

                    String prodId = "";
                    String custName = "Customer";
                    int qty = 1;
                    String size = "";
                    String addr = "Chennai, TN";
                    String status = "Processing";
                    double paidAmount = -1.0;
                    String billingType = "With Bill";
                    String paymentMethod = "Cash";
                    String paymentNote = "";
                    double unitPrice = -1.0;
                    double gstRate = 0.0;
                    double totalAmount = -1.0;

                    try {
                        JsonNode root = JSON_MAPPER.readTree(body);
                        if (root != null && root.isObject()) {
                            prodId = root.path("productId").asText("");
                            if (prodId.isEmpty()) prodId = root.path("id").asText("");
                            custName = root.path("customerName").asText("");
                            if (custName.isEmpty()) custName = root.path("customer").asText("Customer");
                            qty = root.has("quantity") ? root.path("quantity").asInt(1) : 1;
                            size = root.path("size").asText("");
                            if ((size.isEmpty() || !size.contains(":")) && root.has("sizes") && root.get("sizes").isArray()) {
                                StringBuilder sb = new StringBuilder();
                                int parsedTotalQty = 0;
                                for (JsonNode sNode : root.get("sizes")) {
                                    String sName = sNode.path("size").asText("").trim();
                                    int sQty = sNode.path("quantity").asInt(0);
                                    if (!sName.isEmpty() && sQty > 0) {
                                        if (sb.length() > 0) sb.append(", ");
                                        sb.append(sName).append(": ").append(sQty);
                                        parsedTotalQty += sQty;
                                    }
                                }
                                if (sb.length() > 0) {
                                    size = sb.toString();
                                    if (parsedTotalQty > 0) qty = parsedTotalQty;
                                }
                            }
                            addr = root.path("address").asText("Chennai, TN");
                            if (addr.isEmpty()) addr = "Chennai, TN";
                            status = root.path("status").asText("Processing");
                            if (status.isEmpty()) status = "Processing";
                            if (root.has("paidAmount") && !root.get("paidAmount").isNull()) {
                                paidAmount = root.get("paidAmount").asDouble(-1.0);
                            } else if (root.has("paid") && !root.get("paid").isNull()) {
                                paidAmount = root.get("paid").asDouble(-1.0);
                            }
                            billingType = root.path("billingType").asText("");
                            if (billingType.isEmpty()) billingType = root.path("billType").asText("With Bill");
                            if (billingType.isEmpty()) billingType = "With Bill";
                            paymentMethod = root.path("paymentMethod").asText("");
                            if (paymentMethod.isEmpty()) paymentMethod = root.path("method").asText("Cash");
                            if (paymentMethod.isEmpty()) paymentMethod = "Cash";
                            paymentNote = root.path("paymentNote").asText("");
                            if (paymentNote.isEmpty()) paymentNote = root.path("note").asText("");
                            if (root.has("unitPrice") && !root.get("unitPrice").isNull()) {
                                unitPrice = root.get("unitPrice").asDouble(-1.0);
                            } else if (root.has("price") && !root.get("price").isNull()) {
                                unitPrice = root.get("price").asDouble(-1.0);
                            }
                            if (root.has("gstRate") && !root.get("gstRate").isNull()) {
                                gstRate = root.get("gstRate").asDouble(0.0);
                            } else if (root.has("gstPercent") && !root.get("gstPercent").isNull()) {
                                gstRate = root.get("gstPercent").asDouble(0.0);
                            }
                            if (root.has("totalAmount") && !root.get("totalAmount").isNull()) {
                                totalAmount = root.get("totalAmount").asDouble(-1.0);
                            } else if (root.has("total") && !root.get("total").isNull()) {
                                totalAmount = root.get("total").asDouble(-1.0);
                            } else if (root.has("subtotal") && !root.get("subtotal").isNull()) {
                                totalAmount = root.get("subtotal").asDouble(-1.0);
                            }
                        }
                    } catch (Exception jsonEx) {
                        prodId = extractJsonString(body, "productId", "");
                        if (prodId.isEmpty()) prodId = extractJsonString(body, "id", "");
                        custName = extractJsonString(body, "customerName", "Customer");
                        qty = extractJsonInt(body, "quantity", 1);
                        size = extractJsonString(body, "size", "");
                        addr = extractJsonString(body, "address", "Chennai, TN");
                        status = extractJsonString(body, "status", "Processing");
                        paidAmount = extractJsonDouble(body, "paidAmount", -1.0);
                        billingType = extractJsonString(body, "billingType", "With Bill");
                        paymentMethod = extractJsonString(body, "paymentMethod", "Cash");
                        paymentNote = extractJsonString(body, "paymentNote", "");
                        unitPrice = extractJsonDouble(body, "unitPrice", -1.0);
                        gstRate = extractJsonDouble(body, "gstRate", 0.0);
                        totalAmount = extractJsonDouble(body, "totalAmount", -1.0);
                    }

                    boolean ok = PostgresDatabaseService.createCustomerOrder(prodId, custName, qty, size, addr, status, paidAmount, billingType, paymentMethod, paymentNote, unitPrice, gstRate, totalAmount);
                    if (ok) {
                        sendJsonResponse(exchange, 201, "{\"status\": \"success\", \"message\": \"Order created successfully\"}");
                    } else {
                        String errMsg = PostgresDatabaseService.getLastError();
                        if (errMsg == null || errMsg.isBlank()) {
                            errMsg = "Failed to create order or insufficient stock";
                        }
                        String errJson = JSON_MAPPER.writeValueAsString(Map.of("status", "error", "message", errMsg));
                        sendJsonResponse(exchange, 400, errJson);
                    }
                    return;
                } catch (Exception e) {
                    System.err.println("POST /api/orders error: " + e.getMessage());
                }
            }

            // GET handling: Check if customer ledger is requested
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String targetCustomer = null;
            if (rawQuery != null && !rawQuery.isEmpty()) {
                for (String param : rawQuery.split("&")) {
                    int eq = param.indexOf('=');
                    if (eq > 0) {
                        String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                        String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                        if ("customer".equalsIgnoreCase(key) || "customerName".equalsIgnoreCase(key) || "name".equalsIgnoreCase(key)) {
                            targetCustomer = val;
                            break;
                        }
                    }
                }
            }
            if (path.endsWith("/customer") && targetCustomer != null) {
                sendJsonResponse(exchange, 200, PostgresDatabaseService.getCustomerHistoryJson(targetCustomer));
                return;
            } else if (targetCustomer != null) {
                sendJsonResponse(exchange, 200, PostgresDatabaseService.getCustomerHistoryJson(targetCustomer));
                return;
            }

            sendJsonResponse(exchange, 200, PostgresDatabaseService.getOrdersJson());
        });

        // 12. Live Transactions Endpoint (from PostgreSQL transactions table)
        registerProtected(server, "/api/sales/transactions", exchange -> {
            String method = exchange.getRequestMethod();
            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            if ("DELETE".equalsIgnoreCase(method)) {
                String rawQuery = exchange.getRequestURI().getRawQuery();
                String txnId = null;
                boolean restoreStock = true;
                if (rawQuery != null && !rawQuery.isEmpty()) {
                    for (String param : rawQuery.split("&")) {
                        if (param.startsWith("id=")) {
                            txnId = java.net.URLDecoder.decode(param.substring(3), StandardCharsets.UTF_8);
                        } else if (param.startsWith("restoreStock=")) {
                            restoreStock = !"false".equalsIgnoreCase(param.substring(13));
                        }
                    }
                }
                if (txnId != null && !txnId.trim().isEmpty()) {
                    if ("all".equalsIgnoreCase(txnId)) {
                        boolean ok = PostgresDatabaseService.deleteAllTransactions();
                        sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"All transactions deleted\"}");
                    } else {
                        boolean ok = PostgresDatabaseService.deleteTransaction(txnId, restoreStock);
                        sendJsonResponse(exchange, 200, "{\"status\": \"" + (ok ? "success" : "not_found") + "\"}");
                    }
                } else {
                    sendJsonResponse(exchange, 400, "{\"status\": \"error\", \"message\": \"Transaction id required\"}");
                }
                return;
            }
            if ("POST".equalsIgnoreCase(method)) {
                try (InputStream is = exchange.getRequestBody()) {
                    String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                    String txnId = extractJsonString(body, "id", "");
                    if (txnId.isEmpty()) txnId = extractJsonString(body, "txnId", "");
                    boolean restoreStock = !body.contains("\"restoreStock\":false") && !body.contains("\"restoreStock\": false");
                    if (!txnId.isEmpty()) {
                        if ("all".equalsIgnoreCase(txnId)) {
                            boolean ok = PostgresDatabaseService.deleteAllTransactions();
                            sendJsonResponse(exchange, 200, "{\"status\": \"success\", \"message\": \"All transactions deleted\"}");
                        } else {
                            boolean ok = PostgresDatabaseService.deleteTransaction(txnId, restoreStock);
                            sendJsonResponse(exchange, 200, "{\"status\": \"" + (ok ? "success" : "not_found") + "\"}");
                        }
                        return;
                    }
                } catch (Exception ignored) {}
            }
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getTransactionsJson());
        });

        // 13. Database Tables Metadata Explorer
        registerProtected(server, "/api/tables", exchange -> {
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getTablesJson());
        });

        // 14. Product Sales & Stock Report Endpoint (/api/reports/products)
        registerProtected(server, "/api/reports/products", exchange -> {
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String fromDate = null;
            String toDate = null;
            if (rawQuery != null && !rawQuery.isEmpty()) {
                for (String param : rawQuery.split("&")) {
                    int eq = param.indexOf('=');
                    if (eq > 0) {
                        String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                        String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                        if ("fromDate".equalsIgnoreCase(key) || "from".equalsIgnoreCase(key) || "startDate".equalsIgnoreCase(key)) {
                            fromDate = val;
                        } else if ("toDate".equalsIgnoreCase(key) || "to".equalsIgnoreCase(key) || "endDate".equalsIgnoreCase(key)) {
                            toDate = val;
                        }
                    }
                }
            }
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getProductReportJson(fromDate, toDate));
        });

        // 15. Stock Additions / Inward Replenishment Records Endpoint (/api/reports/stock-additions & /api/products/stock-additions)
        registerProtected(server, "/api/reports/stock-additions", exchange -> {
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String fromDate = null;
            String toDate = null;
            String productId = null;
            if (rawQuery != null && !rawQuery.isEmpty()) {
                for (String param : rawQuery.split("&")) {
                    int eq = param.indexOf('=');
                    if (eq > 0) {
                        String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                        String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                        if ("fromDate".equalsIgnoreCase(key) || "from".equalsIgnoreCase(key) || "startDate".equalsIgnoreCase(key)) {
                            fromDate = val;
                        } else if ("toDate".equalsIgnoreCase(key) || "to".equalsIgnoreCase(key) || "endDate".equalsIgnoreCase(key)) {
                            toDate = val;
                        } else if ("productId".equalsIgnoreCase(key) || "id".equalsIgnoreCase(key) || "product".equalsIgnoreCase(key)) {
                            productId = val;
                        }
                    }
                }
            }
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getStockAdditionsJson(fromDate, toDate, productId));
        });

        registerProtected(server, "/api/products/stock-additions", exchange -> {
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String fromDate = null;
            String toDate = null;
            String productId = null;
            if (rawQuery != null && !rawQuery.isEmpty()) {
                for (String param : rawQuery.split("&")) {
                    int eq = param.indexOf('=');
                    if (eq > 0) {
                        String key = java.net.URLDecoder.decode(param.substring(0, eq), StandardCharsets.UTF_8);
                        String val = java.net.URLDecoder.decode(param.substring(eq + 1), StandardCharsets.UTF_8);
                        if ("fromDate".equalsIgnoreCase(key) || "from".equalsIgnoreCase(key) || "startDate".equalsIgnoreCase(key)) {
                            fromDate = val;
                        } else if ("toDate".equalsIgnoreCase(key) || "to".equalsIgnoreCase(key) || "endDate".equalsIgnoreCase(key)) {
                            toDate = val;
                        } else if ("productId".equalsIgnoreCase(key) || "id".equalsIgnoreCase(key) || "product".equalsIgnoreCase(key)) {
                            productId = val;
                        }
                    }
                }
            }
            sendJsonResponse(exchange, 200, PostgresDatabaseService.getStockAdditionsJson(fromDate, toDate, productId));
        });

        // 16. Admin Authentication Endpoints
        server.createContext("/api/auth/login", exchange -> {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            String body;
            try (InputStream is = exchange.getRequestBody()) {
                body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
            String username = "";
            String password = "";
            try {
                JsonNode node = JSON_MAPPER.readTree(body);
                if (node != null) {
                    if (node.has("username")) username = node.get("username").asText("");
                    if (node.has("password")) password = node.get("password").asText("");
                }
            } catch (Exception ignored) {}

            String token = AdminAuth.authenticate(username, password);
            if (token == null) {
                sendJsonResponse(exchange, 401, "{\"error\":\"Invalid admin username or password\"}");
                return;
            }
            String safeUser = username.trim().replace("\"", "\\\"");
            sendJsonResponse(exchange, 200, "{\"token\":\"" + token + "\",\"username\":\"" + safeUser + "\"}");
        });

        server.createContext("/api/auth/verify", exchange -> {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 204, "");
                return;
            }
            String user = AdminAuth.verifyAuthorizationHeader(exchange.getRequestHeaders().getFirst("Authorization"));
            if (user == null) {
                sendJsonResponse(exchange, 401, "{\"valid\":false}");
                return;
            }
            sendJsonResponse(exchange, 200, "{\"valid\":true,\"username\":\"" + user.replace("\"", "\\\"") + "\"}");
        });

        registerProtected(server, "/api/auth/change-password", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
                return;
            }
            String user = AdminAuth.verifyAuthorizationHeader(exchange.getRequestHeaders().getFirst("Authorization"));
            String body;
            try (InputStream is = exchange.getRequestBody()) {
                body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
            String currentPassword = "";
            String newPassword = "";
            try {
                JsonNode node = JSON_MAPPER.readTree(body);
                if (node != null) {
                    if (node.has("currentPassword")) currentPassword = node.get("currentPassword").asText("");
                    if (node.has("newPassword")) newPassword = node.get("newPassword").asText("");
                }
            } catch (Exception ignored) {}

            String error = AdminAuth.changePassword(user, currentPassword, newPassword);
            if (error != null) {
                String safeErr = error.replace("\"", "\\\"");
                sendJsonResponse(exchange, 400, "{\"error\":\"" + safeErr + "\"}");
                return;
            }
            sendJsonResponse(exchange, 200, "{\"message\":\"Admin password updated successfully.\"}");
        });

        // 17. Health Check Endpoint (for cloud hosting platforms like Render / Railway)
        server.createContext("/health", exchange -> {
            sendJsonResponse(exchange, 200, "{\"status\":\"ok\"}");
        });

        server.setExecutor(null);
        server.start();
        System.out.println(">>> Product Market Java REST API Server (Connected to PostgreSQL product_market_db) started on port " + port);
    }

    private static String extractJsonString(String rawJson, String key, String defaultValue) {
        if (rawJson == null) return defaultValue;
        String json = rawJson.replace("\\\"", "\"").replace("\\", "");
        int k = json.indexOf("\"" + key + "\"");
        if (k == -1) k = json.indexOf("'" + key + "'");
        if (k == -1) k = json.indexOf(key);
        if (k == -1) return defaultValue;
        int colon = json.indexOf(":", k);
        if (colon == -1) return defaultValue;
        int start = colon + 1;
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\t' || json.charAt(start) == '\r' || json.charAt(start) == '\n')) start++;
        if (start >= json.length()) return defaultValue;
        char quote = json.charAt(start);
        if (quote == '"' || quote == '\'') {
            int end = json.indexOf(quote, start + 1);
            if (end != -1) return json.substring(start + 1, end).trim();
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}' && json.charAt(end) != '\n' && json.charAt(end) != '\r') end++;
            return json.substring(start, end).replace("\"", "").replace("'", "").trim();
        }
        return defaultValue;
    }

    private static double extractJsonDouble(String rawJson, String key, double defaultValue) {
        String json = rawJson.replace("\\\"", "\"");
        int k = json.indexOf("\"" + key + "\"");
        if (k == -1) k = json.indexOf("'" + key + "'");
        if (k == -1) k = json.indexOf(key);
        if (k == -1) return defaultValue;
        int colon = json.indexOf(":", k);
        if (colon == -1) return defaultValue;
        int start = colon + 1;
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '"' || json.charAt(start) == '\'' || json.charAt(start) == '\t' || json.charAt(start) == '\r' || json.charAt(start) == '\n')) start++;
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-')) end++;
        if (end > start) {
            try {
                return Double.parseDouble(json.substring(start, end));
            } catch (Exception ignored) {}
        }
        return defaultValue;
    }

    private static int extractJsonInt(String json, String key, int defaultValue) {
        return (int) extractJsonDouble(json, key, defaultValue);
    }
}
