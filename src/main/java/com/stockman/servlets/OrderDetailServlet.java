package com.stockman.servlets;

import com.stockman.dao.DeliveryDAO;
import com.stockman.dao.OrderDAO;
import com.stockman.dao.OrderException;
import com.stockman.dao.ReturnDAO;
import com.stockman.model.Order;
import com.stockman.model.OrderItem;
import com.stockman.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * One order, shown differently per role:
 *  buyer  - own orders: timeline, cancel, request return
 *  seller - only their own items in the order, "mark packed"
 *  rider  - orders they were assigned
 *  admin  - everything + status override / cancel / mark ready
 */
@WebServlet("/order")
public class OrderDetailServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();
    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final ReturnDAO returnDAO = new ReturnDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        int id = intParam(request, "id", 0);
        Order order = orderDAO.getOrderById(id);
        if (order == null || !canView(u, order)) {
            fail(request, "Order not found.");
            redirect(request, response, com.stockman.util.Web.homeFor(u.getRole()));
            return;
        }

        if ("seller".equals(u.getRole())) {
            // Sellers only see their own lines and their own subtotal.
            List<OrderItem> mine = new ArrayList<>();
            double sub = 0;
            boolean allPacked = true;
            for (OrderItem it : order.getItems()) {
                if (it.getSellerId() == u.getId()) {
                    mine.add(it);
                    sub += it.getSubtotal();
                    if (!it.isPacked()) allPacked = false;
                }
            }
            order.setItems(mine);
            order.setSellerSubtotal(sub);
            order.setSellerPacked(allPacked);
        }

        request.setAttribute("order", order);
        request.setAttribute("history", orderDAO.getStatusHistory(id));
        request.setAttribute("returns", returnDAO.getForOrder(id));
        if ("admin".equals(u.getRole()) || "delivery_partner".equals(u.getRole())) {
            request.setAttribute("assignments", deliveryDAO.getAssignmentsForOrder(id));
        }
        String page = "client".equals(u.getRole()) ? "my-orders"
                    : "seller".equals(u.getRole()) ? "seller-orders"
                    : "admin".equals(u.getRole()) ? "admin-orders" : "delivery-dashboard";
        render(request, response, "order-detail.jsp", page);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User u = user(request);
        int id = intParam(request, "id", 0);
        String action = param(request, "action");
        Order order = orderDAO.getOrderById(id);
        if (order == null || !canView(u, order)) {
            fail(request, "Order not found.");
            redirect(request, response, com.stockman.util.Web.homeFor(u.getRole()));
            return;
        }
        String role = u.getRole();
        try {
            switch (action) {
                case "cancel":
                    if ("client".equals(role)) {
                        orderDAO.cancelOrder(id, u.getId(), false, param(request, "reason"));
                    } else if ("admin".equals(role)) {
                        orderDAO.cancelOrder(id, u.getId(), true, param(request, "reason"));
                    } else throw new OrderException("You cannot cancel orders.");
                    log(request, "ORDER_CANCELLED", "order", id, param(request, "reason"));
                    ok(request, "Order #" + id + " cancelled. Stock has been returned" +
                            ("paid".equals(order.getPaymentStatus()) ? " and the payment will be refunded." : "."));
                    break;
                case "return":
                    if (!"client".equals(role)) throw new OrderException("Only the buyer can request a return.");
                    returnDAO.requestReturn(id, u.getId(), param(request, "reason"));
                    log(request, "RETURN_REQUESTED", "order", id, null);
                    ok(request, "Return requested. We'll let you know once it is reviewed.");
                    break;
                case "pack":
                    if (!"seller".equals(role)) throw new OrderException("Only sellers pack orders.");
                    String msg = orderDAO.markSellerItemsPacked(id, u.getId());
                    log(request, "ORDER_PACKED", "order", id, null);
                    ok(request, msg);
                    break;
                case "ready":
                    if (!"admin".equals(role)) throw new OrderException("Not allowed.");
                    orderDAO.adminMarkReady(id, u.getId());
                    log(request, "ORDER_MARKED_READY", "order", id, null);
                    ok(request, "Order #" + id + " is ready to ship. Assign a delivery partner from Dispatch.");
                    break;
                case "status":
                    if (!"admin".equals(role)) throw new OrderException("Not allowed.");
                    String st = param(request, "status");
                    if (!orderDAO.adminSetStatus(id, st, u.getId(), param(request, "remarks"))) {
                        throw new OrderException("Could not change the status (cancelled orders cannot be changed).");
                    }
                    log(request, "ORDER_STATUS_OVERRIDE", "order", id, st + " " + param(request, "remarks"));
                    ok(request, "Status updated.");
                    break;
                default:
                    throw new OrderException("Unknown action.");
            }
        } catch (OrderException e) {
            fail(request, e.getMessage());
        }
        redirect(request, response, back(request, "order?id=" + id));
    }

    private boolean canView(User u, Order o) {
        switch (u.getRole()) {
            case "admin":            return true;
            case "client":           return o.getUserId() == u.getId();
            case "seller":           return orderDAO.sellerHasItems(o.getId(), u.getId());
            case "delivery_partner": return deliveryDAO.partnerHasOrder(u.getId(), o.getId());
            default:                 return false;
        }
    }
}
