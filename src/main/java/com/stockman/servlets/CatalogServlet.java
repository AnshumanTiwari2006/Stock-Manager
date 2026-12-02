package com.stockman.servlets;

import com.stockman.dao.CategoryDAO;
import com.stockman.dao.ProductDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Storefront: search + category filter done in SQL. */
@WebServlet("/catalog")
public class CatalogServlet extends AppServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String q = param(request, "q");
        int cat = intParam(request, "cat", 0);
        request.setAttribute("q", q);
        request.setAttribute("cat", cat);
        request.setAttribute("categories", categoryDAO.getAllCategories());
        request.setAttribute("products", productDAO.getCatalog(q, cat));
        render(request, response, "catalog.jsp", "catalog");
    }
}
