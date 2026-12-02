package com.stockman.servlets;

import com.stockman.dao.*;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin overview: KPIs, order pipeline, things that need attention, recent activity. */
@WebServlet("/admin")
public class AdminDashboardServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        UserDAO users = new UserDAO();
        OrderDAO orders = new OrderDAO();
        ProductDAO products = new ProductDAO();

        request.setAttribute("countClients", users.countByRole("client"));
        request.setAttribute("countSellers", users.countByRole("seller"));
        request.setAttribute("countRiders", users.countByRole("delivery_partner"));
        request.setAttribute("countAdmins", users.countByRole("admin"));
        request.setAttribute("pendingApprovals", users.countInactive());
        request.setAttribute("productCount", products.countAll());
        request.setAttribute("lowStock", products.getLowStockProducts(10));
        request.setAttribute("statusCounts", orders.countsByStatus());
        request.setAttribute("orderCount", orders.countAll());
        request.setAttribute("revenue", orders.getTotalRevenue());
        request.setAttribute("openReturns", new ReturnDAO().countOpen());
        request.setAttribute("recentOrders", orders.getRecentOrders(8));
        request.setAttribute("daily", orders.dailySales(14, null));
        request.setAttribute("activity", audit.recent(10));
        render(request, response, "admin/overview.jsp", "admin");
    }
}
