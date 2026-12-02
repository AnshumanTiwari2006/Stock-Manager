package com.stockman.dao;

import com.stockman.model.Order;
import com.stockman.model.OrderItem;
import com.stockman.util.Web;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Everything about orders: placing, listing, status changes, cancelling, reports.
 *
 * Order life-cycle:
 *   pending (placed) -> confirmed (a seller started packing) -> processing (all items packed, ready to ship)
 *   -> assigned (rider assigned) -> picked_up -> out_for_delivery -> delivered
 *   Side exits: cancelled (before pickup, stock is restored) and returned (after an approved return).
 */
public class OrderDAO {

    /** Puts the quantities of an order back into stock (params: orderId, orderId). SQLite has no UPDATE ... JOIN. */
    static final String RESTOCK_SQL =
        "UPDATE products SET stock_quantity = stock_quantity + "
      + "(SELECT SUM(oi.quantity) FROM order_items oi WHERE oi.order_id = ? AND oi.product_id = products.id) "
      + "WHERE id IN (SELECT product_id FROM order_items WHERE order_id = ?)";

    private static final String BASE_SELECT =
        "SELECT o.*, u.username AS customer_username, u.full_name AS customer_name, "
      + "dp.full_name AS dp_name, dp.phone AS dp_phone "
      + "FROM orders o "
      + "JOIN users u ON u.id = o.user_id "
      + "LEFT JOIN users dp ON dp.id = o.delivery_partner_id ";

    private final NotificationDAO notifications = new NotificationDAO();

    // =====================================================================
    // PLACE ORDER
    // =====================================================================

