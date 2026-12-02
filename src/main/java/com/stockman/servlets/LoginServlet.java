package com.stockman.servlets;

import com.stockman.dao.UserDAO;
import com.stockman.model.User;
import com.stockman.util.Web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends AppServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        redirect(request, response, "index.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = param(request, "username");
        String password = request.getParameter("password");
        User u = userDAO.authenticate(username, password);

        if (u == null) {
            audit.log(null, "LOGIN_FAILED", "user", null, "username=" + username, Web.clientIp(request));
            request.setAttribute("errorMessage", "Invalid username or password. Please try again.");
            request.getRequestDispatcher("/index.jsp").forward(request, response);
            return;
        }
        if (!u.isActive()) {
            request.setAttribute("errorMessage", "delivery_partner".equals(u.getRole())
                    ? "Your delivery partner account is waiting for admin approval."
                    : "This account has been deactivated. Please contact the administrator.");
            request.getRequestDispatcher("/index.jsp").forward(request, response);
            return;
        }

        // New session id after login (prevents session fixation).
        HttpSession old = request.getSession(false);
        if (old != null) old.invalidate();
        HttpSession session = request.getSession(true);
        session.setAttribute("user", u);
        session.setAttribute("userCheckedAt", System.currentTimeMillis());

        audit.log(u.getId(), "LOGIN", "user", u.getId(), null, Web.clientIp(request));
        redirect(request, response, Web.homeFor(u.getRole()));
    }
}
