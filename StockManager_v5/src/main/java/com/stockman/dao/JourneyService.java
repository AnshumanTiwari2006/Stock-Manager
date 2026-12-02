package com.stockman.dao;

import com.stockman.model.DeliveryAssignment;
import com.stockman.model.Order;
import com.stockman.model.OrderItem;
import com.stockman.model.User;
import com.stockman.util.DateUtil;
import com.stockman.util.Web;

import java.sql.Timestamp;
import java.util.*;

/**
 * Builds the end-to-end "journey" of one order: every stage from the seller's listing
 * (with discount) to the doorstep, who did each step and when, and what each portal
 * (buyer / seller / admin / rider) is showing right now.
 *
 * Also contains the SIMULATOR step: moves an order forward by exactly one real step,
 * acting as the correct person (seller packs, admin dispatches, rider delivers).
 */
public class JourneyService {

    private final OrderDAO orderDAO = new OrderDAO();
    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final UserDAO userDAO = new UserDAO();

    public static final String[][] STAGES = {
        {"listed",     "Listed by seller",      "seller"},
        {"ordered",    "Order placed",          "client"},
        {"packed",     "Packed by seller",      "seller"},
        {"dispatched", "Rider assigned",        "admin"},
        {"accepted",   "Rider accepted",        "delivery_partner"},
        {"picked",     "Picked up from seller", "delivery_partner"},
        {"ofd",        "Out for delivery",      "delivery_partner"},
        {"delivered",  "Delivered",             "delivery_partner"},
    };

    /** Index of the stage that is happening now (8 = everything done). */
    public static int currentStage(String orderStatus, String assignmentStatus) {
        switch (orderStatus) {
            case "pending": case "confirmed": return 2;
            case "processing": return 3;
            case "assigned": return "accepted".equals(assignmentStatus) ? 5 : 4;
            case "picked_up": return 6;
            case "in_transit": case "out_for_delivery": return 7;
            case "delivered": case "returned": return 8;
            default: return -1;   // cancelled
        }
    }

    /** 0-100: where the rider icon sits on the route strip. */
    public static int progress(int stage) {
        switch (stage) {
            case 2: return 0;
            case 3: return 0;
            case 4: return 6;
            case 5: return 18;
            case 6: return 36;
            case 7: return 62;
            case 8: return 100;
            default: return 0;
        }
    }

