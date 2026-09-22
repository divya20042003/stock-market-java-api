package com.productmarket.controller;

import com.productmarket.model.Product;
import com.productmarket.service.ProductMarketService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*")
public class ProductController {
    private final ProductMarketService service;

    public ProductController(ProductMarketService service) {
        this.service = service;
    }

    @GetMapping
    public List<Product> getAllProducts() {
        return service.getAllProducts();
    }

    @PostMapping
    public Product addProduct(@RequestBody Product product) {
        return service.addProduct(product);
    }

    @PostMapping("/{id}/stock")
    public Product addStock(@PathVariable String id, @RequestBody Map<String, Integer> payload) {
        int stockToAdd = payload.getOrDefault("stock", 0);
        return service.updateStock(id, stockToAdd);
    }

    @PutMapping("/{id}/price")
    public Product updatePrice(@PathVariable String id, @RequestBody Map<String, Double> payload) {
        double newPrice = payload.getOrDefault("price", 0.0);
        return service.updatePrice(id, newPrice);
    }
}
