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
        metrics = new DashboardMetrics(
            0, 0.0, 0,
            0, 0.0, 0,
            0.0, 0.0, 0.0,
            0, 0.0, 0,
            0.0, 0.0, 0.0
        );
        marketHighlights = new MarketHighlight(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    private void addProductInternal(Product p) {
        products.put(p.getId(), p);
    }

    public DashboardMetrics getMetrics() {
        return metrics;
    }

    public List<SalesPerformancePoint> getSalesPerformance(String period) {
        return Collections.emptyList();
    }

    public List<Product> getTopPerformingProducts() {
        return new ArrayList<>(products.values());
    }

    public List<CategoryPerformance> getCategoryPerformance() {
        return categories;
    }

    public List<Product> getNewlyListedProducts() {
        return new ArrayList<>(products.values());
    }

    public List<Product> getRecentProducts() {
        return new ArrayList<>(products.values());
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
