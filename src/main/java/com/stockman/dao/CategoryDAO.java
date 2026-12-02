package com.stockman.dao;

import com.stockman.model.Category;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    /** Returns all active categories ordered by display_order. */
    public List<Category> getAllCategories() {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT c.*, (SELECT COUNT(*) FROM products p WHERE p.category_id = c.id AND p.is_active = TRUE) AS product_count "
                   + "FROM categories c WHERE c.is_active = TRUE ORDER BY c.display_order, c.name";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                categories.add(mapCategory(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return categories;
    }

    /** Returns a single category by ID. */
    public Category getCategoryById(int id) {
        String sql = "SELECT c.*, (SELECT COUNT(*) FROM products p WHERE p.category_id = c.id AND p.is_active = TRUE) AS product_count "
                   + "FROM categories c WHERE c.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapCategory(rs);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Returns a category by slug. */
    public Category getCategoryBySlug(String slug) {
        String sql = "SELECT c.*, (SELECT COUNT(*) FROM products p WHERE p.category_id = c.id AND p.is_active = TRUE) AS product_count "
                   + "FROM categories c WHERE c.slug = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, slug);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapCategory(rs);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Adds a new category. */
    public boolean addCategory(Category category) {
        String sql = "INSERT INTO categories (name, slug, description, parent_id, display_order) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getName());
            stmt.setString(2, category.getSlug());
            stmt.setString(3, category.getDescription());
            if (category.getParentId() > 0) {
                stmt.setInt(4, category.getParentId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setInt(5, category.getDisplayOrder());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Updates an existing category. */
    public boolean updateCategory(Category category) {
        String sql = "UPDATE categories SET name=?, slug=?, description=?, parent_id=?, display_order=?, is_active=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, category.getName());
            stmt.setString(2, category.getSlug());
            stmt.setString(3, category.getDescription());
            if (category.getParentId() > 0) {
                stmt.setInt(4, category.getParentId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setInt(5, category.getDisplayOrder());
            stmt.setBoolean(6, category.isActive());
            stmt.setInt(7, category.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Deletes a category (soft-delete by deactivating). */
    public boolean deleteCategory(int id) {
        String sql = "UPDATE categories SET is_active = FALSE WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Returns count of active categories. */
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM categories WHERE is_active = TRUE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private Category mapCategory(ResultSet rs) throws SQLException {
        Category c = new Category();
        c.setId(rs.getInt("id"));
        c.setName(rs.getString("name"));
        c.setSlug(rs.getString("slug"));
        c.setDescription(rs.getString("description"));
        c.setParentId(rs.getInt("parent_id"));
        c.setDisplayOrder(rs.getInt("display_order"));
        c.setActive(rs.getBoolean("is_active"));
        try { c.setProductCount(rs.getInt("product_count")); }
        catch (SQLException ignored) {}
        return c;
    }
}
