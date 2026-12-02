package com.stockman.dao;

import com.stockman.model.Product;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProductDAO {

    /** Returns all active products with category names, ordered by most recent. */
    public List<Product> getAllProducts() {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "ORDER BY p.created_at DESC";
        return queryProducts(sql, null, null);
    }

    /** Returns products belonging to a specific seller. */
    public List<Product> getProductsForSeller(int sellerId) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.seller_id = ? ORDER BY p.created_at DESC";
        return queryProducts(sql, sellerId, null);
    }

    /** Returns available products (in stock and active) for the catalog. */
    public List<Product> getAvailableProducts() {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.is_active = TRUE AND p.stock_quantity > 0 "
                   + "ORDER BY p.created_at DESC";
        return queryProducts(sql, null, null);
    }

    /** Returns all active products for catalog (including out of stock ones). */
    public List<Product> getCatalogProducts() {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.is_active = TRUE ORDER BY p.created_at DESC";
        return queryProducts(sql, null, null);
    }

    /** Returns products by category ID. */
    public List<Product> getProductsByCategory(int categoryId) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.category_id = ? AND p.is_active = TRUE ORDER BY p.created_at DESC";
        return queryProducts(sql, categoryId, null);
    }

    /** Returns a single product by ID. */
    public Product getProductById(int id) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.id = ?";
        List<Product> result = queryProducts(sql, id, null);
        return result.isEmpty() ? null : result.get(0);
    }

    /** Returns products with stock below the given threshold. */
    public List<Product> getLowStockProducts(int threshold) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.stock_quantity < ? AND p.is_active = TRUE ORDER BY p.stock_quantity ASC";
        return queryProducts(sql, threshold, null);
    }

    /** Returns low-stock products for a specific seller. */
    public List<Product> getLowStockForSeller(int sellerId, int threshold) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.seller_id = ? AND p.stock_quantity < ? AND p.is_active = TRUE "
                   + "ORDER BY p.stock_quantity ASC";
        return queryProducts(sql, sellerId, threshold);
    }

    /** Adds a new product with seller assignment. */
    public boolean addProduct(Product product, int sellerId) {
        String sql = "INSERT INTO products (name, sku, description, price, stock_quantity, "
                   + "category_id, seller_id, image_url, weight_grams, dimensions, "
                   + "min_order_qty, max_order_qty, discount_percent) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getName());
            stmt.setString(2, product.getSku() == null || product.getSku().trim().isEmpty() ? null : product.getSku().trim());
            stmt.setString(3, product.getDescription());
            stmt.setDouble(4, product.getPrice());
            stmt.setInt(5, product.getStockQuantity());
            if (product.getCategoryId() > 0) {
                stmt.setInt(6, product.getCategoryId());
            } else {
                stmt.setNull(6, Types.INTEGER);
            }
            stmt.setInt(7, sellerId);
            stmt.setString(8, product.getImageUrl());
            stmt.setInt(9, product.getWeightGrams());
            stmt.setString(10, product.getDimensions());
            stmt.setInt(11, product.getMinOrderQty());
            stmt.setInt(12, product.getMaxOrderQty());
            stmt.setInt(13, product.getDiscountPercent());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Backward compatibility: adds a product without all new fields. */
    public boolean addProduct(Product product) {
        return addProduct(product, product.getSellerId());
    }

    /** Updates an existing product. */
    public boolean updateProduct(Product product) {
        String sql = "UPDATE products SET name=?, sku=?, description=?, price=?, stock_quantity=?, "
                   + "category_id=?, image_url=?, weight_grams=?, dimensions=?, "
                   + "min_order_qty=?, max_order_qty=?, is_active=?, discount_percent=?, updated_at=datetime('now','localtime') WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getName());
            stmt.setString(2, product.getSku() == null || product.getSku().trim().isEmpty() ? null : product.getSku().trim());
            stmt.setString(3, product.getDescription());
            stmt.setDouble(4, product.getPrice());
            stmt.setInt(5, product.getStockQuantity());
            if (product.getCategoryId() > 0) {
                stmt.setInt(6, product.getCategoryId());
            } else {
                stmt.setNull(6, Types.INTEGER);
            }
            stmt.setString(7, product.getImageUrl());
            stmt.setInt(8, product.getWeightGrams());
            stmt.setString(9, product.getDimensions());
            stmt.setInt(10, product.getMinOrderQty());
            stmt.setInt(11, product.getMaxOrderQty());
            stmt.setBoolean(12, product.isActive());
            stmt.setInt(13, product.getDiscountPercent());
            stmt.setInt(14, product.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Deletes a product by ID. */
    public boolean deleteProduct(int id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Deletes a product owned by a specific seller (or by admin). */
    public boolean deleteProductForSeller(int id, int sellerId, boolean admin) {
        String sql = admin ? "DELETE FROM products WHERE id = ?"
                           : "DELETE FROM products WHERE id = ? AND seller_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            if (!admin) stmt.setInt(2, sellerId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Returns total product count. */
    public int countAll() {
        return countQuery("SELECT COUNT(*) FROM products WHERE is_active = TRUE");
    }

    /** Returns product count for a seller. */
    public int countForSeller(int sellerId) {
        String sql = "SELECT COUNT(*) FROM products WHERE seller_id = ? AND is_active = TRUE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, sellerId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /** Searches products by name (partial match). */
    public List<Product> searchProducts(String query) {
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.is_active = TRUE AND p.name LIKE ? ORDER BY p.name";
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + query + "%");
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) products.add(mapProduct(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

        // ===================== added: catalog, ownership-safe edits =====================

    /** Buyer catalog: active products, optional search text and category. In-stock first. */
    public List<Product> getCatalog(String search, int categoryId) {
        StringBuilder sql = new StringBuilder("SELECT p.*, c.name AS cat_name, u.full_name AS seller_name "
                   + "FROM products p LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id WHERE p.is_active = TRUE ");
        List<Object> params = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (p.name LIKE ? OR p.description LIKE ? OR p.sku LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like); params.add(like); params.add(like);
        }
        if (categoryId > 0) { sql.append("AND p.category_id = ? "); params.add(categoryId); }
        sql.append("ORDER BY (p.stock_quantity > 0) DESC, p.created_at DESC, p.id DESC");
        List<Product> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(mapProduct(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Loads several products at once (used by the cart). */
    public java.util.Map<Integer, Product> getProductsByIds(java.util.Collection<Integer> ids) {
        java.util.Map<Integer, Product> map = new java.util.LinkedHashMap<>();
        if (ids == null || ids.isEmpty()) return map;
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) in.append(i == 0 ? "?" : ",?");
        String sql = "SELECT p.*, c.name AS cat_name, u.full_name AS seller_name FROM products p "
                   + "LEFT JOIN categories c ON c.id = p.category_id LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE p.id IN (" + in + ")";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : ids) stmt.setInt(i++, id);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) { Product p = mapProduct(rs); map.put(p.getId(), p); }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    /** Owner-checked update (admin may edit any product). */
    public boolean updateProductFor(Product product, int userId, boolean admin) {
        if (!admin) {
            Product existing = getProductById(product.getId());
            if (existing == null || existing.getSellerId() != userId) return false;
        }
        return updateProduct(product);
    }

    /** Adds stock (qty > 0). Owner-checked unless admin. */
    public boolean restock(int productId, int qty, int userId, boolean admin) {
        if (qty <= 0) return false;
        String sql = "UPDATE products SET stock_quantity = stock_quantity + ? WHERE id = ?" + (admin ? "" : " AND seller_id = ?");
        try (Connection conn = DBConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, qty);
            stmt.setInt(2, productId);
            if (!admin) stmt.setInt(3, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Shows / hides a product in the store. Owner-checked unless admin. */
    public boolean setActive(int productId, boolean active, int userId, boolean admin) {
        String sql = "UPDATE products SET is_active = ? WHERE id = ?" + (admin ? "" : " AND seller_id = ?");
        try (Connection conn = DBConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, active);
            stmt.setInt(2, productId);
            if (!admin) stmt.setInt(3, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Products that were ever ordered cannot be deleted (order history needs them); hide them instead. */
    public boolean hasOrders(int productId) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT 1 FROM order_items WHERE product_id = ? LIMIT 1")) {
            stmt.setInt(1, productId);
            return stmt.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return true;
        }
    }

    public boolean skuExists(String sku, int exceptId) {
        if (sku == null || sku.trim().isEmpty()) return false;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT 1 FROM products WHERE sku = ? AND id <> ?")) {
            stmt.setString(1, sku.trim());
            stmt.setInt(2, exceptId);
            return stmt.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ---- Private helpers ----

    private List<Product> queryProducts(String sql, Integer param1, Integer param2) {
        List<Product> products = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (param1 != null) stmt.setInt(1, param1);
            if (param2 != null) stmt.setInt(2, param2);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                products.add(mapProduct(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return products;
    }

    private int countQuery(String sql) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setSku(rs.getString("sku"));
        p.setDescription(rs.getString("description"));
        p.setPrice(rs.getDouble("price"));
        p.setDiscountPercent(rs.getInt("discount_percent"));
        p.setStockQuantity(rs.getInt("stock_quantity"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setSellerId(rs.getInt("seller_id"));
        p.setImageUrl(rs.getString("image_url"));
        p.setWeightGrams(rs.getInt("weight_grams"));
        p.setDimensions(rs.getString("dimensions"));
        p.setMinOrderQty(rs.getInt("min_order_qty"));
        p.setMaxOrderQty(rs.getInt("max_order_qty"));
        p.setActive(rs.getBoolean("is_active"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        p.setUpdatedAt(rs.getTimestamp("updated_at"));

        // Join columns (may not always be present)
        try {
            p.setCategoryName(rs.getString("cat_name"));
        } catch (SQLException ignored) {}
        try {
            p.setSellerName(rs.getString("seller_name"));
        } catch (SQLException ignored) {}

        return p;
    }
}
