<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Live board";
    List<Order> orders = (List<Order>) request.getAttribute("orders");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Live board</div>
        <div class="page-subtitle"><%= "admin".equals(role) ? "Every open order and where it is right now. Click one to watch its journey." : "Your orders and where each one is right now. Click one to watch its journey." %></div>
    </div>
    <div class="actions">
        <% if ("admin".equals(role)) { %><a class="btn btn-primary" href="admin/simulator">Start a simulation</a><% } %>
        <a class="btn btn-ghost" href="journey">Refresh</a>
    </div>
</div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Buyer</th><th>Progress (listed &rarr; delivered)</th><th>Status</th><th>Rider</th><th></th></tr></thead>
        <tbody>
        <% if (orders.isEmpty()) { %><tr><td colspan="6"><div class="empty-state"><div class="empty-icon">Nothing moving</div><div>No orders to show yet.</div></div></td></tr><% } %>
        <% for (Order o : orders) {
               int stage = com.stockman.dao.JourneyService.currentStage(o.getStatus(), null); %>
            <tr>
                <td><a class="row-link" href="journey?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= ago(o.getOrderDate()) %></div></td>
                <td><%= h(Web.orEmpty(o.getCustomerName(), o.getShippingName())) %></td>
                <td><div class="mini-track" title="Stage <%= Math.max(0, Math.min(stage, 8)) %> of 8">
                    <% for (int i = 0; i < 8; i++) { %><span class="<%= stage < 0 ? "" : (i < stage ? "on" : (i == stage ? "now" : "")) %>"></span><% } %>
                </div></td>
                <td><%= badge(o.getStatus()) %></td>
                <td><%= h(Web.orEmpty(o.getDeliveryPartnerName(), "-")) %></td>
                <td class="text-right"><a class="btn btn-ghost btn-sm" href="journey?id=<%= o.getId() %>">Watch</a></td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
