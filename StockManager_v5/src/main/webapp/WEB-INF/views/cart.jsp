<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "My cart";
    List<CartItem> lines = (List<CartItem>) request.getAttribute("lines");
    List<String> problems = (List<String>) request.getAttribute("problems");
    double total = (Double) request.getAttribute("total");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">My cart</div>
        <div class="page-subtitle">Prices and stock are checked again when you place the order.</div>
    </div>
    <a href="catalog" class="btn btn-ghost">Continue shopping</a>
</div>

<% for (String pr : problems) { %><div class="alert alert-amber"><%= h(pr) %></div><% } %>

<div class="grid-main-side">
    <div class="card">
        <div class="card-header">
            <span class="card-title"><%= icon("cart") %> Items (<%= lines.size() %>)</span>
            <% if (!lines.isEmpty()) { %>
            <form action="cart" method="post" data-confirm="Remove everything from your cart?"><%= csrf %><input type="hidden" name="action" value="clear"><button class="btn btn-ghost btn-sm" style="color:var(--accent-rose)">Clear cart</button></form>
            <% } %>
        </div>
        <% if (lines.isEmpty()) { %>
            <div class="empty-state">
                <div class="empty-icon">Your cart is empty</div>
                <div style="margin-bottom:1rem;">Add something from the store to get started.</div>
                <a href="catalog" class="btn btn-primary">Browse products</a>
            </div>
        <% } else { %>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><th>Price</th><th>Quantity</th><th class="text-right">Subtotal</th><th></th></tr></thead>
            <tbody>
            <% for (CartItem ci : lines) { Product p = ci.getProduct(); %>
                <tr>
                    <td><a class="row-link" href="product?id=<%= p.getId() %>"><%= h(p.getName()) %></a>
                        <div class="muted-sm"><%= h(Web.orEmpty(p.getCategoryName(), "Other")) %> &middot; by <%= h(Web.orEmpty(p.getSellerName(), "-")) %></div></td>
                    <td class="nowrap"><%= money(p.getFinalPrice()) %><% if (p.isDiscounted()) { %><div class="muted-sm"><s><%= money(p.getPrice()) %></s> &middot; <%= p.getDiscountPercent() %>% off</div><% } %></td>
                    <td>
                        <form action="cart" method="post" class="inline-form">
                            <%= csrf %>
                            <input type="hidden" name="action" value="update">
                            <input type="hidden" name="productId" value="<%= p.getId() %>">
                            <input type="number" name="qty" value="<%= ci.getQuantity() %>" min="0" max="<%= Math.max(1, ci.getMaxAllowed()) %>" class="form-control qty-input" onchange="this.form.submit()">
                            <noscript><button class="btn btn-ghost btn-sm">Update</button></noscript>
                        </form>
                    </td>
                    <td class="text-right nowrap fw-700"><%= money(ci.getSubtotal()) %></td>
                    <td class="text-right">
                        <form action="cart" method="post"><%= csrf %><input type="hidden" name="action" value="remove"><input type="hidden" name="productId" value="<%= p.getId() %>"><button class="btn btn-danger btn-sm">Remove</button></form>
                    </td>
                </tr>
            <% } %>
            </tbody>
        </table></div>
        <% } %>
    </div>

    <div class="card">
        <div class="card-header"><span class="card-title">Order summary</span></div>
        <div class="card-pad">
            <div class="flex justify-between mb-1 text-muted"><span>Items</span><span><%= money(total) %></span></div>
            <div class="flex justify-between mb-1 text-muted"><span>Delivery</span><span class="text-success">Free</span></div>
            <hr class="divider">
            <div class="flex justify-between mb-3 fw-800 text-lg"><span>Total</span><span><%= money(total) %></span></div>
            <% if (!lines.isEmpty() && problems.isEmpty()) { %>
                <a href="checkout" class="btn btn-primary w-full" style="justify-content:center">Proceed to checkout</a>
            <% } else { %>
                <button class="btn btn-ghost w-full" disabled><%= lines.isEmpty() ? "Cart is empty" : "Fix the items above first" %></button>
            <% } %>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
