package com.stockman.servlets;

import com.stockman.dao.NotificationDAO;
import com.stockman.dao.UserDAO;
import com.stockman.model.User;
import com.stockman.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin: list / create users, approve or deactivate, change role, reset password. */
@WebServlet("/admin/users")
public class UsersServlet extends AppServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = param(request, "role"), status = param(request, "status"), q = param(request, "q");
        request.setAttribute("role", role);
        request.setAttribute("status", status);
        request.setAttribute("q", q);
        request.setAttribute("users", userDAO.getUsers(role, status, q));
        render(request, response, "admin/users.jsp", "admin-users");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User me = user(request);
        String action = param(request, "action");
        int id = intParam(request, "id", 0);

        if ("create".equals(action)) {
            User u = new User();
            u.setUsername(param(request, "username"));
            u.setFullName(param(request, "fullName"));
            u.setEmail(param(request, "email"));
            u.setPhone(param(request, "phone"));
            u.setCity(param(request, "city"));
            u.setAddressLine1(param(request, "address"));
            u.setPincode(param(request, "pincode"));
            String role = param(request, "role");
            if (!java.util.Arrays.asList("client", "seller", "delivery_partner", "admin").contains(role)) role = "client";
            u.setRole(role);
            u.setActive(true);
            String pw = request.getParameter("password");
            String err = null;
            if (!ValidationUtil.isValidUsername(u.getUsername())) err = "Username must be 3-50 letters, numbers or underscores.";
            else if (pw == null || pw.length() < 6) err = "Password must be at least 6 characters.";
            else if (!u.getPhone().isEmpty() && !ValidationUtil.isValidPhone(u.getPhone())) err = "Invalid phone number.";
            if (err == null) err = userDAO.createUser(u, pw);
            if (err == null) {
                log(request, "USER_CREATED", "user", null, u.getUsername() + " (" + role + ")");
                ok(request, "Account \"" + u.getUsername() + "\" created.");
            } else fail(request, err);
            redirect(request, response, "admin/users");
            return;
        }

        if (id == me.getId()) {
            fail(request, "You cannot change your own account here (use My profile).");
            redirect(request, response, back(request, "admin/users"));
            return;
        }
        User target = userDAO.getUserById(id);
        if (target == null) {
            fail(request, "User not found.");
            redirect(request, response, "admin/users");
            return;
        }

        switch (action) {
            case "role":
                if (userDAO.updateRole(id, param(request, "role"))) {
                    log(request, "USER_ROLE_CHANGED", "user", id, target.getRole() + " -> " + param(request, "role"));
                    ok(request, target.getUsername() + " is now a " + com.stockman.util.Web.roleLabel(param(request, "role")) + ".");
                } else fail(request, "Invalid role.");
                break;
            case "activate":
            case "deactivate":
                boolean on = "activate".equals(action);
                userDAO.updateActiveStatus(id, on);
                log(request, on ? "USER_ACTIVATED" : "USER_DEACTIVATED", "user", id, target.getUsername());
                if (on) new NotificationDAO().create(id, "Your account is active", "Welcome aboard! You can now use StockManager.", "success", null);
                ok(request, target.getUsername() + (on ? " activated." : " deactivated (they are logged out within a minute)."));
                break;
            case "password":
                String pw = request.getParameter("password");
                if (pw == null || pw.length() < 6) { fail(request, "New password must be at least 6 characters."); break; }
                userDAO.updatePassword(id, pw);
                log(request, "USER_PASSWORD_RESET", "user", id, target.getUsername());
                ok(request, "Password reset for " + target.getUsername() + ".");
                break;
            default:
                fail(request, "Unknown action.");
        }
        redirect(request, response, back(request, "admin/users"));
    }
}
