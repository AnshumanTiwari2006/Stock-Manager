package com.stockman.servlets;

import com.stockman.dao.OrderDAO;
import com.stockman.dao.OrderException;
import com.stockman.dao.ProductDAO;
import com.stockman.model.CartItem;
import com.stockman.model.User;
import com.stockman.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Checkout: delivery address + payment method, then places the order. */
@WebServlet({"/checkout", "/place-order"})
public class PlaceOrderServlet extends AppServlet {

    private final OrderDAO orderDAO = new OrderDAO();
    private final ProductDAO productDAO = new ProductDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<Integer, Integer> cart = CartServlet.cartOf(request.getSession());
        if (cart.isEmpty()) {
            redirect(request, response, "cart");
            return;
        }
        List<CartItem> lines = CartServlet.loadLines(cart, productDAO);
        double total = 0;
        for (CartItem ci : lines) total += ci.getSubtotal();
        request.setAttribute("lines", lines);
        request.setAttribute("total", total);
        render(request, response, "checkout.jsp", "cart");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        Map<Integer, Integer> cart = CartServlet.cartOf(request.getSession());

        String name = param(request, "shipName");
        String phone = param(request, "shipPhone");
        String line1 = param(request, "address1");
        String line2 = param(request, "address2");
        String city = param(request, "city");
        String state = param(request, "state");
        String pin = param(request, "pincode");
        String payment = param(request, "payment");
        String notes = param(request, "notes");

        String error = null;
        if (name.isEmpty() || line1.isEmpty() || city.isEmpty()) error = "Please fill in the name, address and city.";
        else if (!ValidationUtil.isValidPhone(phone)) error = "Please enter a valid phone number for the delivery partner to call.";
        else if (!ValidationUtil.isValidPincode(pin)) error = "Pincode must be 6 digits.";
        if (notes.length() > 500) notes = notes.substring(0, 500);

        if (error == null) {
            StringBuilder addr = new StringBuilder(line1);
            if (!line2.isEmpty()) addr.append(", ").append(line2);
            addr.append(", ").append(city);
            if (!state.isEmpty()) addr.append(", ").append(state);
            addr.append(" - ").append(pin);
            try {
                int orderId = orderDAO.placeOrder(u.getId(), cart, name, phone, addr.toString(), payment, notes);
                cart.clear();
                // Remember this address on the profile if the profile had none.
                if (u.getAddressLine1() == null || u.getAddressLine1().isEmpty()) {
                    u.setAddressLine1(line1); u.setAddressLine2(line2); u.setCity(city); u.setState(state); u.setPincode(pin);
                    if (u.getPhone() == null || u.getPhone().isEmpty()) u.setPhone(phone);
                    new com.stockman.dao.UserDAO().updateProfile(u);
                }
                log(request, "ORDER_PLACED", "order", orderId, null);
                ok(request, "Order placed successfully! Your order number is #" + orderId + ".");
                redirect(request, response, "order?id=" + orderId);
                return;
            } catch (OrderException e) {
                error = e.getMessage();
            }
        }
        request.setAttribute("errorMessage", error);
        doGet(request, response);
    }
}
