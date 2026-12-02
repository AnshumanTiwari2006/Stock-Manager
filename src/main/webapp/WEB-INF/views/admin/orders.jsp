<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "All orders";
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    Map<String, Integer> sc = (Map<String, Integer>) request.getAttribute("statusCounts");
    String status = (String) request.getAttribute("status"), q = (String) request.getAttribute("q");
    String[][] tabs = {{"", "All"}, {"active", "Open"}, {"pending", "Placed"}, {"confirmed", "Packing"}, {"processing", "Ready to ship"}, {"shipping", "With rider"}, {"delivered", "Delivered"}, {"cancelled", "Cancelled"}, {"returned", "Returned"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">All orders</div>
        <div class="page-subtitle">Open any order to see items, history, delivery attempts, or to cancel / correct it.</div>
    </div>
    <a href="admin/dispatch" class="btn btn-primary"><%= icon("truck") %> Dispatch (<%= sc.get("processing") %> ready)</a>
</div>
<form class="filter-bar" method="get" action="admin/orders">
    <input name="q" value="<%= h(q) %>" class="form-control" placeholder="Order number, tracking number, buyer name" style="flex:1">
    <input type="hidden" name="status" value="<%= h(status) %>">
    <button class="btn btn-secondary">Search</button>
    <% if (!q.isEmpty()) { %><a class="btn btn-ghost" href="admin/orders?status=<%= h(status) %>">Clear</a><% } %>
</form>
<div class="tabs">
<% for (String[] t : tabs) { Integer n = sc.get(t[0]); %>
    <a class="tab <%= t[0].equals(status) ? "active" : "" %>" href="admin/orders?status=<%= t[0] %>&q=<%= h(java.net.URLEncoder.encode(q, "UTF-8")) %>"><%= t[1] %><% if (n != null) { %> <span class="tab-n"><%= n %></span><% } %></a>
<% } %>
</div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Buyer</th><th>Ship to</th><th>Total</th><th>Payment</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <% if (orders.isEmpty()) { %><tr><td colspan="7"><div class="empty-state"><div class="empty-icon">No orders</div><div>No orders match.</div></div></td></tr><% } %>
        <% for (Order o : orders) { %>
            <tr>
                <td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= dt(o.getOrderDate()) %></div></td>
                <td><%= h(Web.orEmpty(o.getCustomerName(), o.getCustomerUsername())) %><div class="muted-sm">@<%= h(o.getCustomerUsername()) %></div></td>
                <td><div class="muted-sm" style="max-width:240px"><%= h(o.getShippingAddress()) %></div></td>
                <td class="nowrap fw-700"><%= money(o.getTotalAmount()) %></td>
                <td><%= h("cod".equals(o.getPaymentMethod()) ? "COD" : Web.orEmpty(o.getPaymentMethod(), "").toUpperCase()) %><div class="muted-sm"><%= h(label(o.getPaymentStatus())) %></div></td>
                <td><%= badge(o.getStatus()) %><% if (o.getDeliveryPartnerName() != null) { %><div class="muted-sm">Rider: <%= h(o.getDeliveryPartnerName()) %></div><% } %></td>
                <td class="text-right nowrap"><a class="btn btn-ghost btn-sm" href="journey?id=<%= o.getId() %>">Journey</a> <a class="btn btn-ghost btn-sm" href="order?id=<%= o.getId() %>">Open</a></td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
