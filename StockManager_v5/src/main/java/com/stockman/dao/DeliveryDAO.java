package com.stockman.dao;

import com.stockman.model.DeliveryAssignment;
import com.stockman.model.OrderItem;
import com.stockman.model.User;

import java.sql.*;
import java.util.*;

/**
 * Delivery jobs ("assignments") for delivery partners.
 *
 * Assignment flow:  assigned -> accepted -> picked_up -> in_transit -> delivered
 *                       \-> declined          (any of accepted/picked_up/in_transit) -> failed
 * A declined or failed job sends the order back to "ready to ship" so the admin can re-dispatch it.
 */
public class DeliveryDAO {

    private static final String BASE_SELECT =
        "SELECT da.*, o.total_amount AS order_amount, o.shipping_address, o.shipping_name AS customer_name, "
      + "o.shipping_phone AS customer_phone, o.payment_method, o.payment_status, o.status AS order_status, "
      + "u.full_name AS partner_name, u.username AS partner_username, u.phone AS partner_phone "
      + "FROM delivery_assignments da "
      + "JOIN orders o ON o.id = da.order_id "
      + "JOIN users u ON u.id = da.partner_id ";

    private final NotificationDAO notifications = new NotificationDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    // ------------------------------------------------------------------ reads

    public List<DeliveryAssignment> getPendingAssignments(int partnerId) {
        return withDetails(list(BASE_SELECT + "WHERE da.partner_id = ? AND da.status = 'assigned' ORDER BY da.assigned_at DESC", partnerId));
    }

    public List<DeliveryAssignment> getActiveDeliveries(int partnerId) {
        return withDetails(list(BASE_SELECT + "WHERE da.partner_id = ? AND da.status IN ('accepted','picked_up','in_transit') "
                + "ORDER BY CASE da.status WHEN 'in_transit' THEN 1 WHEN 'picked_up' THEN 2 ELSE 3 END, da.assigned_at", partnerId));
    }

    public List<DeliveryAssignment> getDeliveryHistory(int partnerId) {
        return list(BASE_SELECT + "WHERE da.partner_id = ? AND da.status IN ('delivered','failed','declined') "
                + "ORDER BY COALESCE(da.delivered_at, da.assigned_at) DESC LIMIT 100", partnerId);
    }

