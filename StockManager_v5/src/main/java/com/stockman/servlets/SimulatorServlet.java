package com.stockman.servlets;

import com.stockman.dao.*;
import com.stockman.model.Product;
import com.stockman.model.User;
import com.stockman.util.Json;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;

/**
 * Admin "mimic" mode: creates a real order and plays it through every stage
 * (seller packs -> admin dispatches -> rider accepts, picks up, delivers),
 * while the page shows what the buyer, seller, admin and rider each see.
 * Everything uses the real business rules, so the data stays consistent.
 */
@WebServlet("/admin/simulator")
public class SimulatorServlet extends AppServlet {

    private final JourneyService journey = new JourneyService();
    private final UserDAO userDAO = new UserDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id = intParam(request, "id", 0);
        if (id > 0) {
            Map<String, Object> data = journey.build(id);
            if (data == null) { fail(request, "Order not found."); redirect(request, response, "admin/simulator"); return; }
            request.setAttribute("orderId", id);
            request.setAttribute("initialJson", Json.write(data));
            render(request, response, "admin/simulator-run.jsp", "admin-simulator");
            return;
        }
        List<Product> products = new ArrayList<>();
        for (Product p : productDAO.getCatalog(null, 0)) if (p.getStockQuantity() > 0) products.add(p);
        request.setAttribute("buyers", userDAO.getUsers("client", "active", null));
        request.setAttribute("riders", userDAO.getActiveDeliveryPartners());
        request.setAttribute("products", products);
        request.setAttribute("activeOrders", orderDAO.getOrders(null, "active", null));
        render(request, response, "admin/simulator.jsp", "admin-simulator");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = param(request, "action");
        User admin = user(request);

        if ("step".equals(action)) {   // called by the page's JavaScript
            int id = intParam(request, "id", 0);
            Map<String, Object> out = new LinkedHashMap<>();
            try {
                String msg = journey.simulateStep(id, admin.getId(), intParam(request, "rider", 0));
                log(request, "SIMULATION_STEP", "order", id, msg);
                out.put("ok", true);
                out.put("message", msg);
            } catch (OrderException e) {
                out.put("ok", false);
                out.put("message", e.getMessage());
            }
            out.put("journey", journey.build(id));
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(Json.write(out));
            return;
        }

        if ("start".equals(action)) {
            User buyer = userDAO.getUserById(intParam(request, "buyer", 0));
            if (buyer == null || !"client".equals(buyer.getRole())) {
                fail(request, "Choose a buyer account.");
                redirect(request, response, "admin/simulator");
                return;
            }
            Map<Integer, Integer> cart = new LinkedHashMap<>();
            String[] ids = request.getParameterValues("product");
            if (ids != null) {
                for (String pid : ids) {
                    int p = com.stockman.util.ValidationUtil.parseInt(pid, 0);
                    int q = Math.max(1, intParam(request, "qty_" + p, 1));
                    if (p > 0) cart.put(p, q);
                }
            }
            if (cart.isEmpty()) {
                fail(request, "Tick at least one product.");
                redirect(request, response, "admin/simulator");
                return;
            }
            String address = String.join(", ", nz(buyer.getAddressLine1(), "Demo address"), nz(buyer.getCity(), "Pune"))
                    + " - " + nz(buyer.getPincode(), "411001");
            try {
                int orderId = orderDAO.placeOrder(buyer.getId(), cart, nz(buyer.getFullName(), buyer.getUsername()),
                        nz(buyer.getPhone(), "9000000000"), address, param(request, "payment"), "Simulation run by admin");
                log(request, "SIMULATION_STARTED", "order", orderId, "buyer=" + buyer.getUsername());
                redirect(request, response, "admin/simulator?id=" + orderId + "&rider=" + intParam(request, "rider", 0)
                        + "&speed=" + intParam(request, "speed", 3) + "&autoplay=1");
            } catch (OrderException e) {
                fail(request, e.getMessage());
                redirect(request, response, "admin/simulator");
            }
            return;
        }
        redirect(request, response, "admin/simulator");
    }

    private static String nz(String s, String d) {
        return s == null || s.trim().isEmpty() ? d : s.trim();
    }
}
