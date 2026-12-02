package com.stockman.servlets;

import com.stockman.dao.OrderException;
import com.stockman.dao.ReturnDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin: review return requests (approve / reject / refund). */
@WebServlet("/admin/returns")
public class ReturnsServlet extends AppServlet {

    private final ReturnDAO returnDAO = new ReturnDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String status = param(request, "status");
        request.setAttribute("status", status);
        request.setAttribute("returns", returnDAO.getAll(status));
        render(request, response, "admin/returns.jsp", "admin-returns");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        int id = intParam(request, "id", 0);
        String action = param(request, "action");
        try {
            returnDAO.resolve(id, action, user(request).getId());
            log(request, "RETURN_" + action.toUpperCase(), "return", id, null);
            ok(request, "refund".equals(action) ? "Refund recorded and stock restored." : "Return " + action + "d.");
        } catch (OrderException e) {
            fail(request, e.getMessage());
        }
        redirect(request, response, back(request, "admin/returns"));
    }
}
