package com.stockman.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes and reads the audit_log table (who did what, when). */
public class AuditDAO {

    public void log(Integer userId, String action, String entityType, Integer entityId, String details, String ip) {
        String sql = "INSERT INTO audit_log (user_id, action, entity_type, entity_id, details, ip_address) VALUES (?,?,?,?,?,?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            if (userId == null) s.setNull(1, Types.INTEGER); else s.setInt(1, userId);
            s.setString(2, action);
            s.setString(3, entityType);
            if (entityId == null) s.setNull(4, Types.INTEGER); else s.setInt(4, entityId);
            s.setString(5, details);
            s.setString(6, ip);
            s.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Map<String, Object>> recent(int limit) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT a.*, u.username FROM audit_log a LEFT JOIN users u ON u.id = a.user_id "
                   + "ORDER BY a.created_at DESC, a.id DESC LIMIT ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, limit);
            ResultSet rs = s.executeQuery();
            while (rs.next()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("username", rs.getString("username"));
                m.put("action", rs.getString("action"));
                m.put("entityType", rs.getString("entity_type"));
                m.put("entityId", rs.getObject("entity_id"));
                m.put("details", rs.getString("details"));
                m.put("ip", rs.getString("ip_address"));
                m.put("createdAt", rs.getTimestamp("created_at"));
                list.add(m);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