    public Map<String, Object> build(int orderId) {
        Order o = orderDAO.getOrderById(orderId);
        if (o == null) return null;
        List<DeliveryAssignment> attempts = deliveryDAO.getAssignmentsForOrder(orderId);
        DeliveryAssignment active = null, last = null;
        for (DeliveryAssignment a : attempts) {
            last = a;
            if (Arrays.asList("assigned", "accepted", "picked_up", "in_transit", "delivered").contains(a.getStatus())) active = a;
        }
        List<Map<String, Object>> history = orderDAO.getStatusHistory(orderId);
        String st = o.getStatus();
        int cur = currentStage(st, active == null ? null : active.getStatus());
        boolean cancelled = "cancelled".equals(st);

        // ---------- sellers ----------
        Map<Integer, Map<String, Object>> sellers = new LinkedHashMap<>();
        Timestamp lastPacked = null;
        boolean allPacked = true;
        List<Map<String, Object>> items = new ArrayList<>();
        double listTotal = 0;
        for (OrderItem it : o.getItems()) {
            Map<String, Object> s = sellers.get(it.getSellerId());
            if (s == null) {
                User su = userDAO.getUserById(it.getSellerId());
                s = new LinkedHashMap<>();
                s.put("name", it.getSellerName());
                s.put("city", su == null ? "" : Web.orEmpty(su.getCity(), ""));
                s.put("address", su == null ? "" : Web.orEmpty(su.getAddressLine1(), "") + (su.getCity() != null ? ", " + su.getCity() : ""));
                s.put("packed", Boolean.TRUE);
                s.put("packedAt", null);
                sellers.put(it.getSellerId(), s);
            }
            if (!it.isPacked()) { s.put("packed", Boolean.FALSE); allPacked = false; }
            else {
                s.put("packedAt", DateUtil.formatDateTime(it.getPackedAt()));
                if (lastPacked == null || it.getPackedAt().after(lastPacked)) lastPacked = it.getPackedAt();
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", it.getProductName());
            m.put("qty", it.getQuantity());
            m.put("listPrice", Web.money(it.getListPrice()));
            m.put("unitPrice", Web.money(it.getUnitPrice()));
            m.put("discount", it.getDiscountPercent());
            m.put("subtotal", Web.money(it.getSubtotal()));
            m.put("seller", it.getSellerName());
            m.put("packed", it.isPacked());
            items.add(m);
            listTotal += it.getListPrice() * it.getQuantity();
        }
        double saved = Math.max(0, listTotal - o.getTotalAmount());

        // ---------- times from history ----------
        String ofdTime = null, placedBy = Web.orEmpty(o.getCustomerName(), o.getCustomerUsername());
        for (Map<String, Object> h : history) {
            if ("out_for_delivery".equals(h.get("newStatus")) || "in_transit".equals(h.get("newStatus"))) ofdTime = DateUtil.formatDateTime((Timestamp) h.get("changedAt"));
        }
        String riderName = active != null ? active.getPartnerName() : (last != null ? last.getPartnerName() : null);

        // ---------- stages ----------
        List<Map<String, Object>> stages = new ArrayList<>();
        for (int i = 0; i < STAGES.length; i++) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("key", STAGES[i][0]);
            s.put("title", STAGES[i][1]);
            s.put("role", STAGES[i][2]);
            s.put("roleLabel", Web.roleLabel(STAGES[i][2]));
            String state = cancelled ? (i <= 1 ? "done" : "cancelled") : (i < cur ? "done" : (i == cur ? "current" : "todo"));
            s.put("state", state);
            String who = null, time = null, detail = null;
            switch (STAGES[i][0]) {
                case "listed":
                    List<String> names = new ArrayList<>();
                    for (Map<String, Object> sm : sellers.values()) names.add((String) sm.get("name"));
                    who = String.join(", ", names);
                    int discounted = 0;
                    for (OrderItem it : o.getItems()) if (it.getDiscountPercent() > 0) discounted++;
                    detail = o.getItems().size() + " product(s)" + (discounted > 0 ? ", " + discounted + " on discount, buyer saved " + Web.money(saved) : ", no discount");
                    break;
                case "ordered":
                    who = placedBy;
                    time = DateUtil.formatDateTime(o.getOrderDate());
                    detail = Web.money(o.getTotalAmount()) + " · " + ("cod".equals(o.getPaymentMethod()) ? "Cash on delivery" : Web.orEmpty(o.getPaymentMethod(), "").toUpperCase() + " (paid)");
                    break;
                case "packed":
                    int done = 0;
                    for (Map<String, Object> sm : sellers.values()) if (Boolean.TRUE.equals(sm.get("packed"))) done++;
                    who = done + " of " + sellers.size() + " seller(s) packed";
                    time = allPacked && lastPacked != null ? DateUtil.formatDateTime(lastPacked) : null;
                    detail = allPacked ? "Parcel labelled with order #" + o.getId() : "Waiting for the seller to pack";
                    break;
                case "dispatched":
                    if (active != null) { who = "Admin → " + active.getPartnerName(); time = DateUtil.formatDateTime(active.getAssignedAt()); }
                    detail = active != null ? "Job sent to the rider's portal" : "Admin picks a rider on the Dispatch page";
                    break;
                case "accepted":
                    if (active != null && active.getAcceptedAt() != null) { who = active.getPartnerName(); time = DateUtil.formatDateTime(active.getAcceptedAt()); }
                    detail = "Rider heads to the seller";
                    break;
                case "picked":
                    if (active != null && active.getPickedUpAt() != null) { who = active.getPartnerName(); time = DateUtil.formatDateTime(active.getPickedUpAt()); }
                    detail = sellers.size() == 1 ? "From " + sellers.values().iterator().next().get("address") : "From " + sellers.size() + " sellers";
                    break;
                case "ofd":
                    if (i <= cur && active != null) { who = active.getPartnerName(); time = ofdTime; }
                    detail = "To " + Web.orEmpty(o.getShippingAddress(), "the buyer");
                    break;
                case "delivered":
                    if (o.getActualDelivery() != null) { who = active != null ? active.getPartnerName() : riderName; time = DateUtil.formatDateTime(o.getActualDelivery()); }
                    detail = "cod".equals(o.getPaymentMethod()) ? "Cash " + Web.money(o.getTotalAmount()) + " collected at the door" : "Prepaid, handed over";
                    break;
                default:
            }
            s.put("who", who);
            s.put("time", time);
            s.put("detail", detail);
            stages.add(s);
        }

        // ---------- what each portal shows right now ----------
        Map<String, Object> views = new LinkedHashMap<>();
        views.put("client", buyerView(o, cur, cancelled));
        views.put("seller", sellerView(o, cur, cancelled, allPacked));
        views.put("admin", adminView(o, cur, cancelled));
        views.put("delivery_partner", riderView(o, cur, cancelled, active));

        // ---------- events ----------
        List<Map<String, Object>> events = new ArrayList<>();
        for (Map<String, Object> h : history) {
            Map<String, Object> e = new LinkedHashMap<>();
            String ns = (String) h.get("newStatus"), os = (String) h.get("oldStatus");
            e.put("time", DateUtil.formatDateTime((Timestamp) h.get("changedAt")));
            e.put("title", os != null && os.equals(ns) ? "Update" : Web.statusLabel(ns));
            e.put("role", h.get("changedByRole"));
            e.put("roleLabel", Web.roleLabel((String) h.get("changedByRole")));
            e.put("by", h.get("changedBy"));
            e.put("note", h.get("remarks"));
            events.add(e);
        }
        Collections.reverse(events);

        List<Map<String, Object>> riderAttempts = new ArrayList<>();
        for (DeliveryAssignment a : attempts) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rider", a.getPartnerName());
            m.put("status", Web.statusLabel(a.getStatus()));
            m.put("reason", a.getFailureReason());
            riderAttempts.add(m);
        }