    /**
     * Places an order in one transaction. Prices are read from the DATABASE (never from the browser),
     * stock rows are locked, validated and decremented. Returns the new order id.
     */
    public int placeOrder(int userId, Map<Integer, Integer> cart, String shipName, String shipPhone,
                          String shipAddress, String paymentMethod, String notes) throws OrderException {
        if (cart == null || cart.isEmpty()) throw new OrderException("Your cart is empty.");
        if (!"cod".equals(paymentMethod) && !"upi".equals(paymentMethod) && !"card".equals(paymentMethod)) {
            paymentMethod = "cod";
        }

        Connection conn = null;
        int orderId;
        Set<Integer> sellersToNotify = new HashSet<>();
        List<String[]> lowStock = new ArrayList<>(); // {sellerId, productName, stock}

        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            double total = 0;
            List<Object[]> lines = new ArrayList<>(); // {productId, qty, unitPrice}

            try (PreparedStatement lock = conn.prepareStatement(
                    "SELECT id, name, price, discount_percent, stock_quantity, is_active, min_order_qty, max_order_qty, seller_id "
                  + "FROM products WHERE id = ?");
                 PreparedStatement dec = conn.prepareStatement(
                    "UPDATE products SET stock_quantity = stock_quantity - ? WHERE id = ?")) {

                for (Map.Entry<Integer, Integer> e : new TreeMap<>(cart).entrySet()) {
                    int pid = e.getKey(), qty = e.getValue();
                    lock.setInt(1, pid);
                    try (ResultSet rs = lock.executeQuery()) {
                        if (!rs.next() || !rs.getBoolean("is_active")) {
                            throw new OrderException("A product in your cart is no longer available. Please review your cart.");
                        }
                        String name = rs.getString("name");
                        int stock = rs.getInt("stock_quantity");
                        int min = Math.max(1, rs.getInt("min_order_qty"));
                        int max = rs.getInt("max_order_qty") > 0 ? rs.getInt("max_order_qty") : 100;
                        if (qty < min) throw new OrderException("Minimum order quantity for \"" + name + "\" is " + min + ".");
                        if (qty > max) throw new OrderException("You can order at most " + max + " of \"" + name + "\".");
                        if (qty > stock) throw new OrderException("Only " + stock + " left of \"" + name + "\". Please reduce the quantity.");
                        double listPrice = rs.getDouble("price");
                        int disc = Math.max(0, Math.min(90, rs.getInt("discount_percent")));
                        double price = Math.round(listPrice * (100 - disc)) / 100.0;   // price after seller discount
                        total += price * qty;
                        lines.add(new Object[]{pid, qty, price, listPrice, disc});
                        int sellerId = rs.getInt("seller_id");
                        if (sellerId > 0) {
                            sellersToNotify.add(sellerId);
                            if (stock - qty < 10) lowStock.add(new String[]{String.valueOf(sellerId), name, String.valueOf(stock - qty)});
                        }
                    }
                    dec.setInt(1, qty);
                    dec.setInt(2, pid);
                    dec.executeUpdate();
                }
            }

            String sql = "INSERT INTO orders (user_id, total_amount, status, shipping_name, shipping_phone, shipping_address, "
                       + "billing_address, payment_method, payment_status, estimated_delivery, notes) "
                       + "VALUES (?, ?, 'pending', ?, ?, ?, ?, ?, ?, datetime('now','localtime','start of day','+5 day'), ?)";
            try (PreparedStatement st = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                st.setInt(1, userId);
                st.setDouble(2, Math.round(total * 100) / 100.0);
                st.setString(3, shipName);
                st.setString(4, shipPhone);
                st.setString(5, shipAddress);
                st.setString(6, shipAddress);
                st.setString(7, paymentMethod);
                // Online payment is simulated: it is treated as paid immediately.
                st.setString(8, "cod".equals(paymentMethod) ? "pending" : "paid");
                st.setString(9, notes == null || notes.isEmpty() ? null : notes);
                st.executeUpdate();
                try (ResultSet keys = st.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("No order id generated");
                    orderId = keys.getInt(1);
                }
            }

            try (PreparedStatement tr = conn.prepareStatement("UPDATE orders SET tracking_number = ? WHERE id = ?")) {
                tr.setString(1, "SM" + new SimpleDateFormat("yyMMdd").format(new java.util.Date()) + String.format("%05d", orderId));
                tr.setInt(2, orderId);
                tr.executeUpdate();
            }

            try (PreparedStatement it = conn.prepareStatement(
                    "INSERT INTO order_items (order_id, product_id, quantity, unit_price, subtotal, list_price, discount_percent) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                for (Object[] l : lines) {
                    int qty = (Integer) l[1];
                    double price = (Double) l[2];
                    it.setInt(1, orderId);
                    it.setInt(2, (Integer) l[0]);
                    it.setInt(3, qty);
                    it.setDouble(4, price);
                    it.setDouble(5, Math.round(price * qty * 100) / 100.0);
                    it.setDouble(6, (Double) l[3]);
                    it.setInt(7, (Integer) l[4]);
                    it.addBatch();
                }
                it.executeBatch();
            }

            insertHistory(conn, orderId, null, "pending", userId, "Order placed");
            conn.commit();
        } catch (OrderException oe) {
            rollback(conn);
            throw oe;
        } catch (SQLException e) {
            rollback(conn);
            e.printStackTrace();
            throw new OrderException("Your order could not be placed because of a database error. Please try again.");
        } finally {
            close(conn);
        }

