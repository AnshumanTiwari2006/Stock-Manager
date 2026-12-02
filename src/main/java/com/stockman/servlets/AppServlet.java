package com.stockman.servlets;

import com.stockman.dao.AuditDAO;
import com.stockman.model.User;
import com.stockman.util.Web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Common helpers for every servlet in the app. */
public abstract class AppServlet extends HttpServlet {

    protected final AuditDAO audit = new AuditDAO();

    protected User user(HttpServletRequest req) {
        return Web.currentUser(req);
    }

    protected boolean isAdmin(HttpServletRequest req) {
        User u = user(req);
        return u != null && "admin".equals(u.getRole());
    }

    /** Forwards to a view in /WEB-INF/views/. */
    protected void render(HttpServletRequest req, HttpServletResponse res, String view, String currentPage)
            throws ServletException, IOException {
        req.setAttribute("currentPage", currentPage);
        req.getRequestDispatcher("/WEB-INF/views/" + view).forward(req, res);
    }

    /** Redirects relative to the application root, e.g. redirect(req, res, "admin/users"). */
    protected void redirect(HttpServletRequest req, HttpServletResponse res, String path) throws IOException {
        res.sendRedirect(req.getContextPath() + "/" + path);
    }

    protected void ok(HttpServletRequest req, String msg)   { Web.flash(req, "success", msg); }
    protected void fail(HttpServletRequest req, String msg) { Web.flash(req, "danger", msg); }

    protected void log(HttpServletRequest req, String action, String entity, Integer id, String details) {
        User u = user(req);
        audit.log(u == null ? null : u.getId(), action, entity, id, details, Web.clientIp(req));
    }

    protected int intParam(HttpServletRequest req, String name, int def) {
        return Web.intParam(req, name, def);
    }

    protected String param(HttpServletRequest req, String name) {
        return Web.param(req, name);
    }

    /** Safe "back" target: only relative app paths are allowed. */
    protected String back(HttpServletRequest req, String fallback) {
        String b = req.getParameter("back");
        if (b == null || b.isEmpty() || b.contains("//") || b.contains(":") || b.startsWith("/")) return fallback;
        return b;
    }
}
