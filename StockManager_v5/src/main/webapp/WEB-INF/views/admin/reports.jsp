<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Reports";
    int days = (Integer) request.getAttribute("days");
    List<Object[]> daily = (List<Object[]>) request.getAttribute("daily");
    List<Object[]> top = (List<Object[]>) request.getAttribute("topProducts");
    List<Object[]> sellers = (List<Object[]>) request.getAttribute("sellers");
    List<Object[]> riders = (List<Object[]>) request.getAttribute("riders");
    List<Product> lowStock = (List<Product>) request.getAttribute("lowStock");
    Map<String, Integer> sc = (Map<String, Integer>) request.getAttribute("statusCounts");
    double maxDay = 1, sum = 0; int cnt = 0;
    for (Object[] r : daily) { maxDay = Math.max(maxDay, (Double) r[1]); sum += (Double) r[1]; cnt += (Integer) r[2]; }
    double maxSeller = 1; for (Object[] s : sellers) maxSeller = Math.max(maxSeller, (Double) s[3]);
    int totalOrders = 0; for (int v : sc.values()) totalOrders += v;
    int cancelled = sc.get("cancelled") + sc.get("returned");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Reports</div>
        <div class="page-subtitle">Sales, best sellers, seller revenue and delivery performance.</div>
    </div>
    <div class="tabs" style="margin:0"><% for (int dd : new int[]{7, 30, 90}) { %><a class="tab <%= dd == days ? "active" : "" %>" href="admin/reports?days=<%= dd %>">Last <%= dd %> days</a><% } %>
        <button class="btn btn-ghost btn-sm no-print" onclick="window.print()">Print</button></div>
</div>

<div class="stats-grid">
    <div class="stat-card green"><div class="stat-icon"><%= icon("rupee") %></div><div class="stat-label">Sales, last <%= days %> days</div><div class="stat-value" style="font-size:1.6rem"><%= money(sum) %></div><div class="stat-sub"><%= cnt %> orders</div></div>
    <div class="stat-card blue"><div class="stat-icon"><%= icon("chart") %></div><div class="stat-label">Average order</div><div class="stat-value" style="font-size:1.6rem"><%= money(cnt > 0 ? sum / cnt : 0) %></div><div class="stat-sub">in this period</div></div>
    <div class="stat-card amber"><div class="stat-icon"><%= icon("rupee") %></div><div class="stat-label">All-time revenue</div><div class="stat-value" style="font-size:1.6rem"><%= money((Double) request.getAttribute("revenue")) %></div><div class="stat-sub"><%= totalOrders %> orders total</div></div>
    <div class="stat-card coral"><div class="stat-icon"><%= icon("undo") %></div><div class="stat-label">Cancelled / returned</div><div class="stat-value"><%= totalOrders > 0 ? Math.round(cancelled * 100.0 / totalOrders) : 0 %>%</div><div class="stat-sub"><%= cancelled %> orders</div></div>
</div>

<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("chart") %> Daily sales</span><span class="muted-sm">hover a bar for details</span></div>
    <div class="bars" style="height:220px">
    <% for (Object[] r : daily) { double v = (Double) r[1]; %>
        <div class="bar-col" title="<%= h(r[0]) %>: <%= money(v) %> (<%= r[2] %> orders)"><div class="bar" style="height:<%= Math.round(v / maxDay * 100) %>%"></div><% if (days <= 30) { %><div class="bar-label"><%= h(((String) r[0]).substring(0, 2)) %></div><% } %></div>
    <% } %>
    </div>
</div>

<div class="grid-2 section-gap">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("tag") %> Top products (all time)</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>#</th><th>Product</th><th>Units</th><th class="text-right">Revenue</th></tr></thead>
            <tbody>
            <% if (top.isEmpty()) { %><tr><td colspan="4" class="text-muted">No sales yet.</td></tr><% } %>
            <% int i = 1; for (Object[] t : top) { %><tr><td class="muted-sm"><%= i++ %></td><td class="fw-600"><%= h(t[0]) %><div class="muted-sm"><%= h(t[3]) %></div></td><td><%= t[1] %></td><td class="text-right nowrap"><%= money((Double) t[2]) %></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("users") %> Revenue by seller</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Seller</th><th>Orders</th><th>Share</th><th class="text-right">Revenue</th></tr></thead>
            <tbody>
            <% if (sellers.isEmpty()) { %><tr><td colspan="4" class="text-muted">No sales yet.</td></tr><% } %>
            <% for (Object[] s : sellers) { %><tr><td class="fw-600"><%= h(s[0]) %></td><td><%= s[1] %></td><td><div class="hbar"><span style="width:<%= Math.round((Double) s[3] / maxSeller * 100) %>%"></span></div></td><td class="text-right nowrap"><%= money((Double) s[3]) %></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
</div>

<div class="grid-2">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("truck") %> Delivery partners</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Rider</th><th>Delivered</th><th>Failed</th><th>Declined</th><th>Active</th><th>Success</th></tr></thead>
            <tbody>
            <% if (riders.isEmpty()) { %><tr><td colspan="6" class="text-muted">No delivery partners yet.</td></tr><% } %>
            <% for (Object[] r : riders) { int del = (Integer) r[1], f = (Integer) r[2]; %>
                <tr><td class="fw-600"><%= h(r[0]) %></td><td><%= del %></td><td><%= f %></td><td><%= r[3] %></td><td><%= r[4] %></td><td><%= del + f > 0 ? Math.round(del * 100.0 / (del + f)) + "%" : "-" %></td></tr>
            <% } %>
            </tbody>
        </table></div>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("alert") %> Restock soon</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><th>Seller</th><th>Stock</th></tr></thead>
            <tbody>
            <% if (lowStock.isEmpty()) { %><tr><td colspan="3" class="text-muted">Nothing is low.</td></tr><% } %>
            <% for (Product p : lowStock) { %><tr><td class="fw-600"><%= h(p.getName()) %></td><td><%= h(Web.orEmpty(p.getSellerName(), "-")) %></td><td><span class="badge <%= p.getStockQuantity() <= 0 ? "badge-red" : "badge-amber" %>"><%= p.getStockQuantity() %></span></td></tr><% } %>
            </tbody>
        </table></div>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
