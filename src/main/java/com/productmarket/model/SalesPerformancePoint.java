package com.productmarket.model;

public class SalesPerformancePoint {
    private String label; // "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"
    private double sales; // in Lakhs / thousands, e.g. 2.5
    private int orders;   // e.g. 250

    public SalesPerformancePoint() {}

    public SalesPerformancePoint(String label, double sales, int orders) {
        this.label = label;
        this.sales = sales;
        this.orders = orders;
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public double getSales() { return sales; }
    public void setSales(double sales) { this.sales = sales; }

    public int getOrders() { return orders; }
    public void setOrders(int orders) { this.orders = orders; }
}
