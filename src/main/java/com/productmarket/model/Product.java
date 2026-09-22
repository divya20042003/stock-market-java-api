package com.productmarket.model;

public class Product {
    private String id;
    private String name;
    private String category;
    private String image;
    private double price;
    private int stock;
    private int todaySold;
    private double revenue;
    private String status; // "Growing", "Trending", "Stable", "Declining"
    private double trendRate; // e.g. +24.5
    private double change7Days;
    private double change30Days;
    private boolean isNewlyListed;
    private boolean isTrending;
    private boolean isDeclining;

    public Product() {}

    public Product(String id, String name, String category, String image, double price, int stock, int todaySold,
                   double revenue, String status, double trendRate, double change7Days, double change30Days,
                   boolean isNewlyListed, boolean isTrending, boolean isDeclining) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.image = image;
        this.price = price;
        this.stock = stock;
        this.todaySold = todaySold;
        this.revenue = revenue;
        this.status = status;
        this.trendRate = trendRate;
        this.change7Days = change7Days;
        this.change30Days = change30Days;
        this.isNewlyListed = isNewlyListed;
        this.isTrending = isTrending;
        this.isDeclining = isDeclining;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public int getTodaySold() { return todaySold; }
    public void setTodaySold(int todaySold) { this.todaySold = todaySold; }

    public double getRevenue() { return revenue; }
    public void setRevenue(double revenue) { this.revenue = revenue; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getTrendRate() { return trendRate; }
    public void setTrendRate(double trendRate) { this.trendRate = trendRate; }

    public double getChange7Days() { return change7Days; }
    public void setChange7Days(double change7Days) { this.change7Days = change7Days; }

    public double getChange30Days() { return change30Days; }
    public void setChange30Days(double change30Days) { this.change30Days = change30Days; }

    public boolean isNewlyListed() { return isNewlyListed; }
    public void setNewlyListed(boolean newlyListed) { isNewlyListed = newlyListed; }

    public boolean isTrending() { return isTrending; }
    public void setTrending(boolean trending) { isTrending = trending; }

    public boolean isDeclining() { return isDeclining; }
    public void setDeclining(boolean declining) { isDeclining = declining; }
}
