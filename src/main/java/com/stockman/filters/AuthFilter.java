package com.stockman.filters;

import com.stockman.dao.UserDAO;
import com.stockman.model.User;
import com.stockman.util.Web;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 1) Lets public pages through (login, register, css...).
 * 2) Sends anyone not logged in back to the login page.
 * 3) Enforces which ROLE may open which section of the site.
 *
 * Registered in web.xml (so it always runs after EncodingFilter).
 */
public class AuthFilter implements Filter {

    private static final String[] PUBLIC_PATHS = {
        "/index.jsp", "/login", "/register", "/css/", "/js/", "/images/", "/favicon.ico", "/error.jsp"
    };

    /** path prefix -> roles allowed (comma separated). First match wins. */
    private static final String[][] RULES = {
        {"/admin",              "admin"},
        {"/seller-dashboard",   "seller,admin"},
        {"/products",           "seller,admin"},
        {"/seller-orders",      "seller"},
        {"/delivery-dashboard", "delivery_partner"},
        {"/delivery",           "delivery_partner"},
        {"/cart",               "client"},
        {"/checkout",           "client"},
        {"/place-order",        "client"},
        {"/my-orders",          "client"},
        {"/returns",            "client"},
        {"/catalog",            "client,admin,seller"},
        {"/product",            "client,admin,seller"},
        // /order, /profile, /notifications, /logout: any logged-in user (ownership checked in servlet)
    };

    private static final long REFRESH_MS = 60_000; // re-check account status every minute

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI().substring(request.getContextPath().length());

        if (path.isEmpty() || path.equals("/") || isPublic(path)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/index.jsp");
            return;
        }

        // If an admin deactivated this account or changed its role, apply it promptly.
        Long checked = (Long) session.getAttribute("userCheckedAt");
        if (checked == null || System.currentTimeMillis() - checked > REFRESH_MS) {
            User fresh = new UserDAO().getUserById(user.getId());
            if (fresh == null || !fresh.isActive()) {
                session.invalidate();
                response.sendRedirect(request.getContextPath() + "/index.jsp?disabled=1");
                return;
            }
            session.setAttribute("user", fresh);
            session.setAttribute("userCheckedAt", System.currentTimeMillis());
            user = fresh;
        }

        for (String[] rule : RULES) {
            if (path.equals(rule[0]) || path.startsWith(rule[0] + "/") || path.startsWith(rule[0] + "?")
                    || path.startsWith(rule[0] + ".jsp")) {
                if (!("," + rule[1] + ",").contains("," + user.getRole() + ",")) {
                    response.sendRedirect(request.getContextPath() + "/" + Web.homeFor(user.getRole()));
                    return;
                }
                break;
            }
        }

        // JSP views must only be reached through their servlet (which loads the data).
        if (path.endsWith(".jsp")) {
            response.sendRedirect(request.getContextPath() + "/" + Web.homeFor(user.getRole()));
            return;
        }

        chain.doFilter(req, res);
    }

    private boolean isPublic(String path) {
        for (String pub : PUBLIC_PATHS) {
            if (path.startsWith(pub)) return true;
        }
        return false;
    }
}
