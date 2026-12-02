<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "My deliveries";
    List<DeliveryAssignment> pending = (List<DeliveryAssignment>) request.getAttribute("pendingDeliveries");
    List<DeliveryAssignment> active = (List<DeliveryAssignment>) request.getAttribute("activeDeliveries");
    List<DeliveryAssignment> history = (List<DeliveryAssignment>) request.getAttribute("deliveryHistory");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">My deliveries</div>
        <div class="page-subtitle">Accept new jobs, pick up parcels from sellers, and deliver them to buyers.</div>
    </div>
    <a href="delivery-dashboard" class="btn btn-ghost">Refresh</a>
</div>

<div class="stats-grid">
    <div class="stat-card blue"><div class="stat-icon"><%= icon("truck") %></div><div class="stat-label">Open jobs</div><div class="stat-value"><%= request.getAttribute("activeCount") %></div><div class="stat-sub">new + in progress</div></div>
    <div class="stat-card green"><div class="stat-icon"><%= icon("check") %></div><div class="stat-label">Delivered today</div><div class="stat-value"><%= request.getAttribute("todayDelivered") %></div><div class="stat-sub"><%= request.getAttribute("deliveredCount") %> all time</div></div>
    <div class="stat-card amber"><div class="stat-icon"><%= icon("rupee") %></div><div class="stat-label">Cash collected today</div><div class="stat-value" style="font-size:1.6rem"><%= money((Double) request.getAttribute("codToday")) %></div><div class="stat-sub">hand over to the admin</div></div>
    <div class="stat-card coral"><div class="stat-icon"><%= icon("alert") %></div><div class="stat-label">Failed attempts</div><div class="stat-value"><%= request.getAttribute("failedCount") %></div><div class="stat-sub">all time</div></div>
</div>

