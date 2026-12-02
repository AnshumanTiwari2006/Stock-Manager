package com.stockman.servlets;

import com.stockman.dao.DeliveryDAO;
import com.stockman.dao.OrderException;
import com.stockman.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Delivery partner portal: new jobs, active jobs, history. */
@WebServlet({"/delivery-dashboard", "/delivery"})
public class DeliveryDashboardServlet extends AppServlet {

    private final DeliveryDAO deliveryDAO = new DeliveryDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int pid = user(request).getId();
        request.setAttribute("pendingDeliveries", deliveryDAO.getPendingAssignments(pid));
        request.setAttribute("activeDeliveries", deliveryDAO.getActiveDeliveries(pid));
        request.setAttribute("deliveryHistory", deliveryDAO.getDeliveryHistory(pid));
        request.setAttribute("deliveredCount", deliveryDAO.countDelivered(pid));
        request.setAttribute("activeCount", deliveryDAO.countActive(pid));
        request.setAttribute("todayDelivered", deliveryDAO.countTodayDelivered(pid));
        request.setAttribute("failedCount", deliveryDAO.countFailed(pid));
        request.setAttribute("codToday", deliveryDAO.codCollectedToday(pid));
        render(request, response, "delivery.jsp", "delivery-dashboard");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User u = user(request);
        int assignmentId = intParam(request, "assignmentId", 0);
        String action = param(request, "action");
        try {
            String msg = deliveryDAO.partnerAction(assignmentId, u.getId(), action, param(request, "reason"));
            log(request, "DELIVERY_" + action.toUpperCase(), "delivery_assignment", assignmentId, param(request, "reason"));
            ok(request, msg);
        } catch (OrderException e) {
            fail(request, e.getMessage());
        }
        redirect(request, response, "delivery-dashboard");
    }
}
