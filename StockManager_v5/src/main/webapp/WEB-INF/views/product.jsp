<%@ include file="/WEB-INF/layout/init.jspf" %><%
    Product p = (Product) request.getAttribute("product");
    String pageTitle = p.getName();
    String catName = p.getCategoryName() != null ? p.getCategoryName() : "Other";
    boolean canBuy = "client".equals(role) && p.isActive() && p.getStockQuantity() > 0;
    int min = Math.max(1, p.getMinOrderQty());
    int max = Math.min(p.getStockQuantity(), p.getMaxOrderQty() > 0 ? p.getMaxOrderQty() : 100);
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-subtitle"><a href="catalog" class="link">&larr; Back to store</a> &middot; <a class="link" href="catalog?cat=<%= p.getCategoryId() %>"><%= h(catName) %></a></div>
    </div>
</div>
<div class="card">
    <div class="pd">
        <div class="pd-img">
            <% if (p.getImageUrl() != null && !p.getImageUrl().isEmpty()) { %><img src="<%= h(p.getImageUrl()) %>" alt=""><% } else { %><%= h(catName.substring(0, 1).toUpperCase()) %><% } %>
        </div>
        <div>
            <div class="product-card-category"><%= h(catName) %></div>
            <h1 class="page-title" style="margin:.25rem 0 .5rem"><%= h(p.getName()) %></h1>
            <div class="muted-sm">Sold by <strong><%= h(Web.orEmpty(p.getSellerName(), "StockManager")) %></strong><% if (p.getSku() != null) { %> &middot; SKU <%= h(p.getSku()) %><% } %></div>
            <div class="product-price" style="font-size:2rem; margin:1rem 0 .5rem"><%= money(p.getFinalPrice()) %><% if (p.isDiscounted()) { %><span class="price-was"><%= money(p.getPrice()) %></span><span class="off-tag"><%= p.getDiscountPercent() %>% OFF</span><div class="muted-sm text-success">Seller discount: you save <%= money(p.getSavings()) %> per item</div><% } %></div>
            <div style="margin-bottom:1rem">
                <% if (!p.isActive()) { %><span class="badge badge-red">Not sold any more</span>
                <% } else if (p.getStockQuantity() <= 0) { %><span class="badge badge-red">Out of stock</span>
                <% } else if (p.getStockQuantity() < 10) { %><span class="badge badge-amber">Hurry, only <%= p.getStockQuantity() %> left</span>
                <% } else { %><span class="badge badge-green">In stock</span><% } %>
            </div>
            <p style="color:var(--text-secondary); line-height:1.7; white-space:pre-line"><%= h(Web.orEmpty(p.getDescription(), "No description provided.")) %></p>
            <dl class="kv" style="margin:1.25rem 0">
                <% if (p.getWeightGrams() > 0) { %><dt>Weight</dt><dd><%= p.getWeightGrams() %> g</dd><% } %>
                <% if (p.getDimensions() != null && !p.getDimensions().isEmpty()) { %><dt>Dimensions</dt><dd><%= h(p.getDimensions()) %></dd><% } %>
                <dt>Order limits</dt><dd><%= min %> to <%= p.getMaxOrderQty() %> per order</dd>
                <dt>Delivery</dt><dd>Free &middot; usually within 5 days &middot; 7-day returns</dd>
            </dl>
            <% if (canBuy) { %>
            <form action="cart" method="post" class="actions">
                <%= csrf %>
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="productId" value="<%= p.getId() %>">
                <label class="form-label" style="margin:0">Qty</label>
                <input type="number" name="qty" value="<%= min %>" min="<%= min %>" max="<%= max %>" class="form-control qty-input">
                <button class="btn btn-primary"><%= icon("cart") %> Add to cart</button>
            </form>
            <% } %>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
