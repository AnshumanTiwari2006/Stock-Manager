package com.stockman.servlets;

import com.stockman.dao.CategoryDAO;
import com.stockman.dao.ProductDAO;
import com.stockman.model.Product;
import com.stockman.model.User;
import com.stockman.util.ValidationUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory for sellers (own products) and admins (all products).
 * Actions: add, update, restock, hide/show, delete (only if never ordered).
 */
@WebServlet("/products")
public class ProductServlet extends AppServlet {

    private final ProductDAO productDAO = new ProductDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User u = user(request);
        boolean admin = "admin".equals(u.getRole());
        List<Product> all = admin ? productDAO.getAllProducts() : productDAO.getProductsForSeller(u.getId());

        // filters
        String q = param(request, "q").toLowerCase();
        int cat = intParam(request, "cat", 0);
        String stock = param(request, "stock");
        List<Product> shown = new ArrayList<>();
        for (Product p : all) {
            if (!q.isEmpty() && !(p.getName().toLowerCase().contains(q) || (p.getSku() != null && p.getSku().toLowerCase().contains(q)))) continue;
            if (cat > 0 && p.getCategoryId() != cat) continue;
            if ("low".equals(stock) && !(p.getStockQuantity() > 0 && p.getStockQuantity() < 10)) continue;
            if ("out".equals(stock) && p.getStockQuantity() > 0) continue;
            if ("hidden".equals(stock) && p.isActive()) continue;
            shown.add(p);
        }

        int editId = intParam(request, "edit", 0);
        if (editId > 0) {
            Product p = productDAO.getProductById(editId);
            if (p != null && (admin || p.getSellerId() == u.getId())) request.setAttribute("editProduct", p);
        }
        request.setAttribute("products", shown);
        request.setAttribute("totalCount", all.size());
        request.setAttribute("categories", categoryDAO.getAllCategories());
        render(request, response, "products.jsp", "products");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User u = user(request);
        boolean admin = "admin".equals(u.getRole());
        String action = param(request, "action");
        int id = intParam(request, "id", 0);

        switch (action) {
            case "add":
            case "update": {
                Product p = "update".equals(action) ? productDAO.getProductById(id) : new Product();
                if (p == null || ("update".equals(action) && !admin && p.getSellerId() != u.getId())) {
                    fail(request, "Product not found.");
                    break;
                }
                String error = fill(p, request);
                if (error == null && productDAO.skuExists(p.getSku(), p.getId())) error = "That SKU is already used by another product.";
                if (error != null) {
                    fail(request, error);
                    redirect(request, response, "update".equals(action) ? "products?edit=" + id : "products?add=1");
                    return;
                }
                boolean done = "add".equals(action)
                        ? productDAO.addProduct(p, u.getId())
                        : productDAO.updateProductFor(p, u.getId(), admin);
                if (done) {
                    log(request, "add".equals(action) ? "PRODUCT_ADDED" : "PRODUCT_UPDATED", "product", p.getId() > 0 ? p.getId() : null, p.getName());
                    ok(request, "\"" + p.getName() + "\" " + ("add".equals(action) ? "added to your inventory." : "updated."));
                } else fail(request, "Could not save the product.");
                break;
            }
            case "restock": {
                int qty = intParam(request, "qty", 0);
                if (qty <= 0 || qty > 100000) { fail(request, "Enter a quantity between 1 and 100000."); break; }
                if (productDAO.restock(id, qty, u.getId(), admin)) {
                    log(request, "PRODUCT_RESTOCKED", "product", id, "+" + qty);
                    ok(request, "Added " + qty + " units to stock.");
                } else fail(request, "Product not found.");
                break;
            }
            case "discount": {
                int d = intParam(request, "discount", -1);
                Product p = productDAO.getProductById(id);
                if (p == null || (!admin && p.getSellerId() != u.getId())) { fail(request, "Product not found."); break; }
                if (d < 0 || d > 90) { fail(request, "Discount must be between 0 and 90 percent."); break; }
                p.setDiscountPercent(d);
                productDAO.updateProductFor(p, u.getId(), admin);
                log(request, "PRODUCT_DISCOUNT", "product", id, d + "%");
                ok(request, d == 0 ? "Discount removed from \"" + p.getName() + "\"."
                        : d + "% off \"" + p.getName() + "\". Buyers now pay " + com.stockman.util.Web.money(p.getFinalPrice()) + ".");
                break;
            }
            case "hide":
            case "show": {
                boolean active = "show".equals(action);
                if (productDAO.setActive(id, active, u.getId(), admin)) {
                    log(request, active ? "PRODUCT_SHOWN" : "PRODUCT_HIDDEN", "product", id, null);
                    ok(request, active ? "Product is visible in the store again." : "Product hidden from the store.");
                } else fail(request, "Product not found.");
                break;
            }
            case "delete": {
                if (productDAO.hasOrders(id)) {
                    fail(request, "This product appears in past orders, so it can't be deleted. Use \"Hide\" instead.");
                } else if (productDAO.deleteProductForSeller(id, u.getId(), admin)) {
                    log(request, "PRODUCT_DELETED", "product", id, null);
                    ok(request, "Product deleted.");
                } else fail(request, "Product not found.");
                break;
            }
            default:
                fail(request, "Unknown action.");
        }
        redirect(request, response, back(request, "products"));
    }

    /** Copies and validates form fields into the product. Returns an error message or null. */
    private String fill(Product p, HttpServletRequest r) {
        String name = param(r, "name");
        double price = ValidationUtil.parseDouble(r.getParameter("price"), -1);
        int stock = ValidationUtil.parseInt(r.getParameter("stock"), -1);
        int min = ValidationUtil.parseInt(r.getParameter("minQty"), 1);
        int max = ValidationUtil.parseInt(r.getParameter("maxQty"), 100);
        int weight = ValidationUtil.parseInt(r.getParameter("weight"), 0);
        String image = param(r, "imageUrl");

        if (name.length() < 2 || name.length() > 150) return "Product name must be 2-150 characters.";
        if (price <= 0 || price > 10000000) return "Price must be greater than 0.";
        if (stock < 0 || stock > 1000000) return "Stock cannot be negative.";
        if (min < 1) return "Minimum order quantity must be at least 1.";
        if (max < min) return "Maximum order quantity must be at least the minimum.";
        int discount = ValidationUtil.parseInt(r.getParameter("discount"), 0);
        if (discount < 0 || discount > 90) return "Discount must be between 0 and 90 percent.";
        if (!image.isEmpty() && !(image.startsWith("http://") || image.startsWith("https://"))) return "Image URL must start with http:// or https://";

        p.setName(name);
        p.setSku(param(r, "sku"));
        p.setDescription(param(r, "description"));
        p.setPrice(Math.round(price * 100) / 100.0);
        p.setDiscountPercent(discount);
        p.setStockQuantity(stock);
        p.setCategoryId(intParam(r, "categoryId", 0));
        p.setImageUrl(image.isEmpty() ? null : image);
        p.setWeightGrams(Math.max(0, weight));
        p.setDimensions(param(r, "dimensions"));
        p.setMinOrderQty(min);
        p.setMaxOrderQty(max);
        if (p.getId() == 0) p.setActive(true);
        return null;
    }
}
