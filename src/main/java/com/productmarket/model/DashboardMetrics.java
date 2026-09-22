package com.productmarket.model;

public class DashboardMetrics {
    private int totalProducts;
    private double totalProductsGrowth;
    private int newProductsToday;

    private int totalInventory;
    private double totalInventoryGrowth;
    private int newInventoryUnits;

    private double todaySales;
    private double todaySalesGrowth;
    private double yesterdaySales;

    private int todayOrders;
    private double todayOrdersGrowth;
    private int yesterdayOrders;

    private double todayProfit;
    private double todayProfitGrowth;
    private double yesterdayProfit;

    public DashboardMetrics() {}

    public DashboardMetrics(int totalProducts, double totalProductsGrowth, int newProductsToday,
                            int totalInventory, double totalInventoryGrowth, int newInventoryUnits,
                            double todaySales, double todaySalesGrowth, double yesterdaySales,
                            int todayOrders, double todayOrdersGrowth, int yesterdayOrders,
                            double todayProfit, double todayProfitGrowth, double yesterdayProfit) {
        this.totalProducts = totalProducts;
        this.totalProductsGrowth = totalProductsGrowth;
        this.newProductsToday = newProductsToday;
        this.totalInventory = totalInventory;
        this.totalInventoryGrowth = totalInventoryGrowth;
        this.newInventoryUnits = newInventoryUnits;
        this.todaySales = todaySales;
        this.todaySalesGrowth = todaySalesGrowth;
        this.yesterdaySales = yesterdaySales;
        this.todayOrders = todayOrders;
        this.todayOrdersGrowth = todayOrdersGrowth;
        this.yesterdayOrders = yesterdayOrders;
        this.todayProfit = todayProfit;
        this.todayProfitGrowth = todayProfitGrowth;
        this.yesterdayProfit = yesterdayProfit;
    }

    public int getTotalProducts() { return totalProducts; }
    public void setTotalProducts(int totalProducts) { this.totalProducts = totalProducts; }

    public double getTotalProductsGrowth() { return totalProductsGrowth; }
    public void setTotalProductsGrowth(double totalProductsGrowth) { this.totalProductsGrowth = totalProductsGrowth; }

    public int getNewProductsToday() { return newProductsToday; }
    public void setNewProductsToday(int newProductsToday) { this.newProductsToday = newProductsToday; }

    public int getTotalInventory() { return totalInventory; }
    public void setTotalInventory(int totalInventory) { this.totalInventory = totalInventory; }

    public double getTotalInventoryGrowth() { return totalInventoryGrowth; }
    public void setTotalInventoryGrowth(double totalInventoryGrowth) { this.totalInventoryGrowth = totalInventoryGrowth; }

    public int getNewInventoryUnits() { return newInventoryUnits; }
    public void setNewInventoryUnits(int newInventoryUnits) { this.newInventoryUnits = newInventoryUnits; }

    public double getTodaySales() { return todaySales; }
    public void setTodaySales(double todaySales) { this.todaySales = todaySales; }

    public double getTodaySalesGrowth() { return todaySalesGrowth; }
    public void setTodaySalesGrowth(double todaySalesGrowth) { this.todaySalesGrowth = todaySalesGrowth; }

    public double getYesterdaySales() { return yesterdaySales; }
    public void setYesterdaySales(double yesterdaySales) { this.yesterdaySales = yesterdaySales; }

    public int getTodayOrders() { return todayOrders; }
    public void setTodayOrders(int todayOrders) { this.todayOrders = todayOrders; }

    public double getTodayOrdersGrowth() { return todayOrdersGrowth; }
    public void setTodayOrdersGrowth(double todayOrdersGrowth) { this.todayOrdersGrowth = todayOrdersGrowth; }

    public int getYesterdayOrders() { return yesterdayOrders; }
    public void setYesterdayOrders(int yesterdayOrders) { this.yesterdayOrders = yesterdayOrders; }

    public double getTodayProfit() { return todayProfit; }
    public void setTodayProfit(double todayProfit) { this.todayProfit = todayProfit; }

    public double getTodayProfitGrowth() { return todayProfitGrowth; }
    public void setTodayProfitGrowth(double todayProfitGrowth) { this.todayProfitGrowth = todayProfitGrowth; }

    public double getYesterdayProfit() { return yesterdayProfit; }
    public void setYesterdayProfit(double yesterdayProfit) { this.yesterdayProfit = yesterdayProfit; }
}
