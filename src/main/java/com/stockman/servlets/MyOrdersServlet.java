package com.stockman.servlets;

import com.stockman.dao.OrderDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Buyer's order list. */
@WebServlet("/my-orders")
public class MyOrdersServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String status = param(request, "status");
        request.setAttribute("status", status);
        request.setAttribute("orders", orderDAO.getOrders(user(request).getId(), status, null));
        render(request, response, "my-orders.jsp", "my-orders");
    }
}
