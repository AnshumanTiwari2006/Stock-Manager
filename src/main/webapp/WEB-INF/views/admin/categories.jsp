<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Categories";
    List<Category> categories = (List<Category>) request.getAttribute("categories");
    Category ec = (Category) request.getAttribute("editCategory");
    boolean editing = ec != null;
    if (ec == null) ec = new Category();
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Categories</div>
        <div class="page-subtitle">These appear as filters in the store and in the seller's product form.</div>
    </div>
</div>
<div class="grid-main-side">
    <div class="card">
        <div class="table-wrap"><table>
            <thead><tr><th>Order</th><th>Name</th><th>Description</th><th>Products</th><th class="text-right">Actions</th></tr></thead>
            <tbody>
            <% for (Category c : categories) { %>
                <tr><td class="muted-sm"><%= c.getDisplayOrder() %></td><td class="fw-700"><%= h(c.getName()) %><div class="muted-sm"><%= h(c.getSlug()) %></div></td><td class="muted-sm"><%= h(Web.orEmpty(c.getDescription(), "")) %></td><td><%= c.getProductCount() %></td>
                    <td class="text-right nowrap"><a class="btn btn-ghost btn-sm" href="admin/categories?edit=<%= c.getId() %>">Edit</a>
                        <form action="admin/categories" method="post" style="display:inline" data-confirm="Remove this category from the store? Its products stay but become uncategorised in filters."><%= csrf %><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="<%= c.getId() %>"><button class="btn btn-danger btn-sm">Remove</button></form></td></tr>
            <% } %>
            </tbody>
        </table></div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= editing ? "Edit category" : "Add a category" %></span><% if (editing) { %><a class="btn btn-ghost btn-sm" href="admin/categories">Cancel</a><% } %></div>
        <form class="card-pad" action="admin/categories" method="post">
            <%= csrf %><input type="hidden" name="action" value="<%= editing ? "update" : "add" %>"><% if (editing) { %><input type="hidden" name="id" value="<%= ec.getId() %>"><% } %>
            <div class="form-group"><label class="form-label">Name</label><input name="name" class="form-control" required minlength="2" maxlength="100" value="<%= h(ec.getName()) %>"></div>
            <div class="form-group"><label class="form-label">Description</label><textarea name="description" class="form-control" maxlength="500"><%= h(ec.getDescription()) %></textarea></div>
            <div class="form-group"><label class="form-label">Display order</label><input name="displayOrder" type="number" class="form-control" value="<%= ec.getDisplayOrder() %>"></div>
            <button class="btn btn-primary"><%= editing ? "Save" : "Add category" %></button>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
