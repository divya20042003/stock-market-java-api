package com.productmarket.controller;

import com.productmarket.service.ProductMarketService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/tables")
@CrossOrigin(origins = "*")
public class DatabaseTableController {

    private final ProductMarketService service;

    public DatabaseTableController(ProductMarketService service) {
        this.service = service;
    }

    @GetMapping
    public List<Map<String, Object>> getTablesList() {
        List<Map<String, Object>> tables = new ArrayList<>();

        tables.add(Map.of(
            "name", "products",
            "rowCount", service.getAllProducts().size(),
            "columns", List.of("id", "name", "category", "price", "stock", "today_sold", "revenue", "status", "trend_rate"),
            "description", "Product stock catalog, prices, and velocities"
        ));

        tables.add(Map.of(
            "name", "dashboard_metrics",
            "rowCount", 1,
            "columns", List.of("id", "total_products", "total_inventory", "today_sales", "today_orders", "today_profit"),
            "description", "Aggregated daily KPI metrics"
        ));

        tables.add(Map.of(
            "name", "categories",
            "rowCount", service.getCategoryPerformance().size(),
            "columns", List.of("id", "name", "share_percentage", "revenue", "trend_rate", "color"),
            "description", "Product category market share breakdown"
        ));

        tables.add(Map.of(
            "name", "sales_performance",
            "rowCount", service.getSalesPerformance("Today").size(),
            "columns", List.of("id", "period", "point_label", "sales_volume", "orders_volume"),
            "description", "Dual-curve sales timeseries points"
        ));

        tables.add(Map.of(
            "name", "orders",
            "rowCount", 6,
            "columns", List.of("id", "customer_name", "items_summary", "total_amount", "fulfillment_status", "delivery_address"),
            "description", "Customer order dispatches and status"
        ));

        tables.add(Map.of(
            "name", "transactions",
            "rowCount", 5,
            "columns", List.of("id", "customer_name", "purchased_items", "amount", "payment_method", "payment_status"),
            "description", "Real-time payment logs and gateway transactions"
        ));

        tables.add(Map.of(
            "name", "market_highlights",
            "rowCount", 9,
            "columns", List.of("id", "section_type", "product_name", "change_value", "badge_label"),
            "description", "Trending, newly listed, and declining market highlights"
        ));

        tables.add(Map.of(
            "name", "low_stock_alerts",
            "rowCount", service.getLowStockAlerts().size(),
            "columns", List.of("id", "product_name", "remaining_units", "threshold", "alert_level"),
            "description", "Buffer stock shortages and critical unit alerts"
        ));

        tables.add(Map.of(
            "name", "system_settings",
            "rowCount", 6,
            "columns", List.of("id", "setting_key", "setting_value", "description"),
            "description", "Platform rules, thresholds, and admin configurations"
        ));

        return tables;
    }
}
