package com.stockman.servlets;

import com.stockman.dao.DeliveryDAO;
import com.stockman.dao.OrderDAO;
import com.stockman.dao.OrderException;
import com.stockman.dao.UserDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin: assign ready-to-ship orders to delivery partners and watch every delivery job. */
@WebServlet("/admin/dispatch")
public class DispatchServlet extends AppServlet {

    private final DeliveryDAO deliveryDAO = new DeliveryDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String filter = param(request, "status");
        if (filter.isEmpty()) filter = "active";
        if ("all".equals(filter)) filter = "";
        request.setAttribute("filter", filter.isEmpty() ? "all" : filter);
        request.setAttribute("readyOrders", orderDAO.getOrders(null, "processing", null));
        request.setAttribute("waitingOrders", orderDAO.getOrders(null, "confirmed", null).size() + orderDAO.getOrders(null, "pending", null).size());
        request.setAttribute("partners", new UserDAO().getActiveDeliveryPartners());
        request.setAttribute("load", deliveryDAO.activeLoadByPartner());
        request.setAttribute("assignments", deliveryDAO.getAllAssignments(filter));
        render(request, response, "admin/dispatch.jsp", "admin-dispatch");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int orderId = intParam(request, "orderId", 0);
        int partnerId = intParam(request, "partnerId", 0);
        try {
            deliveryDAO.assign(orderId, partnerId, user(request).getId());
            log(request, "ORDER_DISPATCHED", "order", orderId, "partner=" + partnerId);
            ok(request, "Order #" + orderId + " assigned. The delivery partner has been notified.");
        } catch (OrderException e) {
            fail(request, e.getMessage());
        }
        redirect(request, response, back(request, "admin/dispatch"));
    }
}
