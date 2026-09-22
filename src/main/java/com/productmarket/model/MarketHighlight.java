package com.productmarket.model;

import java.util.List;

public class MarketHighlight {
    public static class HighlightItem {
        private String name;
        private String change;
        private boolean isPositive;
        private boolean isBadge;

        public HighlightItem() {}

        public HighlightItem(String name, String change, boolean isPositive, boolean isBadge) {
            this.name = name;
            this.change = change;
            this.isPositive = isPositive;
            this.isBadge = isBadge;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getChange() { return change; }
        public void setChange(String change) { this.change = change; }

        public boolean isPositive() { return isPositive; }
        public void setPositive(boolean positive) { isPositive = positive; }

        public boolean isBadge() { return isBadge; }
        public void setBadge(boolean badge) { isBadge = badge; }
    }

    private List<HighlightItem> trendingNow;
    private List<HighlightItem> newlyListed;
    private List<HighlightItem> declining;

    public MarketHighlight() {}

    public MarketHighlight(List<HighlightItem> trendingNow, List<HighlightItem> newlyListed, List<HighlightItem> declining) {
        this.trendingNow = trendingNow;
        this.newlyListed = newlyListed;
        this.declining = declining;
    }

    public List<HighlightItem> getTrendingNow() { return trendingNow; }
    public void setTrendingNow(List<HighlightItem> trendingNow) { this.trendingNow = trendingNow; }

    public List<HighlightItem> getNewlyListed() { return newlyListed; }
    public void setNewlyListed(List<HighlightItem> newlyListed) { this.newlyListed = newlyListed; }

    public List<HighlightItem> getDeclining() { return declining; }
    public void setDeclining(List<HighlightItem> declining) { this.declining = declining; }
}