        Map<String, Object> j = new LinkedHashMap<>();
        j.put("id", o.getId());
        j.put("status", st);
        j.put("statusLabel", Web.statusLabel(st));
        j.put("tracking", o.getTrackingNumber());
        j.put("total", Web.money(o.getTotalAmount()));
        j.put("saved", saved > 0 ? Web.money(saved) : null);
        j.put("cod", "cod".equals(o.getPaymentMethod()) && !"paid".equals(o.getPaymentStatus()) ? Web.money(o.getTotalAmount()) : null);
        j.put("buyer", placedBy);
        j.put("buyerCity", cityOf(o.getShippingAddress()));
        j.put("address", o.getShippingAddress());
        j.put("sellers", new ArrayList<>(sellers.values()));
        j.put("rider", riderName);
        j.put("stage", cur);
        j.put("progress", progress(cur));
        j.put("moving", cur == 7 || cur == 5);
        j.put("finished", cur == 8 || cancelled);
        j.put("cancelled", cancelled);
        j.put("cancelReason", o.getCancelledReason());
        j.put("returned", "returned".equals(st));
        j.put("stages", stages);
        j.put("items", items);
        j.put("views", views);
        j.put("events", events);
        j.put("attempts", riderAttempts);
        return j;
    }

    private static String cityOf(String address) {
        if (address == null) return "";
        String[] parts = address.split(",");
        return parts.length >= 2 ? parts[parts.length - 2].trim() : address;
    }

    private Map<String, Object> view(String page, String text, String action) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("page", page);
        m.put("text", text);
        m.put("action", action);
        return m;
    }

    private Map<String, Object> buyerView(Order o, int cur, boolean cancelled) {
        if (cancelled) return view("My orders", "Order shows as Cancelled. Any prepaid amount is refunded.", null);
        switch (cur) {
            case 2: return view("My orders → Order #" + o.getId(), "Status \"Placed\". The buyer can still cancel.", "Cancel order");
            case 3: return view("My orders → Order #" + o.getId(), "\"Packed, ready to ship\". Can still cancel until a rider is assigned.", "Cancel order");
            case 4: case 5: return view("My orders → Order #" + o.getId(), "\"Rider assigned\". Sees the rider's name and phone number.", null);
            case 6: return view("Notifications", "\"Order picked up, on its way\"", null);
            case 7: return view("Notifications", "\"Out for delivery, reaches you today\"", null);
            default: return view("My orders → Order #" + o.getId(), "\"Delivered\". 7-day return button is available.", "Request return");
        }
    }

    private Map<String, Object> sellerView(Order o, int cur, boolean cancelled, boolean allPacked) {
        if (cancelled) return view("Orders to send → Cancelled", "Stock was automatically put back into inventory.", null);
        if (cur == 2) return view("Orders to send → To pack", allPacked ? "Their part is packed, waiting for other sellers." : "Order is in the \"To pack\" queue with buyer's address.", allPacked ? null : "Mark packed");
        if (cur == 3) return view("Orders to send → Packed, waiting for pickup", "Parcel is ready, waiting for a rider.", null);
        if (cur < 8) return view("Orders to send → On the way", "Sees the rider's name; sale counts towards revenue.", null);
        return view("Seller dashboard", "Sale appears in sales chart and best sellers.", null);
    }

    private Map<String, Object> adminView(Order o, int cur, boolean cancelled) {
        if (cancelled) return view("All orders → Cancelled", "Order is closed. Shown in reports.", null);
        switch (cur) {
            case 2: return view("Overview → Waiting for sellers to pack", "Admin can \"Mark packed & ready\" if a seller is slow.", "Mark ready");
            case 3: return view("Dispatch → Ready to ship", "Picks a rider (same city listed first).", "Assign rider");
            case 4: case 5: case 6: case 7: return view("Dispatch → Delivery jobs (in progress)", "Tracks the rider live; can cancel before pickup.", null);
            default: return view("Reports", "Counted in revenue, top products and rider performance.", null);
        }
    }

    private Map<String, Object> riderView(Order o, int cur, boolean cancelled, DeliveryAssignment a) {
        if (cancelled) return view("My deliveries", "Job removed (order cancelled).", null);
        switch (cur) {
            case 2: case 3: return view("My deliveries", "Nothing yet. The job appears once the admin assigns it.", null);
            case 4: return view("My deliveries → New jobs", "Job card: pickup, drop, cash to collect, items.", "Accept / Decline");
            case 5: return view("My deliveries → In progress", "Riding to the seller to collect the parcel.", "I've picked up the parcel");
            case 6: return view("My deliveries → In progress", "Parcel in hand. Customer phone and Maps link shown.", "Start delivery");
            case 7: return view("My deliveries → In progress", "Navigating to the buyer" + ("cod".equals(o.getPaymentMethod()) ? ", collect " + Web.money(o.getTotalAmount()) + " cash." : "."), "Mark delivered");
            default: return view("My deliveries → History", "Counted in delivered today / cash collected.", null);
        }
    }

    // =====================================================================
    // SIMULATOR
    // =====================================================================

    /** Moves the order forward by one real step. Returns a sentence describing what happened. */
    public String simulateStep(int orderId, int adminId, int preferredRiderId) throws OrderException {
        Order o = orderDAO.getOrderById(orderId);
        if (o == null) throw new OrderException("Order not found.");
        String st = o.getStatus();
        switch (st) {
            case "pending":
            case "confirmed": {
                for (OrderItem it : o.getItems()) {
                    if (!it.isPacked()) {
                        String r = orderDAO.markSellerItemsPacked(orderId, it.getSellerId());
                        return "Seller " + it.getSellerName() + " packed their items. " + r;
                    }
                }
                orderDAO.adminMarkReady(orderId, adminId);
                return "Admin marked the order ready to ship.";
            }
            case "processing": {
                int riderId = pickRider(preferredRiderId, o.getShippingAddress());
                if (riderId == 0) throw new OrderException("No active delivery partner. Approve one in Users first.");
                deliveryDAO.assign(orderId, riderId, adminId);
                return "Admin assigned the order to " + userDAO.getUserById(riderId).getFullName() + ".";
            }
            case "assigned":
            case "picked_up":
            case "in_transit":
            case "out_for_delivery": {
                DeliveryAssignment a = null;
                for (DeliveryAssignment x : deliveryDAO.getAssignmentsForOrder(orderId)) {
                    if (Arrays.asList("assigned", "accepted", "picked_up", "in_transit").contains(x.getStatus())) a = x;
                }
                if (a == null) throw new OrderException("No active delivery job for this order.");
                String action;
                switch (a.getStatus()) {
                    case "assigned":  action = "accept"; break;
                    case "accepted":  action = "pickup"; break;
                    case "picked_up": action = "transit"; break;
                    default:          action = "deliver";
                }
                deliveryDAO.partnerAction(a.getId(), a.getPartnerId(), action, null);
                switch (action) {
                    case "accept":  return a.getPartnerName() + " accepted the job and is riding to the seller.";
                    case "pickup":  return a.getPartnerName() + " picked up the parcel from the seller.";
                    case "transit": return a.getPartnerName() + " is out for delivery.";
                    default:        return a.getPartnerName() + " delivered the order" + ("cod".equals(o.getPaymentMethod()) ? " and collected " + Web.money(o.getTotalAmount()) + " cash." : ".");
                }
            }
            default:
                throw new OrderException("This order is " + Web.statusLabel(st).toLowerCase() + ". Nothing left to simulate.");
        }
    }

    /** Preferred rider if active, else the active rider in the same city with the fewest jobs. */
    private int pickRider(int preferred, String address) {
        List<User> riders = userDAO.getActiveDeliveryPartners();
        for (User r : riders) if (r.getId() == preferred) return preferred;
        Map<Integer, Integer> load = deliveryDAO.activeLoadByPartner();
        String addr = address == null ? "" : address.toLowerCase();
        User best = null;
        for (User r : riders) {
            if (best == null) { best = r; continue; }
            boolean rs = r.getCity() != null && addr.contains(r.getCity().toLowerCase());
            boolean bs = best.getCity() != null && addr.contains(best.getCity().toLowerCase());
            if (rs != bs) { if (rs) best = r; continue; }
            if (load.getOrDefault(r.getId(), 0) < load.getOrDefault(best.getId(), 0)) best = r;
        }
        return best == null ? 0 : best.getId();
    }
}
