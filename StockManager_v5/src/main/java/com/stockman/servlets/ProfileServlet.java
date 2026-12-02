package com.stockman.servlets;

import com.stockman.dao.UserDAO;
import com.stockman.model.User;
import com.stockman.util.PasswordUtil;
import com.stockman.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Every role: edit personal details / address and change password. */
@WebServlet("/profile")
public class ProfileServlet extends AppServlet {

    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("me", userDAO.getUserById(user(request).getId()));
        render(request, response, "profile.jsp", "profile");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User me = userDAO.getUserById(user(request).getId());
        String action = param(request, "action");

        if ("password".equals(action)) {
            String current = request.getParameter("current");
            String next = request.getParameter("newPassword");
            String confirm = request.getParameter("confirm");
            if (!PasswordUtil.verify(current, me.getPasswordHash())) fail(request, "Your current password is incorrect.");
            else if (next == null || next.length() < 6) fail(request, "New password must be at least 6 characters.");
            else if (!next.equals(confirm)) fail(request, "The two new passwords do not match.");
            else {
                userDAO.updatePassword(me.getId(), next);
                log(request, "PASSWORD_CHANGED", "user", me.getId(), null);
                ok(request, "Password changed.");
            }
            redirect(request, response, "profile");
            return;
        }

        me.setFullName(param(request, "fullName"));
        me.setEmail(param(request, "email"));
        me.setPhone(param(request, "phone"));
        me.setAddressLine1(param(request, "address1"));
        me.setAddressLine2(param(request, "address2"));
        me.setCity(param(request, "city"));
        me.setState(param(request, "state"));
        me.setPincode(param(request, "pincode"));

        String err = null;
        if (me.getFullName().isEmpty()) err = "Name cannot be empty.";
        else if (!me.getEmail().isEmpty() && !ValidationUtil.isValidEmail(me.getEmail())) err = "Invalid email address.";
        else if (!me.getPhone().isEmpty() && !ValidationUtil.isValidPhone(me.getPhone())) err = "Invalid phone number.";
        else if (!me.getPincode().isEmpty() && !ValidationUtil.isValidPincode(me.getPincode())) err = "Pincode must be 6 digits.";
        if (err == null && !userDAO.updateProfile(me)) err = "Could not save (that email may already be used by another account).";

        if (err != null) fail(request, err);
        else {
            request.getSession().setAttribute("user", me);
            ok(request, "Profile saved.");
        }
        redirect(request, response, "profile");
    }
}