        // Notifications happen after commit (a failure here must not undo the order).
        String link = "order?id=" + orderId;
        notifications.create(userId, "Order #" + orderId + " placed",
                "We've received your order. Sellers will pack it shortly.", "success", link);
        for (int sid : sellersToNotify) {
            notifications.create(sid, "New order #" + orderId, "A buyer ordered your products. Please pack them.", "info", link);
        }
        for (String[] ls : lowStock) {
            notifications.create(Integer.parseInt(ls[0]), "Low stock: " + ls[1],
                    "Only " + ls[2] + " left in stock. Consider restocking.", "warning", "products");
        }
        notifications.notifyRole("admin", "New order #" + orderId, "A new order was placed.", "info", link);
        return orderId;
    }

    // =====================================================================
    // READ
    // =====================================================================

    /** Orders for one buyer (buyerId), or all orders (null), optional status filter and search text. */
    public List<Order> getOrders(Integer buyerId, String status, String search) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (buyerId != null) { sql.append("AND o.user_id = ? "); params.add(buyerId); }
        if (status != null && !status.isEmpty()) {
            if ("active".equals(status)) {
                sql.append("AND o.status NOT IN ('delivered','cancelled','returned') ");
            } else if ("shipping".equals(status)) {
                sql.append("AND o.status IN ('assigned','picked_up','in_transit','out_for_delivery') ");
            } else { sql.append("AND o.status = ? "); params.add(status); }
        }
        if (search != null && !search.isEmpty()) {
            sql.append("AND (CAST(o.id AS TEXT) = ? OR u.username LIKE ? OR u.full_name LIKE ? OR o.shipping_name LIKE ? OR o.tracking_number LIKE ?) ");
            String like = "%" + search + "%";
            params.add(search.replace("#", "").replace("ORD-", "")); params.add(like); params.add(like); params.add(like); params.add(like);
        }
        sql.append("ORDER BY o.order_date DESC, o.id DESC");
        return query(sql.toString(), params);
    }

    /** Backwards-compatible overload. sellerId != null returns that seller's orders. */
    public List<Order> getOrders(Integer buyerId, Integer sellerId) {
        if (sellerId != null) return getSellerOrders(sellerId, null);
        return getOrders(buyerId, null, null);
    }

    /**
     * Orders that contain at least one product of this seller, with the seller's own
     * subtotal / item count and whether the seller has packed all of their items.
     * group: null=all, "topack", "ready", "shipping", "delivered", "cancelled"
     */
    public List<Order> getSellerOrders(int sellerId, String group) {
        StringBuilder sql = new StringBuilder(
            "SELECT o.*, u.username AS customer_username, u.full_name AS customer_name, "
          + "dp.full_name AS dp_name, dp.phone AS dp_phone, "
          + "s.seller_subtotal, s.seller_items, s.unpacked "
          + "FROM orders o "
          + "JOIN users u ON u.id = o.user_id "
          + "LEFT JOIN users dp ON dp.id = o.delivery_partner_id "
          + "JOIN (SELECT oi.order_id, SUM(oi.subtotal) AS seller_subtotal, SUM(oi.quantity) AS seller_items, "
          + "      SUM(CASE WHEN oi.packed_at IS NULL THEN 1 ELSE 0 END) AS unpacked "
          + "      FROM order_items oi JOIN products p ON p.id = oi.product_id "
          + "      WHERE p.seller_id = ? GROUP BY oi.order_id) s ON s.order_id = o.id WHERE 1=1 ");
        if ("topack".equals(group)) sql.append("AND o.status IN ('pending','confirmed') AND s.unpacked > 0 ");
        else if ("ready".equals(group)) sql.append("AND ((o.status IN ('pending','confirmed') AND s.unpacked = 0) OR o.status = 'processing') ");
        else if ("shipping".equals(group)) sql.append("AND o.status IN ('assigned','picked_up','in_transit','out_for_delivery') ");
        else if ("delivered".equals(group)) sql.append("AND o.status = 'delivered' ");
        else if ("cancelled".equals(group)) sql.append("AND o.status IN ('cancelled','returned') ");
        sql.append("ORDER BY o.order_date DESC, o.id DESC");

        List<Order> orders = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setInt(1, sellerId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Order o = mapOrder(rs);
                o.setSellerSubtotal(rs.getDouble("seller_subtotal"));
                o.setSellerItemCount(rs.getInt("seller_items"));
                o.setSellerPacked(rs.getInt("unpacked") == 0);
                orders.add(o);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }

    public Order getOrderById(int orderId) {
        List<Order> list = query(BASE_SELECT + "WHERE o.id = ?", Collections.singletonList(orderId));
        if (list.isEmpty()) return null;
        Order order = list.get(0);
        order.setItems(getOrderItems(orderId));
        return order;
    }

    public List<OrderItem> getOrderItems(int orderId) {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT oi.*, p.name AS product_name, p.sku AS product_sku, p.seller_id, c.name AS cat_name, "
                   + "s.full_name AS seller_name, s.username AS seller_username "
                   + "FROM order_items oi "
                   + "JOIN products p ON p.id = oi.product_id "
                   + "LEFT JOIN categories c ON c.id = p.category_id "
                   + "LEFT JOIN users s ON s.id = p.seller_id "
                   + "WHERE oi.order_id = ? ORDER BY oi.id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                OrderItem item = new OrderItem();
                item.setId(rs.getInt("id"));
                item.setOrderId(rs.getInt("order_id"));
                item.setProductId(rs.getInt("product_id"));
                item.setProductName(rs.getString("product_name"));
                item.setProductSku(rs.getString("product_sku"));
                item.setCategoryName(rs.getString("cat_name"));
                item.setQuantity(rs.getInt("quantity"));
                item.setUnitPrice(rs.getDouble("unit_price"));
                item.setSubtotal(rs.getDouble("subtotal"));
                item.setSellerId(rs.getInt("seller_id"));
                String sn = rs.getString("seller_name");
                item.setSellerName(sn != null ? sn : rs.getString("seller_username"));
                item.setPackedAt(rs.getTimestamp("packed_at"));
                item.setListPrice(rs.getDouble("list_price"));
                item.setDiscountPercent(rs.getInt("discount_percent"));
                items.add(item);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return items;
    }

    /** True if this seller has at least one product in the order. */
    public boolean sellerHasItems(int orderId, int sellerId) {
        String sql = "SELECT 1 FROM order_items oi JOIN products p ON p.id = oi.product_id WHERE oi.order_id = ? AND p.seller_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection(); PreparedStatement s = conn.prepareStatement(sql)) {
            s.setInt(1, orderId);
            s.setInt(2, sellerId);
            return s.executeQuery().next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, Object>> getStatusHistory(int orderId) {
        List<Map<String, Object>> history = new ArrayList<>();
        String sql = "SELECT osh.*, u.username AS changed_by_name, u.role AS changed_by_role "
                   + "FROM order_status_history osh LEFT JOIN users u ON u.id = osh.changed_by "
                   + "WHERE osh.order_id = ? ORDER BY osh.changed_at ASC, osh.id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("oldStatus", rs.getString("old_status"));
                e.put("newStatus", rs.getString("new_status"));
                e.put("changedBy", rs.getString("changed_by_name"));
                e.put("changedByRole", rs.getString("changed_by_role"));
                e.put("changedAt", rs.getTimestamp("changed_at"));
                e.put("remarks", rs.getString("remarks"));
                history.add(e);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history;
    }

    // =====================================================================
    // STATUS CHANGES
    // =====================================================================

    /** Seller marks all of THEIR items in an order as packed. Moves the order forward automatically. */
    public String markSellerItemsPacked(int orderId, int sellerId) throws OrderException {
        Connection conn = null;
        String result;
        boolean nowReady = false;
        int buyerId;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String status = lockStatus(conn, orderId);
            buyerId = buyerOf(conn, orderId);
            if (!"pending".equals(status) && !"confirmed".equals(status)) {
                throw new OrderException("Order #" + orderId + " is already " + Web.statusLabel(status).toLowerCase() + ".");
            }
            int n;
            try (PreparedStatement s = conn.prepareStatement(
                    "UPDATE order_items SET packed_at = datetime('now','localtime') "
                  + "WHERE order_id = ? AND product_id IN (SELECT id FROM products WHERE seller_id = ?) AND packed_at IS NULL")) {
                s.setInt(1, orderId);
                s.setInt(2, sellerId);
                n = s.executeUpdate();
            }
            if (n == 0) throw new OrderException("Nothing left for you to pack in order #" + orderId + ".");

            int remaining;
            try (PreparedStatement s = conn.prepareStatement(
                    "SELECT COUNT(*) FROM order_items WHERE order_id = ? AND packed_at IS NULL")) {
                s.setInt(1, orderId);
                ResultSet rs = s.executeQuery();
                rs.next();
                remaining = rs.getInt(1);
            }
            if (remaining == 0) {
                setStatus(conn, orderId, "processing");
                insertHistory(conn, orderId, status, "processing", sellerId, "All items packed - ready to ship");
                nowReady = true;
                result = "Packed. Order #" + orderId + " is now ready for dispatch.";
            } else {
                if ("pending".equals(status)) {
                    setStatus(conn, orderId, "confirmed");
                    insertHistory(conn, orderId, status, "confirmed", sellerId, "Seller packed their items");
                } else {
                    insertHistory(conn, orderId, status, status, sellerId, "Seller packed their items (waiting for other sellers)");
                }
                result = "Your items are packed. Waiting for other sellers in this order.";
            }
            conn.commit();
        } catch (OrderException oe) {
            rollback(conn);
            throw oe;
        } catch (SQLException e) {
            rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error while packing the order.");
        } finally {
            close(conn);
        }
        if (nowReady) {
            notifications.create(buyerId, "Order #" + orderId + " packed", "Your order is packed and will be shipped soon.", "info", "order?id=" + orderId);
            notifications.notifyRole("admin", "Order #" + orderId + " ready to ship", "Assign a delivery partner.", "warning", "admin/dispatch");
        }
        return result;
    }

    /** Admin: mark every item packed and the order ready to ship. */
    public void adminMarkReady(int orderId, int adminId) throws OrderException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String status = lockStatus(conn, orderId);
            if (!"pending".equals(status) && !"confirmed".equals(status)) {
                throw new OrderException("Only placed or confirmed orders can be marked ready.");
            }
            try (PreparedStatement s = conn.prepareStatement(
                    "UPDATE order_items SET packed_at = datetime('now','localtime') WHERE order_id = ? AND packed_at IS NULL")) {
                s.setInt(1, orderId);
                s.executeUpdate();
            }
            setStatus(conn, orderId, "processing");
            insertHistory(conn, orderId, status, "processing", adminId, "Marked ready to ship by admin");
            conn.commit();
        } catch (OrderException oe) {
            rollback(conn);
            throw oe;
        } catch (SQLException e) {
            rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error.");
        } finally {
            close(conn);
        }
    }

    /**
     * Cancels an order, puts the stock back, refunds if prepaid, and closes any open delivery job.
     * byAdmin=false (buyer) is only allowed before a rider is assigned.
     */
    public void cancelOrder(int orderId, int byUserId, boolean byAdmin, String reason) throws OrderException {
        Connection conn = null;
        int buyerId;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String status = lockStatus(conn, orderId);
            buyerId = buyerOf(conn, orderId);
            if (!byAdmin && buyerId != byUserId) throw new OrderException("You can only cancel your own orders.");
            List<String> allowed = byAdmin
                    ? Arrays.asList("pending", "confirmed", "processing", "assigned")
                    : Arrays.asList("pending", "confirmed", "processing");
            if (!allowed.contains(status)) {
                throw new OrderException(byAdmin
                        ? "This order can no longer be cancelled (it is " + Web.statusLabel(status).toLowerCase() + ")."
                        : "This order can no longer be cancelled because it has already been handed to a delivery partner.");
            }
            try (PreparedStatement s = conn.prepareStatement(
                    RESTOCK_SQL)) {
                s.setInt(1, orderId);
                s.setInt(2, orderId);
                s.executeUpdate();
            }
            try (PreparedStatement s = conn.prepareStatement(
                    "UPDATE orders SET status = 'cancelled', cancelled_reason = ?, cancelled_at = datetime('now','localtime'), "
                  + "delivery_partner_id = NULL, "
                  + "payment_status = CASE WHEN payment_status = 'paid' THEN 'refunded' ELSE payment_status END WHERE id = ?")) {
                s.setString(1, reason == null || reason.isEmpty() ? (byAdmin ? "Cancelled by admin" : "Cancelled by buyer") : reason);
                s.setInt(2, orderId);
                s.executeUpdate();
            }
            try (PreparedStatement s = conn.prepareStatement(
                    "UPDATE delivery_assignments SET status = 'failed', failure_reason = 'Order cancelled' "
                  + "WHERE order_id = ? AND status IN ('assigned','accepted')")) {
                s.setInt(1, orderId);
                s.executeUpdate();
            }
            insertHistory(conn, orderId, status, "cancelled", byUserId, reason == null || reason.isEmpty() ? "Cancelled" : reason);
            conn.commit();
        } catch (OrderException oe) {
            rollback(conn);
            throw oe;
        } catch (SQLException e) {
            rollback(conn);
            e.printStackTrace();
            throw new OrderException("Database error while cancelling.");
        } finally {
            close(conn);
        }
        String link = "order?id=" + orderId;
        if (byAdmin) notifications.create(buyerId, "Order #" + orderId + " cancelled", reason, "danger", link);
        for (int sid : sellersOf(orderId)) {
            notifications.create(sid, "Order #" + orderId + " cancelled", "Stock has been returned to your inventory.", "warning", link);
        }
        if (!byAdmin) notifications.notifyRole("admin", "Order #" + orderId + " cancelled by buyer", reason, "warning", link);
    }

    /** Admin override: set any status with a remark (used for corrections). */
    public boolean adminSetStatus(int orderId, String newStatus, int adminId, String remarks) {
        List<String> valid = Arrays.asList("pending", "confirmed", "processing", "assigned", "picked_up",
                "out_for_delivery", "delivered", "returned");
        if (!valid.contains(newStatus)) return false;
        Connection conn = null;
        int buyerId;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
            String old = lockStatus(conn, orderId);
            buyerId = buyerOf(conn, orderId);
            if ("cancelled".equals(old)) { conn.rollback(); return false; }
            setStatus(conn, orderId, newStatus);
            if ("delivered".equals(newStatus)) {
                try (PreparedStatement s = conn.prepareStatement(
                        "UPDATE orders SET actual_delivery = COALESCE(actual_delivery, datetime('now','localtime')), payment_status = 'paid' WHERE id = ?")) {
                    s.setInt(1, orderId);
                    s.executeUpdate();
                }
            }
            insertHistory(conn, orderId, old, newStatus, adminId,
                    (remarks == null || remarks.isEmpty()) ? "Status changed by admin" : remarks);
            conn.commit();
        } catch (SQLException | OrderException e) {
            rollback(conn);
            e.printStackTrace();
            return false;
        } finally {
            close(conn);
        }
        notifications.create(buyerId, "Order #" + orderId + ": " + Web.statusLabel(newStatus),
                remarks, "info", "order?id=" + orderId);
        return true;
    }

    // =====================================================================
    // COUNTS & REPORTS
    // =====================================================================

    public Map<String, Integer> countsByStatus() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String s : new String[]{"pending", "confirmed", "processing", "assigned", "picked_up", "out_for_delivery", "delivered", "cancelled", "returned"}) m.put(s, 0);
        try (Connection c = DBConnection.getConnection();
             PreparedStatement s = c.prepareStatement("SELECT status, COUNT(*) FROM orders GROUP BY status");
             ResultSet rs = s.executeQuery()) {
            while (rs.next()) {
                String st = rs.getString(1);
                if ("in_transit".equals(st)) st = "out_for_delivery";
                m.merge(st, rs.getInt(2), Integer::sum);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return m;
    }

    public int countAll() { return scalarInt("SELECT COUNT(*) FROM orders"); }

    public int countByStatus(String status) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement("SELECT COUNT(*) FROM orders WHERE status = ?")) {
            s.setString(1, status);
            ResultSet rs = s.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    public double getTotalRevenue() {
        return scalarDouble("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE status NOT IN ('cancelled', 'returned')");
    }

    public double getRevenueForSeller(int sellerId) {
        String sql = "SELECT COALESCE(SUM(oi.subtotal), 0) FROM order_items oi JOIN orders o ON o.id = oi.order_id "
                   + "JOIN products p ON p.id = oi.product_id WHERE p.seller_id = ? AND o.status NOT IN ('cancelled', 'returned')";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, sellerId);
            ResultSet rs = s.executeQuery();
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** Revenue per day for the last N days (oldest first). sellerId null = whole store. */
    public List<Object[]> dailySales(int days, Integer sellerId) {
        Map<String, Object[]> byDay = new LinkedHashMap<>();
        SimpleDateFormat key = new SimpleDateFormat("yyyy-MM-dd");
        SimpleDateFormat label = new SimpleDateFormat("dd MMM");
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -(days - 1));
        for (int i = 0; i < days; i++) {
            byDay.put(key.format(cal.getTime()), new Object[]{label.format(cal.getTime()), 0.0, 0});
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        String sql = sellerId == null
            ? "SELECT date(order_date) d, SUM(total_amount), COUNT(*) FROM orders "
            + "WHERE status NOT IN ('cancelled','returned') AND order_date >= date('now','localtime', ?) GROUP BY date(order_date)"
            : "SELECT date(o.order_date) d, SUM(oi.subtotal), COUNT(DISTINCT o.id) FROM orders o "
            + "JOIN order_items oi ON oi.order_id = o.id JOIN products p ON p.id = oi.product_id "
            + "WHERE p.seller_id = ? AND o.status NOT IN ('cancelled','returned') AND o.order_date >= date('now','localtime', ?) "
            + "GROUP BY date(o.order_date)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            String off = "-" + (days - 1) + " day";
            if (sellerId == null) s.setString(1, off);
            else { s.setInt(1, sellerId); s.setString(2, off); }
            ResultSet rs = s.executeQuery();
            while (rs.next()) {
                Object[] row = byDay.get(rs.getString(1));
                if (row != null) { row[1] = rs.getDouble(2); row[2] = rs.getInt(3); }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new ArrayList<>(byDay.values());
    }

    /** Best-selling products: {name, unitsSold, revenue, sellerName}. sellerId null = all sellers. */
    public List<Object[]> topProducts(int limit, Integer sellerId) {
        String sql = "SELECT p.name, SUM(oi.quantity) units, SUM(oi.subtotal) revenue, COALESCE(u.full_name, u.username) seller "
                   + "FROM order_items oi JOIN orders o ON o.id = oi.order_id JOIN products p ON p.id = oi.product_id "
                   + "LEFT JOIN users u ON u.id = p.seller_id "
                   + "WHERE o.status NOT IN ('cancelled','returned') " + (sellerId != null ? "AND p.seller_id = ? " : "")
                   + "GROUP BY p.id, p.name, u.full_name, u.username ORDER BY revenue DESC LIMIT ?";
        List<Object[]> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql)) {
            int i = 1;
            if (sellerId != null) s.setInt(i++, sellerId);
            s.setInt(i, limit);
            ResultSet rs = s.executeQuery();
            while (rs.next()) list.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getDouble(3), rs.getString(4)});
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Revenue per seller: {sellerName, orders, units, revenue}. */
    public List<Object[]> revenueBySeller() {
        String sql = "SELECT COALESCE(u.full_name, u.username), COUNT(DISTINCT o.id), SUM(oi.quantity), SUM(oi.subtotal) "
                   + "FROM order_items oi JOIN orders o ON o.id = oi.order_id JOIN products p ON p.id = oi.product_id "
                   + "JOIN users u ON u.id = p.seller_id WHERE o.status NOT IN ('cancelled','returned') "
                   + "GROUP BY u.id, u.full_name, u.username ORDER BY 4 DESC";
        List<Object[]> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql); ResultSet rs = s.executeQuery()) {
            while (rs.next()) list.add(new Object[]{rs.getString(1), rs.getInt(2), rs.getInt(3), rs.getDouble(4)});
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Order> getRecentOrders(int limit) {
        return query(BASE_SELECT + "ORDER BY o.order_date DESC, o.id DESC LIMIT ?", Collections.singletonList(limit));
    }

    // =====================================================================
    // helpers (package-visible ones are reused by DeliveryDAO / ReturnDAO)
    // =====================================================================

    static void insertHistory(Connection conn, int orderId, String oldStatus, String newStatus, Integer by, String remarks) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement(
                "INSERT INTO order_status_history (order_id, old_status, new_status, changed_by, remarks) VALUES (?, ?, ?, ?, ?)")) {
            s.setInt(1, orderId);
            s.setString(2, oldStatus);
            s.setString(3, newStatus);
            if (by == null) s.setNull(4, Types.INTEGER); else s.setInt(4, by);
            s.setString(5, remarks);
            s.executeUpdate();
        }
    }

    static String lockStatus(Connection conn, int orderId) throws SQLException, OrderException {
        try (PreparedStatement s = conn.prepareStatement("SELECT status FROM orders WHERE id = ?")) {
            s.setInt(1, orderId);
            ResultSet rs = s.executeQuery();
            if (!rs.next()) throw new OrderException("Order #" + orderId + " not found.");
            return rs.getString(1);
        }
    }

    static void setStatus(Connection conn, int orderId, String status) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement("UPDATE orders SET status = ? WHERE id = ?")) {
            s.setString(1, status);
            s.setInt(2, orderId);
            s.executeUpdate();
        }
    }

    static int buyerOf(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement s = conn.prepareStatement("SELECT user_id FROM orders WHERE id = ?")) {
            s.setInt(1, orderId);
            ResultSet rs = s.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public List<Integer> sellersOf(int orderId) {
        List<Integer> ids = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(
                "SELECT DISTINCT p.seller_id FROM order_items oi JOIN products p ON p.id = oi.product_id "
              + "WHERE oi.order_id = ? AND p.seller_id IS NOT NULL")) {
            s.setInt(1, orderId);
            ResultSet rs = s.executeQuery();
            while (rs.next()) ids.add(rs.getInt(1));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ids;
    }

    static void rollback(Connection c) {
        if (c != null) try { c.rollback(); } catch (SQLException ignored) {}
    }

    static void close(Connection c) {
        if (c != null) try { c.setAutoCommit(true); c.close(); } catch (SQLException ignored) {}
    }

    private List<Order> query(String sql, List<?> params) {
        List<Order> orders = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) orders.add(mapOrder(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return orders;
    }

    private int scalarInt(String sql) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql); ResultSet rs = s.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    private double scalarDouble(String sql) {
        try (Connection c = DBConnection.getConnection(); PreparedStatement s = c.prepareStatement(sql); ResultSet rs = s.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        }
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order order = new Order();
        order.setId(rs.getInt("id"));
        order.setUserId(rs.getInt("user_id"));
        order.setTotalAmount(rs.getDouble("total_amount"));
        String st = rs.getString("status");
        order.setStatus("in_transit".equals(st) ? "out_for_delivery" : st);
        order.setShippingName(rs.getString("shipping_name"));
        order.setShippingPhone(rs.getString("shipping_phone"));
        order.setShippingAddress(rs.getString("shipping_address"));
        order.setBillingAddress(rs.getString("billing_address"));
        order.setPaymentMethod(rs.getString("payment_method"));
        order.setPaymentStatus(rs.getString("payment_status"));
        order.setDeliveryPartnerId(rs.getInt("delivery_partner_id"));
        order.setTrackingNumber(rs.getString("tracking_number"));
        order.setEstimatedDelivery(rs.getDate("estimated_delivery"));
        order.setActualDelivery(rs.getTimestamp("actual_delivery"));
        order.setNotes(rs.getString("notes"));
        order.setCancelledReason(rs.getString("cancelled_reason"));
        order.setCancelledAt(rs.getTimestamp("cancelled_at"));
        order.setOrderDate(rs.getTimestamp("order_date"));
        order.setUpdatedAt(rs.getTimestamp("updated_at"));
        try { order.setCustomerUsername(rs.getString("customer_username")); } catch (SQLException ignored) {}
        try { order.setCustomerName(rs.getString("customer_name")); } catch (SQLException ignored) {}
        try { order.setDeliveryPartnerName(rs.getString("dp_name")); } catch (SQLException ignored) {}
        try { order.setDeliveryPartnerPhone(rs.getString("dp_phone")); } catch (SQLException ignored) {}
        return order;
    }
}
