<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Store";
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Category> categories = (List<Category>) request.getAttribute("categories");
    String q = (String) request.getAttribute("q");
    int cat = (Integer) request.getAttribute("cat");
    boolean canBuy = "client".equals(role);
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title"><%= canBuy ? "Browse the store" : "Storefront preview" %></div>
        <div class="page-subtitle"><%= canBuy ? "Find products from all our sellers and add them to your cart." : "This is what buyers see. Only buyer accounts can place orders." %></div>
    </div>
    <% if (canBuy) { %><a href="cart" class="btn btn-amber"><%= icon("cart") %> View cart</a><% } %>
</div>

<form class="filter-bar" method="get" action="catalog" style="margin-bottom:1rem;">
    <input type="text" name="q" value="<%= h(q) %>" class="form-control" placeholder="Search products, descriptions, SKU..." style="flex:1">
    <% if (cat > 0) { %><input type="hidden" name="cat" value="<%= cat %>"><% } %>
    <button class="btn btn-primary">Search</button>
    <% if (!q.isEmpty() || cat > 0) { %><a href="catalog" class="btn btn-ghost">Clear</a><% } %>
</form>

<div class="tabs">
    <a class="tab <%= cat == 0 ? "active" : "" %>" href="catalog?q=<%= h(java.net.URLEncoder.encode(q, "UTF-8")) %>">All</a>
    <% for (Category c : categories) { %>
        <a class="tab <%= cat == c.getId() ? "active" : "" %>" href="catalog?cat=<%= c.getId() %>&q=<%= h(java.net.URLEncoder.encode(q, "UTF-8")) %>"><%= h(c.getName()) %> <span class="tab-n"><%= c.getProductCount() %></span></a>
    <% } %>
</div>

<div class="products-grid">
<% if (products.isEmpty()) { %>
    <div class="empty-state" style="grid-column:1/-1">
        <div class="empty-icon">Nothing found</div>
        <div>No products match your search. Try another word or category.</div>
    </div>
<% } %>
<% for (Product p : products) {
       String catName = p.getCategoryName() != null ? p.getCategoryName() : "Other";
       boolean inStock = p.getStockQuantity() > 0; %>
    <div class="product-card">
        <a href="product?id=<%= p.getId() %>" class="product-card-img" style="text-decoration:none">
            <% if (p.getImageUrl() != null && !p.getImageUrl().isEmpty()) { %><img src="<%= h(p.getImageUrl()) %>" alt="" loading="lazy"><% } else { %><span><%= h(catName.substring(0, 1).toUpperCase()) %></span><% } %>
        </a>
        <div class="product-card-body">
            <div class="product-card-category"><%= h(catName) %></div>
            <a href="product?id=<%= p.getId() %>" class="product-card-name" style="text-decoration:none;color:inherit;display:block"><%= h(p.getName()) %></a>
            <div class="muted-sm">by <%= h(Web.orEmpty(p.getSellerName(), "StockManager")) %></div>
            <div class="product-card-footer">
                <div class="product-price"><%= money(p.getFinalPrice()) %><% if (p.isDiscounted()) { %><span class="price-was"><%= money(p.getPrice()) %></span><span class="off-tag">-<%= p.getDiscountPercent() %>%</span><% } %></div>
                <% if (!inStock) { %><span class="stock-badge-low">Out of stock</span>
                <% } else if (p.getStockQuantity() < 10) { %><span class="stock-badge-low">Only <%= p.getStockQuantity() %> left</span>
                <% } else { %><span class="stock-badge-ok">In stock</span><% } %>
            </div>
            <% if (canBuy && inStock) { %>
            <form action="cart" method="post" style="margin-top:.75rem; display:flex; gap:.4rem;">
                <%= csrf %>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="productId" value="<%= p.getId() %>">
                <input type="hidden" name="back" value="catalog<%= cat > 0 ? "?cat=" + cat : "" %>">
                <input type="number" name="qty" value="<%= Math.max(1, p.getMinOrderQty()) %>" min="<%= Math.max(1, p.getMinOrderQty()) %>" max="<%= Math.min(p.getStockQuantity(), p.getMaxOrderQty()) %>" class="form-control qty-input" aria-label="Quantity">
                <button type="submit" class="btn btn-primary" style="flex:1; font-size:.82rem;">Add to cart</button>
            </form>
            <% } else if (canBuy) { %>
                <button class="btn btn-ghost" style="width:100%; margin-top:.75rem;" disabled>Unavailable</button>
            <% } %>
        </div>
    </div>
<% } %>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
