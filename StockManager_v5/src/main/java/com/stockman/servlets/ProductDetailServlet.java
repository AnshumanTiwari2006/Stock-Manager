package com.stockman.servlets;

import com.stockman.dao.ProductDAO;
import com.stockman.model.Product;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Single product page for buyers. */
@WebServlet("/product")
public class ProductDetailServlet extends AppServlet {

    private final ProductDAO productDAO = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Product p = productDAO.getProductById(intParam(request, "id", 0));
        if (p == null || (!p.isActive() && !isAdmin(request))) {
            fail(request, "That product is not available.");
            redirect(request, response, "catalog");
            return;
        }
        request.setAttribute("product", p);
        render(request, response, "product.jsp", "catalog");
    }
}
