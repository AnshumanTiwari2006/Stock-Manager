<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Seller dashboard";
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    List<Order> toPack = (List<Order>) request.getAttribute("toPack");
    List<Product> lowList = (List<Product>) request.getAttribute("lowList");
    List<Object[]> daily = (List<Object[]>) request.getAttribute("daily");
    List<Object[]> top = (List<Object[]>) request.getAttribute("topProducts");
    double maxDay = 1; double sum14 = 0;
    for (Object[] r : daily) { maxDay = Math.max(maxDay, (Double) r[1]); sum14 += (Double) r[1]; }
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Hello, <%= h(nameOf(user)) %></div>
        <div class="page-subtitle">Here's what needs your attention today.</div>
    </div>
    <div class="actions">
        <a href="seller-orders" class="btn btn-secondary"><%= icon("send") %> Orders to send</a>
        <a href="products?add=1" class="btn btn-primary"><%= icon("plus") %> Add product</a>
    </div>
</div>

<div class="stats-grid">
    <div class="stat-card coral"><div class="stat-icon"><%= icon("send") %></div><div class="stat-label">To pack now</div><div class="stat-value"><%= toPack.size() %></div><div class="stat-sub"><a class="link" href="seller-orders">Open the queue &rarr;</a></div></div>
    <div class="stat-card green"><div class="stat-icon"><%= icon("rupee") %></div><div class="stat-label">Total sales</div><div class="stat-value" style="font-size:1.6rem"><%= money((Double) request.getAttribute("totalRevenue")) %></div><div class="stat-sub"><%= request.getAttribute("totalOrders") %> orders &middot; <%= request.getAttribute("deliveredOrders") %> delivered</div></div>
    <div class="stat-card blue"><div class="stat-icon"><%= icon("box") %></div><div class="stat-label">Products live</div><div class="stat-value"><%= request.getAttribute("liveProducts") %> <span class="muted-sm">/ <%= request.getAttribute("totalProducts") %></span></div><div class="stat-sub"><%= String.format("%,d", (Integer) request.getAttribute("totalStock")) %> units in stock</div></div>
    <div class="stat-card amber"><div class="stat-icon"><%= icon("alert") %></div><div class="stat-label">Stock alerts</div><div class="stat-value"><%= (Integer) request.getAttribute("lowStockCount") + (Integer) request.getAttribute("outOfStock") %></div><div class="stat-sub"><%= request.getAttribute("lowStockCount") %> low &middot; <%= request.getAttribute("outOfStock") %> out of stock</div></div>
</div>

<% if (!toPack.isEmpty()) { %>
<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("send") %> Orders waiting for you to pack</span><a class="btn btn-ghost btn-sm" href="seller-orders">See all</a></div>
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Placed</th><th>Ship to</th><th>Your items</th><th>Your share</th><th></th></tr></thead>
        <tbody><% for (Order o : toPack) { %>
            <tr><td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a></td>
                <td class="nowrap"><%= ago(o.getOrderDate()) %></td>
                <td><%= h(o.getShippingName()) %><div class="muted-sm"><%= h(o.getShippingAddress()) %></div></td>
                <td><%= o.getSellerItemCount() %> units</td>
                <td class="fw-700 nowrap"><%= money(o.getSellerSubtotal()) %></td>
                <td class="text-right"><form action="seller-orders" method="post"><%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="tab" value="topack"><button class="btn btn-success btn-sm">Mark packed</button></form></td></tr>
        <% } %></tbody>
    </table></div>
</div>
<% } %>

<div class="grid-2 section-gap">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("chart") %> Sales, last 14 days</span><span class="muted-sm"><%= money(sum14) %></span></div>
        <div class="bars">
        <% for (Object[] r : daily) { double v = (Double) r[1]; %>
            <div class="bar-col" title="<%= h(r[0]) %>: <%= money(v) %> (<%= r[2] %> orders)">
                <div class="bar" style="height:<%= Math.round(v / maxDay * 100) %>%"></div>
                <div class="bar-label"><%= h(((String) r[0]).substring(0, 2)) %></div>
            </div>
        <% } %>
        </div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("tag") %> Best sellers</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><th>Units</th><th class="text-right">Revenue</th></tr></thead>
            <tbody>
            <% if (top.isEmpty()) { %><tr><td colspan="3" class="text-muted">No sales yet.</td></tr><% } %>
            <% for (Object[] t : top) { %><tr><td class="fw-600"><%= h(t[0]) %></td><td><%= t[1] %></td><td class="text-right nowrap"><%= money((Double) t[2]) %></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
</div>

<div class="grid-2">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("alert") %> Low or out of stock</span><a class="btn btn-ghost btn-sm" href="products?stock=low">Inventory</a></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><th>Stock</th><th>Restock</th></tr></thead>
            <tbody>
            <% if (lowList.isEmpty()) { %><tr><td colspan="3" class="text-muted">All products are well stocked.</td></tr><% } %>
            <% for (Product p : lowList) { %>
                <tr><td class="fw-600"><%= h(p.getName()) %></td>
                    <td><span class="badge <%= p.getStockQuantity() <= 0 ? "badge-red" : "badge-amber" %>"><%= p.getStockQuantity() %> left</span></td>
                    <td><form action="products" method="post" class="inline-form"><%= csrf %><input type="hidden" name="action" value="restock"><input type="hidden" name="id" value="<%= p.getId() %>"><input type="hidden" name="back" value="seller-dashboard">
                        <input type="number" name="qty" min="1" value="20" class="form-control qty-input"><button class="btn btn-amber btn-sm">Add</button></form></td></tr>
            <% } %>
            </tbody>
        </table></div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("file") %> Recent orders</span><a class="btn btn-ghost btn-sm" href="seller-orders?tab=all">View all</a></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Order</th><th>Your share</th><th>Status</th></tr></thead>
            <tbody>
            <% if (orders.isEmpty()) { %><tr><td colspan="3" class="text-muted">No orders yet.</td></tr><% } %>
            <% for (Order o : orders) { %><tr><td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= dt(o.getOrderDate()) %></div></td><td class="nowrap"><%= money(o.getSellerSubtotal()) %></td><td><%= badge(o.getStatus()) %></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
