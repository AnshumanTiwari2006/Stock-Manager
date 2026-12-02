package com.stockman.servlets;

import com.stockman.dao.DeliveryDAO;
import com.stockman.dao.JourneyService;
import com.stockman.dao.OrderDAO;
import com.stockman.model.Order;
import com.stockman.model.User;
import com.stockman.util.Json;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Live end-to-end journey of an order, visible to everyone involved in it.
 *   /journey            -> live board of the orders you are involved in
 *   /journey?id=5       -> the journey page (auto-refreshing)
 *   /journey?id=5&json=1-> the data the page polls every few seconds
 */
@WebServlet("/journey")
public class JourneyServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();
    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final JourneyService journey = new JourneyService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        int id = intParam(request, "id", 0);

        if (id == 0) {   // live board
            request.setAttribute("orders", boardFor(u));
            render(request, response, "journey-board.jsp", "journey");
            return;
        }
        if (!canView(u, id)) {
            if (request.getParameter("json") != null) { response.sendError(404); return; }
            fail(request, "Order not found.");
            redirect(request, response, "journey");
            return;
        }
        if (request.getParameter("json") != null) {
            Map<String, Object> data = journey.build(id);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(Json.write(data));
            return;
        }
        request.setAttribute("orderId", id);
        request.setAttribute("initialJson", Json.write(journey.build(id)));
        render(request, response, "journey.jsp", "journey");
    }

    /** Orders shown on the live board: everything for admin, otherwise only your own. */
    private List<Order> boardFor(User u) {
        List<Order> out = new ArrayList<>();
        switch (u.getRole()) {
            case "admin":
                out.addAll(orderDAO.getOrders(null, "active", null));
                List<Order> recent = orderDAO.getOrders(null, "delivered", null);
                out.addAll(recent.subList(0, Math.min(5, recent.size())));
                break;
            case "client":
                out.addAll(orderDAO.getOrders(u.getId(), null, null));
                break;
            case "seller":
                out.addAll(orderDAO.getSellerOrders(u.getId(), null));
                break;
            case "delivery_partner":
                for (Order o : orderDAO.getOrders(null, null, null)) {
                    if (deliveryDAO.partnerHasOrder(u.getId(), o.getId())) out.add(o);
                }
                break;
            default:
        }
        return out.size() > 60 ? out.subList(0, 60) : out;
    }

    private boolean canView(User u, int orderId) {
        Order o = orderDAO.getOrderById(orderId);
        if (o == null) return false;
        switch (u.getRole()) {
            case "admin":            return true;
            case "client":           return o.getUserId() == u.getId();
            case "seller":           return orderDAO.sellerHasItems(orderId, u.getId());
            case "delivery_partner": return deliveryDAO.partnerHasOrder(u.getId(), orderId);
            default:                 return false;
        }
    }
}
