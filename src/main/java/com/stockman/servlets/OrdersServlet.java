package com.stockman.servlets;

import com.stockman.dao.OrderDAO;
import com.stockman.model.User;
import com.stockman.util.Web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * /admin/orders : every order with status filter and search (admin only, enforced by AuthFilter).
 * /orders       : old link kept working - sends each role to their own orders page.
 */
@WebServlet({"/admin/orders", "/orders"})
public class OrdersServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        if (request.getServletPath().equals("/orders")) {
            switch (u.getRole()) {
                case "admin":  redirect(request, response, "admin/orders"); return;
                case "seller": redirect(request, response, "seller-orders"); return;
                case "client": redirect(request, response, "my-orders"); return;
                default:       redirect(request, response, Web.homeFor(u.getRole())); return;
            }
        }
        String status = param(request, "status"), q = param(request, "q");
        request.setAttribute("status", status);
        request.setAttribute("q", q);
        request.setAttribute("statusCounts", orderDAO.countsByStatus());
        request.setAttribute("orders", orderDAO.getOrders(null, status, q));
        render(request, response, "admin/orders.jsp", "admin-orders");
    }
}