    /** Admin view; statusFilter null = all. */
    public List<DeliveryAssignment> getAllAssignments(String statusFilter) {
        if (statusFilter == null || statusFilter.isEmpty()) {
            return list(BASE_SELECT + "ORDER BY da.assigned_at DESC, da.id DESC LIMIT 300");
        }
        if ("active".equals(statusFilter)) {
            return list(BASE_SELECT + "WHERE da.status IN ('assigned','accepted','picked_up','in_transit') ORDER BY da.assigned_at DESC");
        }
        List<DeliveryAssignment> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement(BASE_SELECT + "WHERE da.status = ? ORDER BY da.assigned_at DESC LIMIT 300")) {
            s.setString(1, statusFilter);
            ResultSet rs = s.executeQuery();
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    public List<DeliveryAssignment> getAllAssignments() { return getAllAssignments(null); }

    public List<DeliveryAssignment> getAssignmentsForOrder(int orderId) {
        return list(BASE_SELECT + "WHERE da.order_id = ? ORDER BY da.assigned_at, da.id", orderId);
    }

    /** True if the partner has (or had) a job for this order: lets riders open the order page. */
    public boolean partnerHasOrder(int partnerId, int orderId) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(
                "SELECT 1 FROM delivery_assignments WHERE partner_id = ? AND order_id = ? LIMIT 1")) {
            s.setInt(1, partnerId);
            s.setInt(2, orderId);
            return s.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public int countDelivered(int partnerId) {
        return count("SELECT COUNT(*) FROM delivery_assignments WHERE partner_id = ? AND status = 'delivered'", partnerId);
    }

    public int countActive(int partnerId) {
        return count("SELECT COUNT(*) FROM delivery_assignments WHERE partner_id = ? AND status IN ('assigned','accepted','picked_up','in_transit')", partnerId);
    }

    public int countTodayDelivered(int partnerId) {
        return count("SELECT COUNT(*) FROM delivery_assignments WHERE partner_id = ? AND status = 'delivered' AND date(delivered_at) = date('now','localtime')", partnerId);
    }

    public int countFailed(int partnerId) {
        return count("SELECT COUNT(*) FROM delivery_assignments WHERE partner_id = ? AND status = 'failed'", partnerId);
    }

    /** Cash collected today by this rider for COD orders. */
    public double codCollectedToday(int partnerId) {
        String sql = "SELECT COALESCE(SUM(o.total_amount),0) FROM delivery_assignments da JOIN orders o ON o.id = da.order_id "
                   + "WHERE da.partner_id = ? AND da.status = 'delivered' AND o.payment_method = 'cod' AND date(da.delivered_at) = date('now','localtime')";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, partnerId);
            ResultSet rs = s.executeQuery();
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** Active job count per partner id (for the admin's dispatch screen). */
    public Map<Integer, Integer> activeLoadByPartner() {
        Map<Integer, Integer> m = new HashMap<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(
                "SELECT partner_id, COUNT(*) FROM delivery_assignments WHERE status IN ('assigned','accepted','picked_up','in_transit') GROUP BY partner_id");
             ResultSet rs = s.executeQuery()) {
            while (rs.next()) m.put(rs.getInt(1), rs.getInt(2));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return m;
    }

    /** Rider performance for reports: {name, delivered, failed, declined, active}. */
    public List<Object[]> partnerPerformance() {
        String sql = "SELECT COALESCE(u.full_name,u.username), "
                   + "SUM(da.status='delivered'), SUM(da.status='failed'), SUM(da.status='declined'), "
                   + "SUM(da.status IN ('assigned','accepted','picked_up','in_transit')) "
                   + "FROM users u LEFT JOIN delivery_assignments da ON da.partner_id = u.id "
                   + "WHERE u.role = 'delivery_partner' GROUP BY u.id, u.full_name, u.username ORDER BY 2 DESC";
        List<Object[]> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql); ResultSet rs = s.executeQuery()) {
            while (rs.next()) out.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), rs.getInt(5)});
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    // ------------------------------------------------------------------ writes

    /** Admin assigns a READY order to an ACTIVE delivery partner. */
    public void assign(int orderId, int partnerId, int adminId) throws OrderException {
        User partner = new UserDAO().getUserById(partnerId);
        if (partner == null || !"delivery_partner".equals(partner.getRole())) {
            throw new OrderException("Please choose a delivery partner account.");
        }
        if (!partner.isActive()) throw new OrderException("That delivery partner is not active/approved yet.");

        Connection conn = null;
        int buyerId;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String status = OrderDAO.lockStatus(conn, orderId);
            buyerId = OrderDAO.buyerOf(conn, orderId);
            if (!"processing".equals(status)) {
                throw new OrderException("Order #" + orderId + " is not ready to ship (it is "
                        + com.stockman.util.Web.statusLabel(status).toLowerCase() + "). Sellers must pack it first.");
            }
            try (PreparedStatement s = conn.prepareStatement(
                    "SELECT COUNT(*) FROM delivery_assignments WHERE order_id = ? AND status IN ('assigned','accepted','picked_up','in_transit')")) {
                s.setInt(1, orderId);
                ResultSet rs = s.executeQuery();
                rs.next();
                if (rs.getInt(1) > 0) throw new OrderException("Order #" + orderId + " already has an active delivery partner.");
            }
            try (PreparedStatement s = conn.prepareStatement("INSERT INTO delivery_assignments (order_id, partner_id) VALUES (?, ?)")) {
                s.setInt(1, orderId);
                s.setInt(2, partnerId);
                s.executeUpdate();
            }
            try (PreparedStatement s = conn.prepareStatement("UPDATE orders SET status = 'assigned', delivery_partner_id = ? WHERE id = ?")) {
                s.setInt(1, partnerId);
                s.setInt(2, orderId);
                s.executeUpdate();
            }
            String name = partner.getFullName() != null ? partner.getFullName() : partner.getUsername();
            OrderDAO.insertHistory(conn, orderId, status, "assigned", adminId, "Assigned to " + name);
            conn.commit();
        } catch (OrderException oe) {
            OrderDAO.rollback(conn);
            throw oe;
        } catch (SQLException e) {
            OrderDAO.rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error while assigning.");
        } finally {
            OrderDAO.close(conn);
        }
        notifications.create(partnerId, "New delivery job: order #" + orderId, "Open your portal to accept it.", "info", "delivery-dashboard");
        notifications.create(buyerId, "Order #" + orderId + " has a delivery partner", "A rider has been assigned to your order.", "info", "order?id=" + orderId);
    }

    /**
     * Delivery partner moves their own job forward.
     * action: accept | decline | pickup | transit | deliver | fail
     */
    public String partnerAction(int assignmentId, int partnerId, String action, String reason) throws OrderException {
        Connection conn = null;
        int orderId, buyerId;
        String msg;
        String newDa;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String current;
            try (PreparedStatement s = conn.prepareStatement(
                    "SELECT order_id, status FROM delivery_assignments WHERE id = ? AND partner_id = ?")) {
                s.setInt(1, assignmentId);
                s.setInt(2, partnerId);
                ResultSet rs = s.executeQuery();
                if (!rs.next()) throw new OrderException("Delivery job not found.");
                orderId = rs.getInt(1);
                current = rs.getString(2);
            }
            String orderStatus = OrderDAO.lockStatus(conn, orderId);
            buyerId = OrderDAO.buyerOf(conn, orderId);
            if ("cancelled".equals(orderStatus)) throw new OrderException("Order #" + orderId + " was cancelled.");

            String need, newOrder, extra = "";
            switch (action == null ? "" : action) {
                case "accept":  need = "assigned";   newDa = "accepted";   newOrder = null;               extra = ", accepted_at = datetime('now','localtime')"; msg = "Job accepted. Head to the pickup point."; break;
                case "decline": need = "assigned";   newDa = "declined";   newOrder = "processing";       extra = ", failure_reason = ?"; msg = "Job declined. The admin will re-assign it."; break;
                case "pickup":  need = "accepted";   newDa = "picked_up";  newOrder = "picked_up";        extra = ", picked_up_at = datetime('now','localtime')"; msg = "Marked as picked up."; break;
                case "transit": need = "picked_up";  newDa = "in_transit"; newOrder = "out_for_delivery"; msg = "You are out for delivery."; break;
                case "deliver": need = "in_transit"; newDa = "delivered";  newOrder = "delivered";        extra = ", delivered_at = datetime('now','localtime')"; msg = "Delivered! Great job."; break;
                case "fail":    need = null;         newDa = "failed";     newOrder = "processing";       extra = ", failure_reason = ?"; msg = "Delivery marked as failed. The admin has been notified."; break;
                default: throw new OrderException("Unknown action.");
            }
            if (need != null && !need.equals(current)) {
                throw new OrderException("This job is already " + com.stockman.util.Web.statusLabel(current).toLowerCase() + ".");
            }
            if ("fail".equals(action) && !Arrays.asList("accepted", "picked_up", "in_transit").contains(current)) {
                throw new OrderException("Only an active job can be marked as failed.");
            }
            if (("decline".equals(action) || "fail".equals(action)) && (reason == null || reason.trim().isEmpty())) {
                throw new OrderException("Please give a reason.");
            }

            try (PreparedStatement s = conn.prepareStatement("UPDATE delivery_assignments SET status = ?" + extra + " WHERE id = ?")) {
                int i = 1;
                s.setString(i++, newDa);
                if (extra.contains("failure_reason")) s.setString(i++, reason.trim());
                s.setInt(i, assignmentId);
                s.executeUpdate();
            }

            String remark;
            switch (action) {
                case "accept":  remark = "Rider accepted the job"; break;
                case "decline": remark = "Rider declined: " + reason.trim(); break;
                case "fail":    remark = "Delivery failed: " + reason.trim(); break;
                default:        remark = null;
            }
            if (newOrder != null) {
                if ("processing".equals(newOrder)) {
                    try (PreparedStatement s = conn.prepareStatement("UPDATE orders SET status = 'processing', delivery_partner_id = NULL WHERE id = ?")) {
                        s.setInt(1, orderId);
                        s.executeUpdate();
                    }
                } else if ("delivered".equals(newOrder)) {
                    try (PreparedStatement s = conn.prepareStatement(
                            "UPDATE orders SET status = 'delivered', actual_delivery = datetime('now','localtime'), payment_status = 'paid' WHERE id = ?")) {
                        s.setInt(1, orderId);
                        s.executeUpdate();
                    }
                } else {
                    OrderDAO.setStatus(conn, orderId, newOrder);
                }
                OrderDAO.insertHistory(conn, orderId, orderStatus, newOrder, partnerId, remark);
            } else {
                OrderDAO.insertHistory(conn, orderId, orderStatus, orderStatus, partnerId, remark);
            }
            conn.commit();
        } catch (OrderException oe) {
            OrderDAO.rollback(conn);
            throw oe;
        } catch (SQLException e) {
            OrderDAO.rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error while updating the delivery.");
        } finally {
            OrderDAO.close(conn);
        }

        String link = "order?id=" + orderId;
        switch (action) {
            case "pickup":
                notifications.create(buyerId, "Order #" + orderId + " picked up", "Your order is on its way.", "info", link);
                break;
            case "transit":
                notifications.create(buyerId, "Order #" + orderId + " is out for delivery", "It will reach you today.", "info", link);
                break;
            case "deliver":
                notifications.create(buyerId, "Order #" + orderId + " delivered", "Enjoy! You can request a return within 7 days.", "success", link);
                notifications.notifyRole("admin", "Order #" + orderId + " delivered", null, "success", link);
                break;
            case "decline":
            case "fail":
                notifications.notifyRole("admin", "Order #" + orderId + " needs a new rider",
                        ("fail".equals(action) ? "Delivery failed: " : "Rider declined: ") + reason, "warning", "admin/dispatch");
                if ("fail".equals(action)) {
                    notifications.create(buyerId, "Delivery attempt failed for order #" + orderId,
                            "We'll try again soon. Reason: " + reason, "warning", link);
                }
                break;
            default:
        }
        return msg;
    }

    // ------------------------------------------------------------------ helpers

    /** Fills item list and pickup info (seller names/addresses) for each job card. */
    private List<DeliveryAssignment> withDetails(List<DeliveryAssignment> jobs) {
        for (DeliveryAssignment da : jobs) {
            List<OrderItem> items = orderDAO.getOrderItems(da.getOrderId());
            da.setItems(items);
            da.setPickupInfo(pickupInfo(da.getOrderId()));
        }
        return jobs;
    }

    private String pickupInfo(int orderId) {
        StringBuilder sb = new StringBuilder();
        String sql = "SELECT DISTINCT COALESCE(u.full_name,u.username) n, u.phone, u.address_line1, u.city "
                   + "FROM order_items oi JOIN products p ON p.id = oi.product_id JOIN users u ON u.id = p.seller_id WHERE oi.order_id = ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, orderId);
            ResultSet rs = s.executeQuery();
            while (rs.next()) {
                if (sb.length() > 0) sb.append(" | ");
                sb.append(rs.getString("n"));
                String addr = rs.getString("address_line1"), city = rs.getString("city"), phone = rs.getString("phone");
                if (addr != null && !addr.isEmpty()) sb.append(", ").append(addr);
                if (city != null && !city.isEmpty()) sb.append(", ").append(city);
                if (phone != null && !phone.isEmpty()) sb.append(" (").append(phone).append(")");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return sb.toString();
    }

    private List<DeliveryAssignment> list(String sql, Object... params) {
        List<DeliveryAssignment> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) s.setObject(i + 1, params[i]);
            ResultSet rs = s.executeQuery();
            while (rs.next()) out.add(map(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return out;
    }

    private int count(String sql, int partnerId) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, partnerId);
            ResultSet rs = s.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    private DeliveryAssignment map(ResultSet rs) throws SQLException {
        DeliveryAssignment da = new DeliveryAssignment();
        da.setId(rs.getInt("id"));
        da.setOrderId(rs.getInt("order_id"));
        da.setPartnerId(rs.getInt("partner_id"));
        da.setAssignedAt(rs.getTimestamp("assigned_at"));
        da.setAcceptedAt(rs.getTimestamp("accepted_at"));
        da.setPickedUpAt(rs.getTimestamp("picked_up_at"));
        da.setDeliveredAt(rs.getTimestamp("delivered_at"));
        da.setStatus(rs.getString("status"));
        da.setFailureReason(rs.getString("failure_reason"));
        da.setDeliveryProofUrl(rs.getString("delivery_proof_url"));
        da.setOrderAmount(rs.getDouble("order_amount"));
        da.setShippingAddress(rs.getString("shipping_address"));
        da.setCustomerName(rs.getString("customer_name"));
        da.setCustomerPhone(rs.getString("customer_phone"));
        da.setPaymentMethod(rs.getString("payment_method"));
        da.setPaymentStatus(rs.getString("payment_status"));
        da.setOrderStatus(rs.getString("order_status"));
        String pn = rs.getString("partner_name");
        da.setPartnerName(pn != null ? pn : rs.getString("partner_username"));
        da.setPartnerPhone(rs.getString("partner_phone"));
        return da;
    }
}
