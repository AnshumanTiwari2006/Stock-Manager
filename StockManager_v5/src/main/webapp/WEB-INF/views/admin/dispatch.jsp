<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Dispatch";
    List<Order> ready = (List<Order>) request.getAttribute("readyOrders");
    List<User> partners = (List<User>) request.getAttribute("partners");
    Map<Integer, Integer> load = (Map<Integer, Integer>) request.getAttribute("load");
    List<DeliveryAssignment> assignments = (List<DeliveryAssignment>) request.getAttribute("assignments");
    String filter = (String) request.getAttribute("filter");
    int waiting = (Integer) request.getAttribute("waitingOrders");
    String[][] tabs = {{"active", "In progress"}, {"assigned", "Waiting for rider"}, {"delivered", "Delivered"}, {"failed", "Failed"}, {"declined", "Declined"}, {"all", "All"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Dispatch</div>
        <div class="page-subtitle">Assign packed orders to delivery partners. Riders in the same city as the buyer are listed first.</div>
    </div>
    <a href="admin/users?role=delivery_partner" class="btn btn-ghost"><%= icon("users") %> Manage riders</a>
</div>

<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("send") %> Ready to ship (<%= ready.size() %>)</span>
        <span class="muted-sm"><%= waiting %> more still being packed by sellers</span></div>
    <% if (partners.isEmpty()) { %><div class="alert alert-amber" style="margin:1rem 1.5rem">No active delivery partners. <a class="link" href="admin/users?role=delivery_partner">Approve or create one</a>.</div><% } %>
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Deliver to</th><th>Amount</th><th>Assign to</th></tr></thead>
        <tbody>
        <% if (ready.isEmpty()) { %><tr><td colspan="4" class="text-muted">Nothing to dispatch. Orders appear here once sellers mark them packed.</td></tr><% } %>
        <% for (Order o : ready) {
               String addr = Web.orEmpty(o.getShippingAddress(), "").toLowerCase();
               List<User> sorted = new ArrayList<>(partners);
               sorted.sort((a, b) -> {
                   boolean ma = a.getCity() != null && addr.contains(a.getCity().toLowerCase());
                   boolean mb = b.getCity() != null && addr.contains(b.getCity().toLowerCase());
                   if (ma != mb) return ma ? -1 : 1;
                   return Integer.compare(load.getOrDefault(a.getId(), 0), load.getOrDefault(b.getId(), 0));
               }); %>
            <tr>
                <td><a class="row-link" href="order?id=<%= o.getId() %>">#<%= o.getId() %></a><div class="muted-sm">placed <%= ago(o.getOrderDate()) %></div></td>
                <td><%= h(o.getShippingName()) %><div class="muted-sm" style="max-width:280px"><%= h(o.getShippingAddress()) %></div></td>
                <td class="nowrap"><%= money(o.getTotalAmount()) %><div class="muted-sm"><%= "cod".equals(o.getPaymentMethod()) ? "collect cash" : "prepaid" %></div></td>
                <td>
                    <form action="admin/dispatch" method="post" class="inline-form"><%= csrf %><input type="hidden" name="orderId" value="<%= o.getId() %>">
                        <select name="partnerId" class="form-control" required>
                        <% for (User p : sorted) { boolean same = p.getCity() != null && addr.contains(p.getCity().toLowerCase()); %>
                            <option value="<%= p.getId() %>"><%= h(nameOf(p)) %> &middot; <%= h(Web.orEmpty(p.getCity(), "?")) %><%= same ? " (same city)" : "" %> &middot; <%= load.getOrDefault(p.getId(), 0) %> active</option>
                        <% } %>
                        </select>
                        <button class="btn btn-primary btn-sm" <%= partners.isEmpty() ? "disabled" : "" %>>Assign</button>
                    </form>
                </td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>

<div class="card">
    <div class="card-header"><span class="card-title"><%= icon("truck") %> Delivery jobs</span></div>
    <div class="card-pad" style="padding-bottom:0">
        <div class="tabs"><% for (String[] t : tabs) { %><a class="tab <%= t[0].equals(filter) ? "active" : "" %>" href="admin/dispatch?status=<%= t[0] %>"><%= t[1] %></a><% } %></div>
    </div>
    <div class="table-wrap"><table>
        <thead><tr><th>Job</th><th>Order</th><th>Rider</th><th>Customer</th><th>Status</th><th>Assigned</th></tr></thead>
        <tbody>
        <% if (assignments.isEmpty()) { %><tr><td colspan="6" class="text-muted">No delivery jobs in this list.</td></tr><% } %>
        <% for (DeliveryAssignment a : assignments) { %>
            <tr>
                <td class="muted-sm">#<%= a.getId() %></td>
                <td><a class="row-link" href="order?id=<%= a.getOrderId() %>">#<%= a.getOrderId() %></a><div class="muted-sm"><%= money(a.getOrderAmount()) %></div></td>
                <td class="fw-600"><%= h(a.getPartnerName()) %><div class="muted-sm"><%= h(Web.orEmpty(a.getPartnerPhone(), "")) %></div></td>
                <td><%= h(a.getCustomerName()) %><div class="muted-sm" style="max-width:240px"><%= h(a.getShippingAddress()) %></div></td>
                <td><%= badge(a.getStatus()) %><% if (a.getFailureReason() != null) { %><div class="muted-sm"><%= h(a.getFailureReason()) %></div><% } %></td>
                <td class="nowrap muted-sm"><%= dt(a.getAssignedAt()) %></td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
