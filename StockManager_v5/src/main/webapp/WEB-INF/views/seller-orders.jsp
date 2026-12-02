<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Orders to send";
    List<Order> orders = (List<Order>) request.getAttribute("orders");
    Map<String, Integer> counts = (Map<String, Integer>) request.getAttribute("counts");
    String tab = (String) request.getAttribute("tab");
    String[][] tabs = {{"topack", "To pack"}, {"ready", "Packed, waiting for pickup"}, {"shipping", "On the way"}, {"delivered", "Delivered"}, {"cancelled", "Cancelled / returned"}, {"all", "All"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Orders to send</div>
        <div class="page-subtitle">Only your own products are shown. Pack them, then a delivery partner collects the parcel.</div>
    </div>
</div>
<div class="tabs">
<% for (String[] t : tabs) { %>
    <a class="tab <%= t[0].equals(tab) ? "active" : "" %>" href="seller-orders?tab=<%= t[0] %>"><%= t[1] %> <span class="tab-n"><%= counts.get(t[0]) %></span></a>
<% } %>
</div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Placed</th><th>Ship to</th><th>Your items</th><th>Your share</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <% if (orders.isEmpty()) { %><tr><td colspan="7"><div class="empty-state"><div class="empty-icon">Nothing here</div><div><%= "topack".equals(tab) ? "You're all caught up. No orders are waiting to be packed." : "No orders in this list." %></div></div></td></tr><% } %>
        <% for (Order o : orders) { boolean canPack = !o.isSellerPacked() && Arrays.asList("pending", "confirmed").contains(o.getStatus()); %>
            <tr>
                <td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm"><%= h(o.getTrackingNumber()) %></div></td>
                <td class="nowrap"><%= dt(o.getOrderDate()) %></td>
                <td><%= h(o.getShippingName()) %><div class="muted-sm" style="max-width:260px"><%= h(o.getShippingAddress()) %></div></td>
                <td><%= o.getSellerItemCount() %> units<div class="muted-sm"><%= o.isSellerPacked() ? "packed" : "not packed" %></div></td>
                <td class="fw-700 nowrap"><%= money(o.getSellerSubtotal()) %></td>
                <td><%= badge(o.getStatus()) %><% if (o.getDeliveryPartnerName() != null) { %><div class="muted-sm">Rider: <%= h(o.getDeliveryPartnerName()) %></div><% } %></td>
                <td class="text-right nowrap">
                    <% if (canPack) { %>
                    <form action="seller-orders" method="post" style="display:inline"><%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="tab" value="<%= h(tab) %>"><button class="btn btn-success btn-sm">Mark packed</button></form>
                    <% } %>
                    <a class="btn btn-ghost btn-sm" href="journey?id=<%= o.getId() %>">Journey</a>
                    <a class="btn btn-ghost btn-sm" href="order?id=<%= o.getId() %>">Open</a>
                </td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
