package com.productmarket.model;

public class MarketMovement {
    private String product;
    private String icon;
    private double todayChange;
    private double sevenDaysChange;
    private double thirtyDaysChange;

    public MarketMovement() {}

    public MarketMovement(String product, String icon, double todayChange, double sevenDaysChange, double thirtyDaysChange) {
        this.product = product;
        this.icon = icon;
        this.todayChange = todayChange;
        this.sevenDaysChange = sevenDaysChange;
        this.thirtyDaysChange = thirtyDaysChange;
    }

    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public double getTodayChange() { return todayChange; }
    public void setTodayChange(double todayChange) { this.todayChange = todayChange; }

    public double getSevenDaysChange() { return sevenDaysChange; }
    public void setSevenDaysChange(double sevenDaysChange) { this.sevenDaysChange = sevenDaysChange; }

    public double getThirtyDaysChange() { return thirtyDaysChange; }
    public void setThirtyDaysChange(double thirtyDaysChange) { this.thirtyDaysChange = thirtyDaysChange; }
}
