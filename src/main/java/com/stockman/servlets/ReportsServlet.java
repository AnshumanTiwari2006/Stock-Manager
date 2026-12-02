package com.stockman.servlets;

import com.stockman.dao.DeliveryDAO;
import com.stockman.dao.OrderDAO;
import com.stockman.dao.ProductDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin reports: sales trend, top products, sellers, riders, low stock, audit log. */
@WebServlet({"/admin/reports", "/admin/audit"})
public class ReportsServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getServletPath().equals("/admin/audit")) {
            request.setAttribute("activity", audit.recent(300));
            render(request, response, "admin/audit.jsp", "admin-audit");
            return;
        }
        int days = intParam(request, "days", 30);
        if (days != 7 && days != 30 && days != 90) days = 30;
        OrderDAO orders = new OrderDAO();
        request.setAttribute("days", days);
        request.setAttribute("daily", orders.dailySales(days, null));
        request.setAttribute("topProducts", orders.topProducts(10, null));
        request.setAttribute("sellers", orders.revenueBySeller());
        request.setAttribute("riders", new DeliveryDAO().partnerPerformance());
        request.setAttribute("statusCounts", orders.countsByStatus());
        request.setAttribute("revenue", orders.getTotalRevenue());
        request.setAttribute("lowStock", new ProductDAO().getLowStockProducts(10));
        render(request, response, "admin/reports.jsp", "admin-reports");
    }
}
