package com.stockman.servlets;

import com.stockman.dao.ProductDAO;
import com.stockman.model.CartItem;
import com.stockman.model.Product;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.*;

/**
 * Shopping cart. The session stores ONLY productId -> quantity.
 * Names, prices and stock are always re-read from the database.
 */
@WebServlet("/cart")
public class CartServlet extends AppServlet {

    private final ProductDAO productDAO = new ProductDAO();

    @SuppressWarnings("unchecked")
    public static Map<Integer, Integer> cartOf(HttpSession session) {
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new LinkedHashMap<>();
            session.setAttribute("cart", cart);
        }
        return cart;
    }

    /** Builds display lines and silently drops products that vanished. */
    public static List<CartItem> loadLines(Map<Integer, Integer> cart, ProductDAO dao) {
        List<CartItem> lines = new ArrayList<>();
        Map<Integer, Product> products = dao.getProductsByIds(cart.keySet());
        for (Iterator<Map.Entry<Integer, Integer>> it = cart.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Integer> e = it.next();
            Product p = products.get(e.getKey());
            if (p == null) { it.remove(); continue; }
            lines.add(new CartItem(p, e.getValue()));
        }
        return lines;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Map<Integer, Integer> cart = cartOf(request.getSession());
        List<CartItem> lines = loadLines(cart, productDAO);
        List<String> problems = new ArrayList<>();
        double total = 0;
        for (CartItem ci : lines) {
            Product p = ci.getProduct();
            if (!p.isActive()) problems.add("\"" + p.getName() + "\" is no longer sold. Please remove it.");
            else if (p.getStockQuantity() <= 0) problems.add("\"" + p.getName() + "\" is out of stock. Please remove it.");
            else if (ci.getQuantity() > p.getStockQuantity()) problems.add("Only " + p.getStockQuantity() + " of \"" + p.getName() + "\" left.");
            total += ci.getSubtotal();
        }
        request.setAttribute("lines", lines);
        request.setAttribute("problems", problems);
        request.setAttribute("total", total);
        render(request, response, "cart.jsp", "cart");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<Integer, Integer> cart = cartOf(request.getSession());
        String action = param(request, "action");
        int productId = intParam(request, "productId", 0);
        int qty = intParam(request, "qty", 1);

        switch (action) {
            case "add": {
                Product p = productDAO.getProductById(productId);
                if (p == null || !p.isActive() || p.getStockQuantity() <= 0) {
                    fail(request, "Sorry, that product is not available right now.");
                    break;
                }
                int min = Math.max(1, p.getMinOrderQty());
                int max = Math.min(p.getMaxOrderQty() > 0 ? p.getMaxOrderQty() : 100, p.getStockQuantity());
                int newQty = Math.max(min, cart.getOrDefault(productId, 0) + Math.max(1, qty));
                if (newQty > max) {
                    newQty = max;
                    com.stockman.util.Web.flash(request, "amber", "Quantity limited to " + max + " for \"" + p.getName() + "\".");
                } else {
                    ok(request, "Added \"" + p.getName() + "\" to your cart.");
                }
                cart.put(productId, newQty);
                redirect(request, response, back(request, "cart"));
                return;
            }
            case "update": {
                if (!cart.containsKey(productId)) break;
                if (qty <= 0) { cart.remove(productId); break; }
                Product p = productDAO.getProductById(productId);
                if (p == null) { cart.remove(productId); break; }
                int min = Math.max(1, p.getMinOrderQty());
                int max = Math.min(p.getMaxOrderQty() > 0 ? p.getMaxOrderQty() : 100, Math.max(p.getStockQuantity(), 1));
                cart.put(productId, Math.max(min, Math.min(qty, max)));
                break;
            }
            case "remove":
                cart.remove(productId);
                break;
            case "clear":
                cart.clear();
                break;
            default:
        }
        redirect(request, response, "cart");
    }
}
