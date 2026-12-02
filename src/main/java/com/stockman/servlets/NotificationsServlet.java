package com.stockman.servlets;

import com.stockman.dao.NotificationDAO;
import com.stockman.model.Notification;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/** Every role: notification inbox. Opening a notification marks it read and follows its link. */
@WebServlet("/notifications")
public class NotificationsServlet extends AppServlet {

    private final NotificationDAO dao = new NotificationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int uid = user(request).getId();
        int open = intParam(request, "open", 0);
        if (open > 0) {
            String link = null;
            for (Notification n : dao.getRecent(uid, 100)) if (n.getId() == open) link = n.getLink();
            dao.markAsRead(open, uid);
            boolean safe = link != null && !link.isEmpty() && !link.contains("//") && !link.contains(":") && !link.startsWith("/");
            redirect(request, response, safe ? link : "notifications");
            return;
        }
        List<Notification> list = dao.getRecent(uid, 100);
        request.setAttribute("notifications", list);
        render(request, response, "notifications.jsp", "notifications");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        dao.markAllAsRead(user(request).getId());
        redirect(request, response, "notifications");
    }
}
