package com.productmarket.model;

public class LowStockAlert {
    private String product;
    private String icon;
    private int remainingUnits;

    public LowStockAlert() {}

    public LowStockAlert(String product, String icon, int remainingUnits) {
        this.product = product;
        this.icon = icon;
        this.remainingUnits = remainingUnits;
    }

    public String getProduct() { return product; }
    public void setProduct(String product) { this.product = product; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public int getRemainingUnits() { return remainingUnits; }
    public void setRemainingUnits(int remainingUnits) { this.remainingUnits = remainingUnits; }
}
