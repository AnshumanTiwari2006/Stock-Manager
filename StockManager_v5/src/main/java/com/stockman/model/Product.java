package com.stockman.model;

import java.sql.Timestamp;

public class Product {
    private int id;
    private String name;
    private String sku;
    private String description;
    private double price;
    private int stockQuantity;
    private int categoryId;
    private String categoryName;
    private int sellerId;
    private String sellerName;
    private String imageUrl;
    private int weightGrams;
    private String dimensions;
    private int minOrderQty;
    private int maxOrderQty;
    private boolean active;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Product() {
        this.minOrderQty = 1;
        this.maxOrderQty = 100;
        this.active = true;
    }

    public Product(int id, String name, double price, int stockQuantity, String categoryName) {
        this();
        this.id = id;
        this.name = name;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.categoryName = categoryName;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    /** Backward compatibility: getCategory() delegates to getCategoryName(). */
    public String getCategory() { return categoryName; }
    public void setCategory(String category) { this.categoryName = category; }

    public int getSellerId() { return sellerId; }
    public void setSellerId(int sellerId) { this.sellerId = sellerId; }

    public String getSellerName() { return sellerName; }
    public void setSellerName(String sellerName) { this.sellerName = sellerName; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public int getWeightGrams() { return weightGrams; }
    public void setWeightGrams(int weightGrams) { this.weightGrams = weightGrams; }

    public String getDimensions() { return dimensions; }
    public void setDimensions(String dimensions) { this.dimensions = dimensions; }

    public int getMinOrderQty() { return minOrderQty; }
    public void setMinOrderQty(int minOrderQty) { this.minOrderQty = minOrderQty; }

    public int getMaxOrderQty() { return maxOrderQty; }
    public void setMaxOrderQty(int maxOrderQty) { this.maxOrderQty = maxOrderQty; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    /** Returns human-readable stock status. */
    public String getStockStatus() {
        if (stockQuantity <= 0) return "Out of Stock";
        if (stockQuantity < 10) return "Low Stock";
        return "In Stock";
    }

    /** Returns CSS class for stock badge. */
    public String getStockBadgeClass() {
        if (stockQuantity <= 0) return "badge-danger";
        if (stockQuantity < 10) return "badge-warning";
        return "badge-success";
    }

    // ---- seller discount ----
    private int discountPercent;
    public int getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(int d) { this.discountPercent = Math.max(0, Math.min(90, d)); }
    /** Price the buyer actually pays. */
    public double getFinalPrice() { return Math.round(price * (100 - discountPercent)) / 100.0; }
    public double getSavings() { return price - getFinalPrice(); }
    public boolean isDiscounted() { return discountPercent > 0; }
}
