package com.productmarket.service;

import com.productmarket.model.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ProductMarketService {
    private final Map<String, Product> products = new ConcurrentHashMap<>();
    private DashboardMetrics metrics;
    private final List<CategoryPerformance> categories = new ArrayList<>();
    private final List<MarketMovement> marketMovements = new ArrayList<>();
    private final List<LowStockAlert> lowStockAlerts = new ArrayList<>();
    private MarketHighlight marketHighlights;

    public ProductMarketService() {
        initData();
    }

    private void initData() {
        // 1. Dashboard Metrics from reference UI
        metrics = new DashboardMetrics(
            248, 12.0, 27,           // Total Products, +12%, +27 new today
            48320, 8.5, 3420,        // Total Inventory, +8.5%, +3,420 units
            485620.0, 16.8, 415230.0,// Today's Sales ₹4,85,620 (+16.8%, Yesterday ₹4,15,230)
            1248, 14.3, 1091,        // Today's Orders 1,248 (+14.3%, Yesterday 1,091)
            124850.0, 18.7, 104620.0 // Today's Profit ₹1,24,850 (+18.7%, Yesterday ₹1,04,620)
        );

        // 2. Products (matching all tables and cards)
        addProductInternal(new Product("p1", "Smart Watch X1", "Electronics", "smartwatch", 2499.0, 500, 12, 842000.0, "Growing", 24.5, 18.2, 32.7, true, true, false));
        addProductInternal(new Product("p2", "Bluetooth Headphones", "Electronics", "headphones", 1899.0, 210, 18, 681000.0, "Growing", 18.2, 12.8, 26.4, false, true, false));
        addProductInternal(new Product("p3", "Running Shoes", "Shoes", "shoes", 2299.0, 320, 28, 592000.0, "Trending", 16.7, 12.8, 26.4, false, true, false));
        addProductInternal(new Product("p4", "Backpack", "Accessories", "backpack", 1499.0, 120, 9, 412000.0, "Stable", 12.3, 5.2, 12.8, false, false, false));
        addProductInternal(new Product("p5", "T-Shirt", "Fashion", "tshirt", 799.0, 450, 22, 284000.0, "Growing", 8.4, 4.7, 11.2, false, false, false));
        addProductInternal(new Product("p6", "Bluetooth Speaker", "Electronics", "speaker", 1599.0, 180, 15, 340000.0, "Growing", 14.7, 9.5, 21.3, false, true, false));
        addProductInternal(new Product("p7", "Wireless Earbuds", "Electronics", "earbuds", 1999.0, 300, 0, 150000.0, "Growing", 9.2, 7.5, 15.0, true, false, false));
        addProductInternal(new Product("p8", "Smart Lamp", "Home & Living", "lamp", 1299.0, 200, 0, 98000.0, "Growing", 6.4, 5.1, 10.2, true, false, false));
        addProductInternal(new Product("p9", "Old Headphone", "Electronics", "oldheadphone", 999.0, 12, 4, 85000.0, "Declining", -12.4, -9.1, -15.2, false, false, true));
        addProductInternal(new Product("p10", "Classic Bag", "Accessories", "bag", 1199.0, 8, 2, 65000.0, "Declining", -8.2, -6.0, -11.0, false, false, true));
        addProductInternal(new Product("p11", "Formal Shoes", "Shoes", "formalshoes", 2999.0, 15, 3, 90000.0, "Declining", -5.6, -4.2, -8.0, false, false, true));
        addProductInternal(new Product("p12", "Travel Bottle", "Accessories", "bottle", 599.0, 18, 5, 42000.0, "Growing", 11.0, 8.0, 14.0, true, false, false));

        // 3. Category Performance
        categories.add(new CategoryPerformance("Electronics", 32, "₹ 1.55L", 18.0, "#3B82F6"));
        categories.add(new CategoryPerformance("Fashion", 21, "₹ 1.02L", -8.0, "#10B981"));
        categories.add(new CategoryPerformance("Shoes", 15, "₹ 0.73L", 3.0, "#F59E0B"));
        categories.add(new CategoryPerformance("Accessories", 12, "₹ 0.58L", 12.0, "#EC4899"));
        categories.add(new CategoryPerformance("Home & Living", 10, "₹ 0.48L", 6.0, "#8B5CF6"));
        categories.add(new CategoryPerformance("Others", 10, "₹ 0.49L", 4.0, "#06B6D4"));

        // 4. Market Movements
        marketMovements.add(new MarketMovement("Smart Watch X1", "smartwatch", 24.5, 18.2, 32.7));
        marketMovements.add(new MarketMovement("Running Shoes", "shoes", 18.2, 12.8, 26.4));
        marketMovements.add(new MarketMovement("Bluetooth Speaker", "speaker", 14.7, 9.5, 21.3));
        marketMovements.add(new MarketMovement("Backpack", "backpack", 6.3, 5.2, 12.8));
        marketMovements.add(new MarketMovement("T-Shirt", "tshirt", 8.4, 4.7, 11.2));

        // 5. Low Stock Alerts
        lowStockAlerts.add(new LowStockAlert("Wireless Earbuds", "earbuds", 8));
        lowStockAlerts.add(new LowStockAlert("Old Headphone", "oldheadphone", 12));
        lowStockAlerts.add(new LowStockAlert("Running Shoes", "shoes", 15));
        lowStockAlerts.add(new LowStockAlert("Travel Bottle", "bottle", 18));

        // 6. Market Highlights
        List<MarketHighlight.HighlightItem> trending = Arrays.asList(
            new MarketHighlight.HighlightItem("Smart Watch X1", "+24.5%", true, false),
            new MarketHighlight.HighlightItem("Running Shoes", "+18.2%", true, false),
            new MarketHighlight.HighlightItem("Bluetooth Speaker", "+14.7%", true, false)
        );
        List<MarketHighlight.HighlightItem> newly = Arrays.asList(
            new MarketHighlight.HighlightItem("Gaming Mouse", "NEW", true, true),
            new MarketHighlight.HighlightItem("Travel Bottle", "NEW", true, true),
            new MarketHighlight.HighlightItem("Smart Lamp", "NEW", true, true)
        );
        List<MarketHighlight.HighlightItem> declining = Arrays.asList(
            new MarketHighlight.HighlightItem("Old Headphone", "-12.4%", false, false),
            new MarketHighlight.HighlightItem("Classic Bag", "-8.2%", false, false),
            new MarketHighlight.HighlightItem("Formal Shoes", "-5.6%", false, false)
        );
        marketHighlights = new MarketHighlight(trending, newly, declining);
    }

    private void addProductInternal(Product p) {
        products.put(p.getId(), p);
    }

    public DashboardMetrics getMetrics() {
        return metrics;
    }

    public List<SalesPerformancePoint> getSalesPerformance(String period) {
        // Return dual-curve points for Mon-Sun matching visual curve in the screenshot
        List<SalesPerformancePoint> points = new ArrayList<>();
        points.add(new SalesPerformancePoint("Mon", 4.2, 210));
        points.add(new SalesPerformancePoint("Tue", 5.8, 290));
        points.add(new SalesPerformancePoint("Wed", 4.8, 240));
        points.add(new SalesPerformancePoint("Thu", 6.2, 310));
        points.add(new SalesPerformancePoint("Fri", 6.9, 345));
        points.add(new SalesPerformancePoint("Sat", 7.8, 390));
        points.add(new SalesPerformancePoint("Sun", 9.6, 480));
        return points;
    }

    public List<Product> getTopPerformingProducts() {
        return Arrays.asList(
            products.get("p1"),
            products.get("p2"),
            products.get("p3"),
            products.get("p4"),
            products.get("p5")
        );
    }

    public List<CategoryPerformance> getCategoryPerformance() {
        return categories;
    }

    public List<Product> getNewlyListedProducts() {
        return Arrays.asList(
            products.get("p1"),
            products.get("p7"),
            products.get("p8")
        );
    }

    public List<Product> getRecentProducts() {
        return Arrays.asList(
            products.get("p1"),
            products.get("p3"),
            products.get("p6"),
            products.get("p4"),
            products.get("p5")
        );
    }

    public List<MarketMovement> getMarketMovements() {
        return marketMovements;
    }

    public List<LowStockAlert> getLowStockAlerts() {
        return lowStockAlerts;
    }

    public MarketHighlight getMarketHighlights() {
        return marketHighlights;
    }

    public List<Product> getAllProducts() {
        return new ArrayList<>(products.values());
    }

    public Product addProduct(Product product) {
        if (product.getId() == null || product.getId().isEmpty()) {
            product.setId("p" + (products.size() + 1));
        }
        products.put(product.getId(), product);
        metrics.setTotalProducts(metrics.getTotalProducts() + 1);
        metrics.setNewProductsToday(metrics.getNewProductsToday() + 1);
        metrics.setTotalInventory(metrics.getTotalInventory() + product.getStock());
        return product;
    }

    public Product updateStock(String id, int addedStock) {
        Product p = products.get(id);
        if (p != null) {
            p.setStock(p.getStock() + addedStock);
            metrics.setTotalInventory(metrics.getTotalInventory() + addedStock);
            metrics.setNewInventoryUnits(metrics.getNewInventoryUnits() + addedStock);
        }
        return p;
    }

    public Product updatePrice(String id, double newPrice) {
        Product p = products.get(id);
        if (p != null) {
            p.setPrice(newPrice);
        }
        return p;
    }
}