<%-- ---------- NEW JOBS ---------- --%>
<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("bell") %> New jobs for you</span><span class="badge badge-amber"><%= pending.size() %> waiting</span></div>
    <% if (pending.isEmpty()) { %><div class="card-pad text-muted">No new jobs right now. You'll get a notification when the admin assigns one.</div><% } %>
    <div class="jobs">
    <% for (DeliveryAssignment da : pending) { %>
        <div class="job">
            <div class="job-head"><span class="job-title">Order #<%= da.getOrderId() %></span><%= badge(da.getStatus()) %></div>
            <div class="job-row"><span class="lbl">Pickup</span><span><%= h(Web.orEmpty(da.getPickupInfo(), "Seller address on file")) %></span></div>
            <div class="job-row"><span class="lbl">Drop</span><span><strong><%= h(da.getCustomerName()) %></strong><br><%= h(da.getShippingAddress()) %></span></div>
            <div class="job-row"><span class="lbl">Collect</span><span><%= da.getCodToCollect() > 0 ? "<span class='cod'>" + money(da.getCodToCollect()) + " cash</span>" : "Prepaid, nothing to collect" %></span></div>
            <ul class="job-items"><% for (OrderItem it : da.getItems()) { %><li><%= it.getQuantity() %> &times; <%= h(it.getProductName()) %></li><% } %></ul>
            <div class="actions">
                <form action="delivery" method="post" style="flex:1; display:flex"><%= csrf %><input type="hidden" name="assignmentId" value="<%= da.getId() %>"><input type="hidden" name="action" value="accept"><button class="btn btn-primary w-full" style="justify-content:center">Accept job</button></form>
            </div>
            <details><summary>Can't take this job?</summary>
                <form action="delivery" method="post" class="mt-1"><%= csrf %><input type="hidden" name="assignmentId" value="<%= da.getId() %>"><input type="hidden" name="action" value="decline">
                    <select name="reason" class="form-control mb-1"><option>Too far from my area</option><option>Vehicle problem</option><option>Already have too many jobs</option><option>Not available today</option></select>
                    <button class="btn btn-ghost btn-sm" style="color:var(--accent-rose)">Decline job</button></form>
            </details>
        </div>
    <% } %>
    </div>
</div>

<%-- ---------- ACTIVE ---------- --%>
<div class="card section-gap">
    <div class="card-header"><span class="card-title"><%= icon("truck") %> In progress</span></div>
    <% if (active.isEmpty()) { %><div class="card-pad text-muted">Nothing in progress.</div><% } %>
    <div class="jobs">
    <% for (DeliveryAssignment da : active) { String s = da.getStatus(); %>
        <div class="job">
            <div class="job-head"><a class="job-title row-link" href="order?id=<%= da.getOrderId() %>">Order #<%= da.getOrderId() %></a><%= badge(s) %></div>
            <%  int jStage = "accepted".equals(s) ? 5 : "picked_up".equals(s) ? 6 : 7; %>
            <a href="journey?id=<%= da.getOrderId() %>" class="mini-track" style="margin-bottom:.75rem; text-decoration:none" title="Open the live journey">
                <% for (int i = 0; i < 8; i++) { %><span class="<%= i < jStage ? "on" : (i == jStage ? "now" : "") %>"></span><% } %>
            </a>
            <% if ("accepted".equals(s)) { %>
                <div class="job-row"><span class="lbl">Pickup</span><span><%= h(Web.orEmpty(da.getPickupInfo(), "Seller address on file")) %></span></div>
            <% } %>
            <div class="job-row"><span class="lbl">Customer</span><span><strong><%= h(da.getCustomerName()) %></strong>
                <% if (da.getCustomerPhone() != null && !da.getCustomerPhone().isEmpty()) { %><br><a class="link" href="tel:<%= h(da.getCustomerPhone()) %>"><%= icon("phone") %> <%= h(da.getCustomerPhone()) %></a><% } %></span></div>
            <div class="job-row"><span class="lbl">Address</span><span><%= h(da.getShippingAddress()) %>
                <br><a class="link" target="_blank" rel="noopener" href="https://www.google.com/maps/search/?api=1&query=<%= h(java.net.URLEncoder.encode(Web.orEmpty(da.getShippingAddress(), ""), "UTF-8")) %>">Open in Maps</a></span></div>
            <div class="job-row"><span class="lbl">Collect</span><span><%= da.getCodToCollect() > 0 ? "<span class='cod'>" + money(da.getCodToCollect()) + " cash</span>" : "Prepaid, nothing to collect" %></span></div>
            <ul class="job-items"><% for (OrderItem it : da.getItems()) { %><li><%= it.getQuantity() %> &times; <%= h(it.getProductName()) %></li><% } %></ul>
            <div class="actions">
            <% String next = null, nextLabel = null, cls = "btn-primary";
               if ("accepted".equals(s)) { next = "pickup"; nextLabel = "I've picked up the parcel"; }
               else if ("picked_up".equals(s)) { next = "transit"; nextLabel = "Start delivery"; }
               else if ("in_transit".equals(s)) { next = "deliver"; nextLabel = da.getCodToCollect() > 0 ? "Delivered, cash collected" : "Mark delivered"; cls = "btn-success"; } %>
                <form action="delivery" method="post" style="flex:1; display:flex" <%= "deliver".equals(next) ? "data-confirm=\"Confirm the parcel was handed over" + (da.getCodToCollect() > 0 ? " and " + money(da.getCodToCollect()) + " collected" : "") + "?\"" : "" %>>
                    <%= csrf %><input type="hidden" name="assignmentId" value="<%= da.getId() %>"><input type="hidden" name="action" value="<%= next %>">
                    <button class="btn <%= cls %> w-full" style="justify-content:center"><%= nextLabel %></button></form>
            </div>
            <a class="link muted-sm" href="journey?id=<%= da.getOrderId() %>">View the live journey of this parcel &rarr;</a>
            <details><summary>Problem with this delivery?</summary>
                <form action="delivery" method="post" class="mt-1" data-confirm="Mark this delivery as failed? The order goes back to the admin."><%= csrf %><input type="hidden" name="assignmentId" value="<%= da.getId() %>"><input type="hidden" name="action" value="fail">
                    <select name="reason" class="form-control mb-1"><option>Customer not reachable</option><option>Customer not at home</option><option>Wrong / incomplete address</option><option>Customer refused the parcel</option><option>Seller did not hand over the parcel</option><option>Parcel damaged</option></select>
                    <button class="btn btn-danger btn-sm">Report failed delivery</button></form>
            </details>
        </div>
    <% } %>
    </div>
</div>

<%-- ---------- HISTORY ---------- --%>
<div class="card">
    <div class="card-header"><span class="card-title"><%= icon("list") %> History</span></div>
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Customer</th><th>Amount</th><th>Finished</th><th>Result</th></tr></thead>
        <tbody>
        <% if (history.isEmpty()) { %><tr><td colspan="5" class="text-muted">No completed jobs yet.</td></tr><% } %>
        <% for (DeliveryAssignment da : history) { %>
            <tr><td><a class="row-link" href="order?id=<%= da.getOrderId() %>">#<%= da.getOrderId() %></a></td>
                <td><%= h(da.getCustomerName()) %><div class="muted-sm" style="max-width:260px"><%= h(da.getShippingAddress()) %></div></td>
                <td class="nowrap"><%= money(da.getOrderAmount()) %><div class="muted-sm"><%= "cod".equals(da.getPaymentMethod()) ? "Cash" : "Prepaid" %></div></td>
                <td class="nowrap"><%= dt(da.getDeliveredAt() != null ? da.getDeliveredAt() : da.getAssignedAt()) %></td>
                <td><%= badge(da.getStatus()) %><% if (da.getFailureReason() != null) { %><div class="muted-sm"><%= h(da.getFailureReason()) %></div><% } %></td></tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
