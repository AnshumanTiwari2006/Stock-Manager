package com.stockman.servlets;

import com.stockman.dao.NotificationDAO;
import com.stockman.dao.UserDAO;
import com.stockman.model.User;
import com.stockman.util.ValidationUtil;
import com.stockman.util.Web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Self sign-up. Only buyer, seller and delivery partner can be chosen (never admin).
 * Delivery partners start INACTIVE and need admin approval before they can log in.
 */
@WebServlet("/register")
public class RegisterServlet extends AppServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        redirect(request, response, "index.jsp?tab=register");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String role = param(request, "role");
        if (!role.equals("client") && !role.equals("seller") && !role.equals("delivery_partner")) role = "client";

        User u = new User();
        u.setUsername(param(request, "username"));
        u.setFullName(param(request, "fullName"));
        u.setEmail(param(request, "email"));
        u.setPhone(param(request, "phone"));
        u.setAddressLine1(param(request, "address"));
        u.setCity(param(request, "city"));
        u.setState(param(request, "state"));
        u.setPincode(param(request, "pincode"));
        u.setRole(role);
        u.setActive(!"delivery_partner".equals(role));
        String password = request.getParameter("password");

        String error = null;
        if (!ValidationUtil.isValidUsername(u.getUsername())) error = "Username must be 3-50 letters, numbers or underscores.";
        else if (password == null || password.length() < 6) error = "Password must be at least 6 characters.";
        else if (u.getFullName().isEmpty()) error = "Please enter your full name.";
        else if (!u.getEmail().isEmpty() && !ValidationUtil.isValidEmail(u.getEmail())) error = "Please enter a valid email address.";
        else if (!ValidationUtil.isValidPhone(u.getPhone())) error = "Please enter a valid 10-digit phone number.";
        else if (!u.getPincode().isEmpty() && !ValidationUtil.isValidPincode(u.getPincode())) error = "Pincode must be 6 digits.";

        if (error == null) error = userDAO.createUser(u, password);

        if (error != null) {
            request.setAttribute("errorMessage", error);
            request.setAttribute("showRegister", Boolean.TRUE);
            request.getRequestDispatcher("/index.jsp").forward(request, response);
            return;
        }

        audit.log(null, "REGISTER", "user", null, u.getUsername() + " as " + role, Web.clientIp(request));
        if ("delivery_partner".equals(role)) {
            new NotificationDAO().notifyRole("admin", "New delivery partner: " + u.getUsername(),
                    "Approve the account so they can start delivering.", "warning", "admin/users?status=inactive");
            request.setAttribute("successMessage", "Account created! An admin must approve delivery partner accounts before you can sign in.");
        } else {
            request.setAttribute("successMessage", "Account created! You can now sign in.");
        }
        request.getRequestDispatcher("/index.jsp").forward(request, response);
    }
}
