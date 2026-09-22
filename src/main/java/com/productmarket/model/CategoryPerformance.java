package com.productmarket.model;

public class CategoryPerformance {
    private String category;
    private int percentage;
    private String revenue;
    private double trendRate;
    private String color;

    public CategoryPerformance() {}

    public CategoryPerformance(String category, int percentage, String revenue, double trendRate, String color) {
        this.category = category;
        this.percentage = percentage;
        this.revenue = revenue;
        this.trendRate = trendRate;
        this.color = color;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getPercentage() { return percentage; }
    public void setPercentage(int percentage) { this.percentage = percentage; }

    public String getRevenue() { return revenue; }
    public void setRevenue(String revenue) { this.revenue = revenue; }

    public double getTrendRate() { return trendRate; }
    public void setTrendRate(double trendRate) { this.trendRate = trendRate; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
}
