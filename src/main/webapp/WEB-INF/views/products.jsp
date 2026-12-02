<%@ include file="/WEB-INF/layout/init.jspf" %><%
    boolean admin = "admin".equals(role);
    String pageTitle = admin ? "All products" : "My inventory";
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Category> categories = (List<Category>) request.getAttribute("categories");
    Product ep = (Product) request.getAttribute("editProduct");
    boolean showForm = ep != null || request.getParameter("add") != null;
    boolean editing = ep != null;
    if (ep == null) ep = new Product();
    String q = request.getParameter("q") == null ? "" : request.getParameter("q");
    String stock = request.getParameter("stock") == null ? "" : request.getParameter("stock");
    int cat = Web.intParam(request, "cat", 0);
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title"><%= admin ? "All products" : "My inventory" %></div>
        <div class="page-subtitle"><%= admin ? "Every product from every seller. You can edit, restock or hide any of them." : "Add products, keep stock up to date, and hide items you don't sell any more." %></div>
    </div>
    <% if (!showForm) { %><a href="products?add=1" class="btn btn-primary"><%= icon("plus") %> Add product</a><% } %>
</div>

<% if (showForm) { %>
<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= editing ? "Edit \"" + h(ep.getName()) + "\"" : "Add a new product" %></span><a href="products" class="btn btn-ghost btn-sm">Cancel</a></div>
    <form class="card-pad" action="products" method="post">
        <%= csrf %>
        <input type="hidden" name="action" value="<%= editing ? "update" : "add" %>">
        <% if (editing) { %><input type="hidden" name="id" value="<%= ep.getId() %>"><% } %>
        <div class="form-row">
            <div class="form-group" style="grid-column: span 2"><label class="form-label">Product name *</label><input name="name" class="form-control" required minlength="2" maxlength="150" value="<%= h(ep.getName()) %>" placeholder="e.g. Wireless Keyboard"></div>
            <div class="form-group"><label class="form-label">Category</label>
                <select name="categoryId" class="form-control"><option value="0">Uncategorised</option>
                <% for (Category c : categories) { %><option value="<%= c.getId() %>"<%= sel(c.getId() == ep.getCategoryId()) %>><%= h(c.getName()) %></option><% } %>
                </select></div>
            <div class="form-group"><label class="form-label">SKU (optional, unique)</label><input name="sku" class="form-control" maxlength="50" value="<%= h(ep.getSku()) %>" placeholder="e.g. KB-001"></div>
        </div>
        <div class="form-row">
            <div class="form-group"><label class="form-label">Price (&#8377;) *</label><input name="price" type="number" step="0.01" min="0.01" class="form-control" required value="<%= editing ? String.format("%.2f", ep.getPrice()) : "" %>"></div>
            <div class="form-group"><label class="form-label">Stock quantity *</label><input name="stock" type="number" min="0" class="form-control" required value="<%= editing ? ep.getStockQuantity() : 0 %>"></div>
            <div class="form-group"><label class="form-label">Min per order</label><input name="minQty" type="number" min="1" class="form-control" value="<%= ep.getMinOrderQty() %>"></div>
            <div class="form-group"><label class="form-label">Discount % (0-90)</label><input name="discount" type="number" min="0" max="90" class="form-control" value="<%= ep.getDiscountPercent() %>"></div>
            <div class="form-group"><label class="form-label">Max per order</label><input name="maxQty" type="number" min="1" class="form-control" value="<%= ep.getMaxOrderQty() %>"></div>
        </div>
        <div class="form-group"><label class="form-label">Description</label><textarea name="description" class="form-control" maxlength="2000" placeholder="What is it, what's in the box, key features"><%= h(ep.getDescription()) %></textarea></div>
        <div class="form-row">
            <div class="form-group" style="grid-column: span 2"><label class="form-label">Image URL (optional)</label><input name="imageUrl" type="url" class="form-control" maxlength="500" value="<%= h(ep.getImageUrl()) %>" placeholder="https://..."></div>
            <div class="form-group"><label class="form-label">Weight (grams)</label><input name="weight" type="number" min="0" class="form-control" value="<%= ep.getWeightGrams() %>"></div>
            <div class="form-group"><label class="form-label">Dimensions</label><input name="dimensions" class="form-control" maxlength="100" value="<%= h(ep.getDimensions()) %>" placeholder="e.g. 30x10x3 cm"></div>
        </div>
        <button class="btn btn-primary"><%= editing ? "Save changes" : "Add product" %></button>
    </form>
</div>
<% } %>

<form class="filter-bar" method="get" action="products">
    <input type="text" name="q" value="<%= h(q) %>" class="form-control" placeholder="Search by name or SKU" style="flex:1">
    <select name="cat" class="form-control" style="width:auto"><option value="0">All categories</option>
        <% for (Category c : categories) { %><option value="<%= c.getId() %>"<%= sel(cat == c.getId()) %>><%= h(c.getName()) %></option><% } %></select>
    <select name="stock" class="form-control" style="width:auto">
        <option value="">Any stock</option><option value="low"<%= sel("low".equals(stock)) %>>Low (1-9)</option><option value="out"<%= sel("out".equals(stock)) %>>Out of stock</option><option value="hidden"<%= sel("hidden".equals(stock)) %>>Hidden from store</option></select>
    <button class="btn btn-secondary">Filter</button>
</form>

<div class="card">
    <div class="card-header"><span class="card-title"><%= icon("box") %> <%= products.size() %> of <%= request.getAttribute("totalCount") %> products</span></div>
    <div class="table-wrap"><table>
        <thead><tr><th>Product</th><% if (admin) { %><th>Seller</th><% } %><th>Category</th><th>Price</th><th>Discount</th><th>Stock</th><th>Quick restock</th><th class="text-right">Actions</th></tr></thead>
        <tbody>
        <% if (products.isEmpty()) { %><tr><td colspan="8"><div class="empty-state"><div class="empty-icon">No products</div><div>Nothing matches. <a class="link" href="products?add=1">Add your first product</a>.</div></div></td></tr><% } %>
        <% for (Product p : products) { %>
            <tr style="<%= p.isActive() ? "" : "opacity:.55" %>">
                <td><a class="row-link" href="products?edit=<%= p.getId() %>"><%= h(p.getName()) %></a>
                    <div class="muted-sm"><%= h(Web.orEmpty(p.getSku(), "no SKU")) %><%= p.isActive() ? "" : " &middot; <strong>hidden</strong>" %></div></td>
                <% if (admin) { %><td><%= h(Web.orEmpty(p.getSellerName(), "-")) %></td><% } %>
                <td><span class="badge badge-blue"><%= h(Web.orEmpty(p.getCategoryName(), "None")) %></span></td>
                <td class="nowrap fw-600"><%= money(p.getFinalPrice()) %><% if (p.isDiscounted()) { %><div class="muted-sm"><s><%= money(p.getPrice()) %></s></div><% } %></td>
                <td><form action="products" method="post" class="inline-form"><%= csrf %><input type="hidden" name="action" value="discount"><input type="hidden" name="id" value="<%= p.getId() %>">
                    <input type="number" name="discount" min="0" max="90" value="<%= p.getDiscountPercent() %>" class="form-control" style="width:64px" aria-label="Discount percent"><button class="btn btn-ghost btn-sm">%</button></form></td>
                <td><span class="badge <%= p.getStockQuantity() <= 0 ? "badge-red" : p.getStockQuantity() < 10 ? "badge-amber" : "badge-green" %>"><%= p.getStockQuantity() %></span></td>
                <td><form action="products" method="post" class="inline-form"><%= csrf %><input type="hidden" name="action" value="restock"><input type="hidden" name="id" value="<%= p.getId() %>">
                    <input type="number" name="qty" min="1" value="10" class="form-control qty-input" aria-label="Units to add"><button class="btn btn-ghost btn-sm">+ Add</button></form></td>
                <td class="text-right nowrap">
                    <a class="btn btn-ghost btn-sm" href="products?edit=<%= p.getId() %>">Edit</a>
                    <form action="products" method="post" style="display:inline"><%= csrf %><input type="hidden" name="action" value="<%= p.isActive() ? "hide" : "show" %>"><input type="hidden" name="id" value="<%= p.getId() %>"><button class="btn btn-ghost btn-sm"><%= p.isActive() ? "Hide" : "Show" %></button></form>
                    <form action="products" method="post" style="display:inline" data-confirm="Delete this product permanently?"><%= csrf %><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="<%= p.getId() %>"><button class="btn btn-danger btn-sm">Delete</button></form>
                </td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
