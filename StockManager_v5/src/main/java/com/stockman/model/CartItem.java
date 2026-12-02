package com.stockman.model;

/**
 * One line in the shopping cart, built fresh from the database on every page load
 * (the session only stores productId -> quantity, so prices can never be tampered with).
 */
public class CartItem {
    private final Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct()  { return product; }
    public int getProductId()    { return product.getId(); }
    public String getName()      { return product.getName(); }
    public double getPrice()     { return product.getFinalPrice(); }
    public String getCategory()  { return product.getCategoryName(); }
    public int getQuantity()     { return quantity; }
    public void setQuantity(int q) { this.quantity = q; }
    public double getSubtotal()  { return Math.round(product.getFinalPrice() * quantity * 100) / 100.0; }

    /** Largest quantity allowed right now (stock and per-order limit). */
    public int getMaxAllowed() {
        int max = product.getMaxOrderQty() > 0 ? product.getMaxOrderQty() : 100;
        return Math.min(max, Math.max(0, product.getStockQuantity()));
    }
}
