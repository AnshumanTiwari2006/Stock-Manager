package com.stockman.servlets;

import com.stockman.dao.CategoryDAO;
import com.stockman.model.Category;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Admin: product categories shown in the store and in the seller's product form. */
@WebServlet("/admin/categories")
public class CategoriesServlet extends AppServlet {

    private final CategoryDAO categoryDAO = new CategoryDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("categories", categoryDAO.getAllCategories());
        int edit = intParam(request, "edit", 0);
        if (edit > 0) request.setAttribute("editCategory", categoryDAO.getCategoryById(edit));
        render(request, response, "admin/categories.jsp", "admin-categories");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String action = param(request, "action");
        int id = intParam(request, "id", 0);
        String name = param(request, "name");

        if ("add".equals(action) || "update".equals(action)) {
            if (name.length() < 2 || name.length() > 100) {
                fail(request, "Category name must be 2-100 characters.");
                redirect(request, response, "admin/categories");
                return;
            }
            Category c = "update".equals(action) ? categoryDAO.getCategoryById(id) : new Category();
            if (c == null) { fail(request, "Category not found."); redirect(request, response, "admin/categories"); return; }
            String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
            Category clash = categoryDAO.getCategoryBySlug(slug);
            if (clash != null && clash.getId() != c.getId()) {
                if (!clash.isActive() && "add".equals(action)) {      // re-enable a previously removed category
                    clash.setActive(true);
                    clash.setDescription(param(request, "description"));
                    categoryDAO.updateCategory(clash);
                    ok(request, "Category \"" + clash.getName() + "\" restored.");
                } else fail(request, "A category with that name already exists.");
                redirect(request, response, "admin/categories");
                return;
            }
            c.setName(name);
            c.setSlug(slug);
            c.setDescription(param(request, "description"));
            c.setDisplayOrder(intParam(request, "displayOrder", 0));
            c.setActive(true);
            boolean done = "add".equals(action) ? categoryDAO.addCategory(c) : categoryDAO.updateCategory(c);
            if (done) {
                log(request, "add".equals(action) ? "CATEGORY_ADDED" : "CATEGORY_UPDATED", "category", c.getId() > 0 ? c.getId() : null, name);
                ok(request, "Category saved.");
            } else fail(request, "Could not save the category.");
        } else if ("delete".equals(action)) {
            categoryDAO.deleteCategory(id);   // soft delete (hidden), products keep their link
            log(request, "CATEGORY_REMOVED", "category", id, null);
            ok(request, "Category removed from the store.");
        }
        redirect(request, response, "admin/categories");
    }
}
