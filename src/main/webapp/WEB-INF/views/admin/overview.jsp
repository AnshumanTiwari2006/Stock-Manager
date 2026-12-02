<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Admin overview";
    Map<String, Integer> sc = (Map<String, Integer>) request.getAttribute("statusCounts");
    List<Product> lowStock = (List<Product>) request.getAttribute("lowStock");
    List<Order> recent = (List<Order>) request.getAttribute("recentOrders");
    List<Object[]> daily = (List<Object[]>) request.getAttribute("daily");
    List<Map<String, Object>> activity = (List<Map<String, Object>>) request.getAttribute("activity");
    int pendingApprovals = (Integer) request.getAttribute("pendingApprovals");
    int openReturns = (Integer) request.getAttribute("openReturns");
    int toPack = sc.get("pending") + sc.get("confirmed");
    int ready = sc.get("processing");
    double maxDay = 1, sum = 0;
    for (Object[] r : daily) { maxDay = Math.max(maxDay, (Double) r[1]); sum += (Double) r[1]; }
    String[][] pipeline = {{"pending", "Placed"}, {"confirmed", "Packing"}, {"processing", "Ready to ship"}, {"assigned", "Rider assigned"}, {"picked_up", "Picked up"}, {"out_for_delivery", "Out for delivery"}, {"delivered", "Delivered"}, {"cancelled", "Cancelled"}, {"returned", "Returned"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Admin overview</div>
        <div class="page-subtitle">Everything happening across buyers, sellers and delivery partners.</div>
    </div>
    <div class="actions"><a href="admin/simulator" class="btn btn-secondary"><%= icon("chart") %> Simulator</a><a href="journey" class="btn btn-ghost"><%= icon("send") %> Live board</a><a href="admin/dispatch" class="btn btn-primary"><%= icon("truck") %> Dispatch</a><a href="admin/reports" class="btn btn-ghost"><%= icon("chart") %> Reports</a></div>
</div>

<div class="stats-grid">
    <div class="stat-card green"><div class="stat-icon"><%= icon("rupee") %></div><div class="stat-label">Revenue</div><div class="stat-value" style="font-size:1.6rem"><%= money((Double) request.getAttribute("revenue")) %></div><div class="stat-sub">excl. cancelled &amp; returned</div></div>
    <div class="stat-card blue"><div class="stat-icon"><%= icon("file") %></div><div class="stat-label">Orders</div><div class="stat-value"><%= request.getAttribute("orderCount") %></div><div class="stat-sub"><%= sc.get("delivered") %> delivered</div></div>
    <div class="stat-card amber"><div class="stat-icon"><%= icon("users") %></div><div class="stat-label">Accounts</div><div class="stat-value"><%= (Integer) request.getAttribute("countClients") + (Integer) request.getAttribute("countSellers") + (Integer) request.getAttribute("countRiders") + (Integer) request.getAttribute("countAdmins") %></div><div class="stat-sub"><%= request.getAttribute("countClients") %> buyers &middot; <%= request.getAttribute("countSellers") %> sellers &middot; <%= request.getAttribute("countRiders") %> riders</div></div>
    <div class="stat-card coral"><div class="stat-icon"><%= icon("box") %></div><div class="stat-label">Live products</div><div class="stat-value"><%= request.getAttribute("productCount") %></div><div class="stat-sub"><%= lowStock.size() %> low on stock</div></div>
</div>

<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("alert") %> Needs your attention</span></div>
    <div class="card-pad actions">
        <a class="tab <%= ready > 0 ? "active" : "" %>" href="admin/dispatch"><%= ready %> ready to dispatch</a>
        <a class="tab" href="admin/orders?status=pending"><%= toPack %> waiting for sellers to pack</a>
        <a class="tab <%= pendingApprovals > 0 ? "active" : "" %>" href="admin/users?status=inactive"><%= pendingApprovals %> account<%= pendingApprovals == 1 ? "" : "s" %> awaiting approval</a>
        <a class="tab <%= openReturns > 0 ? "active" : "" %>" href="admin/returns?status=requested"><%= openReturns %> open returns</a>
        <a class="tab" href="products?stock=low"><%= lowStock.size() %> low-stock products</a>
    </div>
</div>

<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("send") %> Order pipeline</span></div>
    <div class="card-pad actions">
    <% for (String[] p : pipeline) { %>
        <a class="tab" href="admin/orders?status=<%= p[0] %>"><%= p[1] %> <span class="tab-n"><%= sc.get(p[0]) %></span></a>
    <% } %>
    </div>
</div>

<div class="grid-2 section-gap">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("chart") %> Sales, last 14 days</span><span class="muted-sm"><%= money(sum) %></span></div>
        <div class="bars">
        <% for (Object[] r : daily) { double v = (Double) r[1]; %>
            <div class="bar-col" title="<%= h(r[0]) %>: <%= money(v) %> (<%= r[2] %> orders)"><div class="bar" style="height:<%= Math.round(v / maxDay * 100) %>%"></div><div class="bar-label"><%= h(((String) r[0]).substring(0, 2)) %></div></div>
        <% } %>
        </div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("list") %> Recent activity</span><a class="btn btn-ghost btn-sm" href="admin/audit">Audit log</a></div>
        <div class="table-wrap"><table><tbody>
        <% if (activity.isEmpty()) { %><tr><td class="text-muted">No activity yet.</td></tr><% } %>
        <% for (Map<String, Object> a : activity) { %>
            <tr><td><span class="fw-600"><%= h(Web.orEmpty((String) a.get("username"), "guest")) %></span> <span class="pill-note"><%= h(a.get("action")) %></span><% if (a.get("entityId") != null) { %> <span class="muted-sm"><%= h(a.get("entityType")) %> #<%= a.get("entityId") %></span><% } %></td>
                <td class="muted-sm nowrap text-right"><%= ago((java.sql.Timestamp) a.get("createdAt")) %></td></tr>
        <% } %>
        </tbody></table></div>
    </div>
</div>

<div class="grid-2">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("file") %> Latest orders</span><a class="btn btn-ghost btn-sm" href="admin/orders">All orders</a></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Order</th><th>Buyer</th><th>Total</th><th>Status</th></tr></thead>
            <tbody><% for (Order o : recent) { %>
                <tr><td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= ago(o.getOrderDate()) %></div></td><td><%= h(Web.orEmpty(o.getCustomerName(), o.getCustomerUsername())) %></td><td class="nowrap"><%= money(o.getTotalAmount()) %></td><td><%= badge(o.getStatus()) %></td></tr>
            <% } %></tbody>
        </table></div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("alert") %> Low stock</span><a class="btn btn-ghost btn-sm" href="products?stock=low">Inventory</a></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><th>Seller</th><th>Stock</th></tr></thead>
            <tbody>
            <% if (lowStock.isEmpty()) { %><tr><td colspan="3" class="text-muted">Everything is well stocked.</td></tr><% } %>
            <% for (Product p : lowStock) { %><tr><td class="fw-600"><%= h(p.getName()) %></td><td><%= h(Web.orEmpty(p.getSellerName(), "-")) %></td><td><span class="badge <%= p.getStockQuantity() <= 0 ? "badge-red" : "badge-amber" %>"><%= p.getStockQuantity() %></span></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
