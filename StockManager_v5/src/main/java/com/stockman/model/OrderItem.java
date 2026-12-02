package com.stockman.model;

public class OrderItem {
    private int id;
    private int orderId;
    private int productId;
    private String productName;
    private String productSku;
    private String categoryName;
    private int quantity;
    private double unitPrice;
    private double subtotal;

    public OrderItem() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getProductSku() { return productSku; }
    public void setProductSku(String productSku) { this.productSku = productSku; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    private int sellerId;
    private String sellerName;
    private java.sql.Timestamp packedAt;

    public int getSellerId() { return sellerId; }
    public void setSellerId(int v) { this.sellerId = v; }
    public String getSellerName() { return sellerName; }
    public void setSellerName(String v) { this.sellerName = v; }
    public java.sql.Timestamp getPackedAt() { return packedAt; }
    public void setPackedAt(java.sql.Timestamp v) { this.packedAt = v; }
    public boolean isPacked() { return packedAt != null; }

    private double listPrice;
    private int discountPercent;
    public double getListPrice() { return listPrice > 0 ? listPrice : getUnitPrice(); }
    public void setListPrice(double v) { this.listPrice = v; }
    public int getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(int v) { this.discountPercent = v; }
}
