<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "My orders";
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    String status = (String) request.getAttribute("status");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">My orders</div>
        <div class="page-subtitle">Track deliveries, cancel before dispatch, or request a return within 7 days.</div>
    </div>
    <a class="btn btn-primary" href="catalog">Continue shopping</a>
</div>
<div class="tabs">
    <a class="tab <%= status.isEmpty() ? "active" : "" %>" href="my-orders">All</a>
    <a class="tab <%= "active".equals(status) ? "active" : "" %>" href="my-orders?status=active">In progress</a>
    <a class="tab <%= "delivered".equals(status) ? "active" : "" %>" href="my-orders?status=delivered">Delivered</a>
    <a class="tab <%= "cancelled".equals(status) ? "active" : "" %>" href="my-orders?status=cancelled">Cancelled</a>
</div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Placed</th><th>Total</th><th>Payment</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <% if (orders.isEmpty()) { %>
            <tr><td colspan="6"><div class="empty-state"><div class="empty-icon">No orders</div><div>Nothing here yet. <a class="link" href="catalog">Visit the store</a>.</div></div></td></tr>
        <% } %>
        <% for (Order o : orders) { %>
            <tr>
                <td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= h(o.getTrackingNumber()) %></div></td>
                <td class="nowrap"><%= dt(o.getOrderDate()) %></td>
                <td class="fw-700 nowrap"><%= money(o.getTotalAmount()) %></td>
                <td><%= h("cod".equals(o.getPaymentMethod()) ? "Cash on delivery" : Web.orEmpty(o.getPaymentMethod(), "").toUpperCase()) %><div class="muted-sm"><%= h(label(o.getPaymentStatus())) %></div></td>
                <td><%= badge(o.getStatus()) %>
                    <% if (o.getDeliveryPartnerName() != null && !"delivered".equals(o.getStatus())) { %><div class="muted-sm">Rider: <%= h(o.getDeliveryPartnerName()) %></div><% } %></td>
                <td class="text-right nowrap"><a class="btn btn-ghost btn-sm" href="journey?id=<%= o.getId() %>">Track</a> <a class="btn btn-ghost btn-sm" href="order?id=<%= o.getId() %>">Details</a></td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
