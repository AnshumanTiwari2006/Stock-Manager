package com.stockman.dao;

import com.stockman.model.ReturnRequest;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Whole-order returns.  requested -> approved -> refunded   (or requested -> rejected)
 * Refunding puts the stock back and marks the order "returned" / payment "refunded".
 */
public class ReturnDAO {

    public static final int RETURN_WINDOW_DAYS = 7;

    private static final String BASE =
        "SELECT r.*, o.user_id AS customer_id, o.total_amount, COALESCE(u.full_name,u.username) AS customer_name, "
      + "rb.username AS resolved_by_name "
      + "FROM returns r JOIN orders o ON o.id = r.order_id JOIN users u ON u.id = o.user_id "
      + "LEFT JOIN users rb ON rb.id = r.resolved_by ";

    private final NotificationDAO notifications = new NotificationDAO();

    public void requestReturn(int orderId, int buyerId, String reason) throws OrderException {
        if (reason == null || reason.trim().length() < 5) throw new OrderException("Please describe the reason for the return (at least 5 characters).");
        String check = "SELECT user_id, status, actual_delivery, "
                     + "(actual_delivery IS NOT NULL AND actual_delivery >= datetime('now','localtime','-" + RETURN_WINDOW_DAYS + " day')) AS in_window, "
                     + "(SELECT COUNT(*) FROM returns WHERE order_id = o.id AND status IN ('requested','approved','refunded')) AS open_returns "
                     + "FROM orders o WHERE id = ?";
        try (Connection c = DBConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement(check)) {
                s.setInt(1, orderId);
                ResultSet rs = s.executeQuery();
                if (!rs.next() || rs.getInt("user_id") != buyerId) throw new OrderException("Order not found.");
                if (!"delivered".equals(rs.getString("status"))) throw new OrderException("Only delivered orders can be returned.");
                if (!rs.getBoolean("in_window")) throw new OrderException("The " + RETURN_WINDOW_DAYS + "-day return window for this order has closed.");
                if (rs.getInt("open_returns") > 0) throw new OrderException("A return has already been requested for this order.");
            }
            try (PreparedStatement s = c.prepareStatement("INSERT INTO returns (order_id, reason) VALUES (?, ?)")) {
                s.setInt(1, orderId);
                s.setString(2, reason.trim());
                s.executeUpdate();
            }
            OrderDAO.insertHistory(c, orderId, "delivered", "delivered", buyerId, "Return requested: " + reason.trim());
        } catch (SQLException e) {
            e.printStackTrace();
            throw new OrderException("Database error while requesting the return.");
        }
        notifications.notifyRole("admin", "Return requested for order #" + orderId, reason, "warning", "admin/returns");
    }

    /** action: approve | reject | refund */
    public void resolve(int returnId, String action, int adminId) throws OrderException {
        Connection conn = null;
        int orderId, buyerId;
        String newStatus;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String current;
            try (PreparedStatement s = conn.prepareStatement("SELECT order_id, status FROM returns WHERE id = ?")) {
                s.setInt(1, returnId);
                ResultSet rs = s.executeQuery();
                if (!rs.next()) throw new OrderException("Return request not found.");
                orderId = rs.getInt(1);
                current = rs.getString(2);
            }
            buyerId = OrderDAO.buyerOf(conn, orderId);
            if ("approve".equals(action) && "requested".equals(current)) newStatus = "approved";
            else if ("reject".equals(action) && "requested".equals(current)) newStatus = "rejected";
            else if ("refund".equals(action) && "approved".equals(current)) newStatus = "refunded";
            else throw new OrderException("That action is not possible for a return that is " + current + ".");

            try (PreparedStatement s = conn.prepareStatement(
                    "UPDATE returns SET status = ?, resolved_by = ?, resolved_at = datetime('now','localtime') WHERE id = ?")) {
                s.setString(1, newStatus);
                s.setInt(2, adminId);
                s.setInt(3, returnId);
                s.executeUpdate();
            }
            if ("refunded".equals(newStatus)) {
                String old = OrderDAO.lockStatus(conn, orderId);
                try (PreparedStatement s = conn.prepareStatement(
                        OrderDAO.RESTOCK_SQL)) {
                    s.setInt(1, orderId);
                    s.setInt(2, orderId);
                    s.executeUpdate();
                }
                try (PreparedStatement s = conn.prepareStatement(
                        "UPDATE orders SET status = 'returned', payment_status = 'refunded' WHERE id = ?")) {
                    s.setInt(1, orderId);
                    s.executeUpdate();
                }
                OrderDAO.insertHistory(conn, orderId, old, "returned", adminId, "Return completed and refunded; stock restored");
            } else {
                OrderDAO.insertHistory(conn, orderId, "delivered", "delivered", adminId, "Return " + newStatus);
            }
            conn.commit();
        } catch (OrderException oe) {
            OrderDAO.rollback(conn);
            throw oe;
        } catch (SQLException e) {
            OrderDAO.rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error.");
        } finally {
            OrderDAO.close(conn);
        }
        String title;
        switch (newStatus) {
            case "approved": title = "Return approved for order #" + orderId; break;
            case "rejected": title = "Return rejected for order #" + orderId; break;
            default:         title = "Refund issued for order #" + orderId;
        }
        notifications.create(buyerId, title, null, "rejected".equals(newStatus) ? "danger" : "success", "order?id=" + orderId);
    }

    public List<ReturnRequest> getAll(String status) {
        boolean filter = status != null && !status.isEmpty();
        return query(BASE + (filter ? "WHERE r.status = ? " : "") + "ORDER BY r.requested_at DESC", filter ? status : null);
    }

    public List<ReturnRequest> getForOrder(int orderId) {
        return query(BASE + "WHERE r.order_id = ? ORDER BY r.requested_at DESC", orderId);
    }

    public int countOpen() {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT COUNT(*) FROM returns WHERE status IN ('requested','approved')");
             ResultSet rs = s.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    private List<ReturnRequest> query(String sql, Object param) {
        List<ReturnRequest> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            if (param != null) s.setObject(1, param);
            ResultSet rs = s.executeQuery();
            while (rs.next()) {
                ReturnRequest r = new ReturnRequest();
                r.setId(rs.getInt("id"));
                r.setOrderId(rs.getInt("order_id"));
                r.setReason(rs.getString("reason"));
                r.setStatus(rs.getString("status"));
                r.setRequestedAt(rs.getTimestamp("requested_at"));
                r.setResolvedAt(rs.getTimestamp("resolved_at"));
                r.setResolvedBy(rs.getInt("resolved_by"));
                r.setResolvedByName(rs.getString("resolved_by_name"));
                r.setCustomerName(rs.getString("customer_name"));
                r.setCustomerId(rs.getInt("customer_id"));
                r.setOrderAmount(rs.getDouble("total_amount"));
                list.add(r);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
