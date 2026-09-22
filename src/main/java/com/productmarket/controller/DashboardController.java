package com.productmarket.controller;

import com.productmarket.model.*;
import com.productmarket.service.ProductMarketService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "*")
public class DashboardController {
    private final ProductMarketService service;

    public DashboardController(ProductMarketService service) {
        this.service = service;
    }

    @GetMapping("/metrics")
    public DashboardMetrics getMetrics() {
        return service.getMetrics();
    }

    @GetMapping("/sales-performance")
    public List<SalesPerformancePoint> getSalesPerformance(@RequestParam(defaultValue = "Today") String period) {
        return service.getSalesPerformance(period);
    }

    @GetMapping("/top-products")
    public List<Product> getTopProducts() {
        return service.getTopPerformingProducts();
    }

    @GetMapping("/category-performance")
    public List<CategoryPerformance> getCategoryPerformance() {
        return service.getCategoryPerformance();
    }

    @GetMapping("/newly-listed")
    public List<Product> getNewlyListed() {
        return service.getNewlyListedProducts();
    }

    @GetMapping("/recent-products")
    public List<Product> getRecentProducts() {
        return service.getRecentProducts();
    }

    @GetMapping("/market-movement")
    public List<MarketMovement> getMarketMovement() {
        return service.getMarketMovements();
    }

    @GetMapping("/low-stock")
    public List<LowStockAlert> getLowStockAlerts() {
        return service.getLowStockAlerts();
    }

    @GetMapping("/market-highlights")
    public MarketHighlight getMarketHighlights() {
        return service.getMarketHighlights();
    }
}
