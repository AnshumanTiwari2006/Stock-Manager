package com.stockman.servlets;

import com.stockman.dao.OrderDAO;
import com.stockman.dao.ProductDAO;
import com.stockman.model.Order;
import com.stockman.model.Product;
import com.stockman.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Seller home: KPIs, what to pack, low stock, sales trend, best sellers. */
@WebServlet("/seller-dashboard")
public class SellerDashboardServlet extends AppServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        if ("admin".equals(u.getRole())) {     // admins have their own overview
            redirect(request, response, "admin");
            return;
        }
        List<Product> products = productDAO.getProductsForSeller(u.getId());
        List<Order> orders = orderDAO.getSellerOrders(u.getId(), null);
        List<Order> toPack = orderDAO.getSellerOrders(u.getId(), "topack");

        int totalStock = 0, low = 0, out = 0, live = 0;
        List<Product> lowList = new ArrayList<>();
        for (Product p : products) {
            totalStock += Math.max(0, p.getStockQuantity());
            if (p.isActive()) live++;
            if (p.getStockQuantity() <= 0) out++;
            else if (p.getStockQuantity() < 10) low++;
            if (p.isActive() && p.getStockQuantity() < 10) lowList.add(p);
        }
        int delivered = 0;
        for (Order o : orders) if ("delivered".equals(o.getStatus())) delivered++;

        request.setAttribute("products", products);
        request.setAttribute("orders", orders.size() > 8 ? orders.subList(0, 8) : orders);
        request.setAttribute("toPack", toPack);
        request.setAttribute("lowList", lowList);
        request.setAttribute("totalProducts", products.size());
        request.setAttribute("liveProducts", live);
        request.setAttribute("totalStock", totalStock);
        request.setAttribute("lowStockCount", low);
        request.setAttribute("outOfStock", out);
        request.setAttribute("totalOrders", orders.size());
        request.setAttribute("deliveredOrders", delivered);
        request.setAttribute("totalRevenue", orderDAO.getRevenueForSeller(u.getId()));
        request.setAttribute("daily", orderDAO.dailySales(14, u.getId()));
        request.setAttribute("topProducts", orderDAO.topProducts(5, u.getId()));
        render(request, response, "seller-dashboard.jsp", "seller-dashboard");
    }
}
