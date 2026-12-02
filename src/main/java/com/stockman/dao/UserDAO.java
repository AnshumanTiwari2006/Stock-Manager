package com.stockman.dao;

import com.stockman.model.User;
import com.stockman.util.PasswordUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {

    /**
     * Checks username + password (BCrypt). Returns the user even if the account is inactive,
     * so the login page can explain "waiting for approval" - the caller must check isActive().
     */
    public User authenticate(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (PasswordUtil.verify(password, storedHash)) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Registers a new user with a BCrypt-hashed password. */
    public boolean register(String username, String password, String role, String email, String fullName) {
        String sql = "INSERT INTO users (username, password_hash, role, email, full_name) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, PasswordUtil.hash(password));
            stmt.setString(3, role);
            stmt.setString(4, email);
            stmt.setString(5, fullName);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // Duplicate username or email
            e.printStackTrace();
        }
        return false;
    }

    /** Overload for registration with basic fields */
    public boolean register(String username, String password, String role) {
        return register(username, password, role, null, username);
    }

    /** Returns all users ordered by most recent. */
    public List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                users.add(mapUser(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    /** Returns all users with a specific role. */
    public List<User> getUsersByRole(String role) {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = ? ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                users.add(mapUser(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    /** Returns a single user by ID. */
    public User getUserById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapUser(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /** Updates a user's role. */
    public boolean updateRole(int id, String role) {
        String[] validRoles = {"admin", "seller", "client", "delivery_partner"};
        boolean valid = false;
        for (String r : validRoles) { if (r.equals(role)) { valid = true; break; } }
        if (!valid) return false;

        String sql = "UPDATE users SET role = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, role);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Updates a user's active status. */
    public boolean updateActiveStatus(int id, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBoolean(1, active);
            stmt.setInt(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Updates a user's profile information. */
    public boolean updateProfile(User user) {
        String sql = "UPDATE users SET full_name=?, email=?, phone=?, address_line1=?, "
                   + "address_line2=?, city=?, state=?, pincode=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, user.getFullName());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPhone());
            stmt.setString(4, user.getAddressLine1());
            stmt.setString(5, user.getAddressLine2());
            stmt.setString(6, user.getCity());
            stmt.setString(7, user.getState());
            stmt.setString(8, user.getPincode());
            stmt.setInt(9, user.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Updates a user's password (BCrypt hashed). */
    public boolean updatePassword(int userId, String newPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, PasswordUtil.hash(newPassword));
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Returns count of users by role. */
    public int countByRole(String role) {
        String sql = "SELECT COUNT(*) FROM users WHERE role = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /** Returns total user count. */
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

        // ===================== added =====================

    /** Creates an account with full details. Returns null on success, or an error message. */
    public String createUser(User u, String password) {
        if (exists("username", u.getUsername())) return "That username is already taken.";
        if (u.getEmail() != null && !u.getEmail().isEmpty() && exists("email", u.getEmail())) return "That email is already registered.";
        String sql = "INSERT INTO users (username, password_hash, email, full_name, phone, address_line1, address_line2, "
                   + "city, state, pincode, role, is_active) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement s = conn.prepareStatement(sql)) {
            s.setString(1, u.getUsername());
            s.setString(2, PasswordUtil.hash(password));
            s.setString(3, blankToNull(u.getEmail()));
            s.setString(4, blankToNull(u.getFullName()));
            s.setString(5, blankToNull(u.getPhone()));
            s.setString(6, blankToNull(u.getAddressLine1()));
            s.setString(7, blankToNull(u.getAddressLine2()));
            s.setString(8, blankToNull(u.getCity()));
            s.setString(9, blankToNull(u.getState()));
            s.setString(10, blankToNull(u.getPincode()));
            s.setString(11, u.getRole());
            s.setBoolean(12, u.isActive());
            s.executeUpdate();
            return null;
        } catch (SQLException e) {
            e.printStackTrace();
            return "Could not create the account (database error).";
        }
    }

    public boolean exists(String column, String value) {
        if (!"username".equals(column) && !"email".equals(column)) return false;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement s = conn.prepareStatement("SELECT 1 FROM users WHERE " + column + " = ?")) {
            s.setString(1, value);
            return s.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Admin list with optional role / status ("active" | "inactive") / search filters. */
    public List<User> getUsers(String role, String status, String search) {
        StringBuilder sql = new StringBuilder("SELECT * FROM users WHERE 1=1 ");
        List<Object> p = new ArrayList<>();
        if (role != null && !role.isEmpty()) { sql.append("AND role = ? "); p.add(role); }
        if ("active".equals(status)) sql.append("AND is_active = TRUE ");
        if ("inactive".equals(status)) sql.append("AND is_active = FALSE ");
        if (search != null && !search.isEmpty()) {
            sql.append("AND (username LIKE ? OR full_name LIKE ? OR email LIKE ? OR phone LIKE ? OR city LIKE ?) ");
            String like = "%" + search + "%";
            for (int i = 0; i < 5; i++) p.add(like);
        }
        sql.append("ORDER BY is_active ASC, created_at DESC");
        List<User> users = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection(); PreparedStatement s = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < p.size(); i++) s.setObject(i + 1, p.get(i));
            ResultSet rs = s.executeQuery();
            while (rs.next()) users.add(mapUser(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return users;
    }

    public int countInactive() {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement s = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE is_active = FALSE");
             ResultSet rs = s.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** Active delivery partners (for dispatch). */
    public List<User> getActiveDeliveryPartners() {
        List<User> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement s = conn.prepareStatement("SELECT * FROM users WHERE role = 'delivery_partner' AND is_active = TRUE ORDER BY full_name, username")) {
            ResultSet rs = s.executeQuery();
            while (rs.next()) list.add(mapUser(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private static String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    /** Maps a ResultSet row to a User object. */
    private User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setEmail(rs.getString("email"));
        user.setFullName(rs.getString("full_name"));
        user.setPhone(rs.getString("phone"));
        user.setAddressLine1(rs.getString("address_line1"));
        user.setAddressLine2(rs.getString("address_line2"));
        user.setCity(rs.getString("city"));
        user.setState(rs.getString("state"));
        user.setPincode(rs.getString("pincode"));
        user.setRole(rs.getString("role"));
        user.setActive(rs.getBoolean("is_active"));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        user.setUpdatedAt(rs.getTimestamp("updated_at"));
        return user;
    }
}
