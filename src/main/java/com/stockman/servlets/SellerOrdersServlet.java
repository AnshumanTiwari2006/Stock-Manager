package com.stockman.servlets;

import com.stockman.dao.OrderDAO;
import com.stockman.dao.OrderException;
import com.stockman.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** The seller's "what do I need to send" queue, grouped in tabs. */
@WebServlet("/seller-orders")
public class SellerOrdersServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();
    private static final String[] TABS = {"topack", "ready", "shipping", "delivered", "cancelled", "all"};

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        String tab = param(request, "tab");
        if (tab.isEmpty()) tab = "topack";
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String t : TABS) counts.put(t, orderDAO.getSellerOrders(u.getId(), "all".equals(t) ? null : t).size());
        request.setAttribute("tab", tab);
        request.setAttribute("counts", counts);
        request.setAttribute("orders", orderDAO.getSellerOrders(u.getId(), "all".equals(tab) ? null : tab));
        render(request, response, "seller-orders.jsp", "seller-orders");
    }

    /** Quick "mark packed" straight from the list. */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int id = intParam(request, "id", 0);
        try {
            ok(request, orderDAO.markSellerItemsPacked(id, user(request).getId()));
            log(request, "ORDER_PACKED", "order", id, null);
        } catch (OrderException e) {
            fail(request, e.getMessage());
        }
        redirect(request, response, "seller-orders?tab=" + param(request, "tab"));
    }
}
