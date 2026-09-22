package com.productmarket.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "category", nullable = false, length = 100)
    private String category;

    @Column(name = "price", precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "stock")
    private Integer stock;

    @Column(name = "today_sold")
    private Integer todaySold;

    @Column(name = "revenue", precision = 14, scale = 2)
    private BigDecimal revenue;

    @Column(name = "status", length = 50)
    private String status;

    @Column(name = "trend_rate", precision = 6, scale = 2)
    private BigDecimal trendRate;

    @Column(name = "change_7d", precision = 6, scale = 2)
    private BigDecimal change7d;

    @Column(name = "change_30d", precision = 6, scale = 2)
    private BigDecimal change30d;

    @Column(name = "is_newly_listed")
    private Boolean isNewlyListed;

    @Column(name = "is_trending")
    private Boolean isTrending;

    @Column(name = "is_declining")
    private Boolean isDeclining;

    @Column(name = "icon", length = 50)
    private String icon;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public ProductEntity() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }

    public Integer getTodaySold() { return todaySold; }
    public void setTodaySold(Integer todaySold) { this.todaySold = todaySold; }

    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getTrendRate() { return trendRate; }
    public void setTrendRate(BigDecimal trendRate) { this.trendRate = trendRate; }

    public BigDecimal getChange7d() { return change7d; }
    public void setChange7d(BigDecimal change7d) { this.change7d = change7d; }

    public BigDecimal getChange30d() { return change30d; }
    public void setChange30d(BigDecimal change30d) { this.change30d = change30d; }

    public Boolean getNewlyListed() { return isNewlyListed; }
    public void setNewlyListed(Boolean newlyListed) { isNewlyListed = newlyListed; }

    public Boolean getTrending() { return isTrending; }
    public void setTrending(Boolean trending) { isTrending = trending; }

    public Boolean getDeclining() { return isDeclining; }
    public void setDeclining(Boolean declining) { isDeclining = declining; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
