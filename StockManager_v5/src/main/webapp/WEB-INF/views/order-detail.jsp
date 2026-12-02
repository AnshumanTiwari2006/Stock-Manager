<%@ include file="/WEB-INF/layout/init.jspf" %><%
    Order o = (Order) request.getAttribute("order");
    String pageTitle = "Order #" + o.getId();
    List<Map<String, Object>> history = (List<Map<String, Object>>) request.getAttribute("history");
    List<ReturnRequest> returns = (List<ReturnRequest>) request.getAttribute("returns");
    List<DeliveryAssignment> assignments = (List<DeliveryAssignment>) request.getAttribute("assignments");
    String st = o.getStatus();
    boolean isClient = "client".equals(role), isSeller = "seller".equals(role), isAdmin = "admin".equals(role), isRider = "delivery_partner".equals(role);
    boolean closed = "cancelled".equals(st) || "returned".equals(st);

    String[] stepNames = {"Placed", "Packed", "Rider assigned", "Picked up", "Out for delivery", "Delivered"};
    int cur;
    switch (st) {
        case "processing": cur = 1; break;
        case "assigned": cur = 2; break;
        case "picked_up": cur = 3; break;
        case "out_for_delivery": cur = 4; break;
        case "delivered": cur = 6; break;
        default: cur = 0;
    }
    boolean openReturn = false;
    for (ReturnRequest r : returns) if (!"rejected".equals(r.getStatus())) openReturn = true;
    boolean inReturnWindow = "delivered".equals(st) && o.getActualDelivery() != null
            && System.currentTimeMillis() - o.getActualDelivery().getTime() < 7L * 24 * 3600 * 1000;
    String backTo = isClient ? "my-orders" : isSeller ? "seller-orders" : isAdmin ? "admin/orders" : "delivery-dashboard";
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-subtitle"><a href="<%= backTo %>" class="link no-print">&larr; Back</a></div>
        <div class="page-title">Order #<%= o.getId() %> &nbsp;<%= badge(st) %></div>
        <div class="page-subtitle">Placed <%= dt(o.getOrderDate()) %> &middot; Tracking <strong><%= h(o.getTrackingNumber()) %></strong>
            <% if (isAdmin || isSeller) { %> &middot; Buyer <strong><%= h(Web.orEmpty(o.getCustomerName(), o.getCustomerUsername())) %></strong><% } %></div>
    </div>
    <div class="actions no-print">
        <a class="btn btn-primary" href="journey?id=<%= o.getId() %>"><%= icon("truck") %> Live journey</a>
        <button class="btn btn-ghost" onclick="window.print()"><%= icon("file") %> Print / invoice</button>
    </div>
</div>

<% if (closed) { %>
    <div class="alert alert-danger">This order was <%= h(label(st).toLowerCase()) %><%= o.getCancelledReason() != null ? ": " + h(o.getCancelledReason()) : "." %></div>
<% } else { %>
<div class="card section-gap">
    <div class="steps">
    <% for (int i = 0; i < stepNames.length; i++) { %>
        <div class="step <%= i < cur ? "done" : (i == cur ? "current" : "") %>">
            <div class="dot"><%= i < cur ? "&#10003;" : String.valueOf(i + 1) %></div>
            <div class="step-label"><%= stepNames[i] %></div>
        </div>
    <% } %>
    </div>
</div>
<% } %>

<div class="grid-main-side">
  <div class="stack">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("box") %> <%= isSeller ? "Your items in this order" : "Items" %></span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Product</th><% if (!isSeller) { %><th>Seller</th><% } %><th>Qty</th><th>Price</th><th class="text-right">Subtotal</th><% if (isSeller || isAdmin) { %><th>Packed</th><% } %></tr></thead>
            <tbody>
            <% for (OrderItem it : o.getItems()) { %>
                <tr>
                    <td class="fw-600"><%= h(it.getProductName()) %><div class="muted-sm"><%= h(Web.orEmpty(it.getProductSku(), "")) %></div></td>
                    <% if (!isSeller) { %><td><%= h(it.getSellerName()) %></td><% } %>
                    <td><%= it.getQuantity() %></td>
                    <td class="nowrap"><%= money(it.getUnitPrice()) %><% if (it.getDiscountPercent() > 0) { %><div class="muted-sm"><s><%= money(it.getListPrice()) %></s> &middot; <%= it.getDiscountPercent() %>% off</div><% } %></td>
                    <td class="text-right nowrap fw-700"><%= money(it.getSubtotal()) %></td>
                    <% if (isSeller || isAdmin) { %><td><%= it.isPacked() ? "<span class='badge badge-green'>Packed</span>" : "<span class='badge badge-amber'>Not yet</span>" %></td><% } %>
                </tr>
            <% } %>
            </tbody>
        </table></div>
        <div class="card-pad text-right">
            <% if (isSeller) { %>
                <div class="fw-800 text-lg">Your share: <%= money(o.getSellerSubtotal()) %></div>
            <% } else { %>
                <div class="muted-sm">Delivery: free</div>
                <div class="fw-800 text-lg">Total: <%= money(o.getTotalAmount()) %></div>
            <% } %>
        </div>
    </div>

    <%-- ===================== ACTIONS ===================== --%>
    <% if (isClient && Arrays.asList("pending", "confirmed", "processing").contains(st)) { %>
    <div class="card no-print">
        <div class="card-header"><span class="card-title">Cancel this order</span></div>
        <form class="card-pad" action="order" method="post" data-confirm="Cancel order #<%= o.getId() %>?">
            <%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="cancel">
            <div class="form-group"><label class="form-label">Reason (optional)</label>
                <select name="reason" class="form-control"><option>Changed my mind</option><option>Ordered by mistake</option><option>Found a better price</option><option>Delivery is taking too long</option><option>Other</option></select></div>
            <button class="btn btn-danger">Cancel order</button>
            <span class="muted-sm">&nbsp; You can cancel until a delivery partner is assigned.</span>
        </form>
    </div>
    <% } %>

    <% if (isClient && inReturnWindow && !openReturn) { %>
    <div class="card no-print">
        <div class="card-header"><span class="card-title"><%= icon("undo") %> Return this order</span></div>
        <form class="card-pad" action="order" method="post">
            <%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="return">
            <div class="form-group"><label class="form-label">What went wrong?</label>
                <textarea name="reason" class="form-control" required minlength="5" maxlength="500" placeholder="e.g. Item arrived damaged"></textarea></div>
            <button class="btn btn-amber">Request return</button>
        </form>
    </div>
    <% } %>

    <% if (isSeller && Arrays.asList("pending", "confirmed").contains(st) && !o.isSellerPacked()) { %>
    <div class="card no-print">
        <div class="card-header"><span class="card-title"><%= icon("send") %> Ready to send?</span></div>
        <form class="card-pad" action="order" method="post">
            <%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="pack">
            <p class="muted-sm mb-2">Pack the items above and label the parcel with <strong>Order #<%= o.getId() %></strong>. A delivery partner will pick it up from your address.</p>
            <button class="btn btn-success">Mark my items as packed</button>
        </form>
    </div>
    <% } %>

    <% if (isAdmin && !closed) { %>
    <div class="card no-print">
        <div class="card-header"><span class="card-title"><%= icon("shield") %> Admin actions</span></div>
        <div class="card-pad stack">
            <div class="actions">
                <% if (Arrays.asList("pending", "confirmed").contains(st)) { %>
                <form action="order" method="post"><%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="ready"><button class="btn btn-secondary">Mark packed &amp; ready</button></form>
                <% } %>
                <% if ("processing".equals(st)) { %><a class="btn btn-primary" href="admin/dispatch"><%= icon("truck") %> Assign delivery partner</a><% } %>
            </div>
            <% if (Arrays.asList("pending", "confirmed", "processing", "assigned").contains(st)) { %>
            <form action="order" method="post" class="actions" data-confirm="Cancel order #<%= o.getId() %>? Stock will be restored.">
                <%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="cancel">
                <input name="reason" class="form-control" style="flex:1; min-width:200px" placeholder="Reason shown to the buyer" required maxlength="200">
                <button class="btn btn-danger">Cancel order</button>
            </form>
            <% } %>
            <details>
                <summary class="muted-sm" style="cursor:pointer">Manual status correction (use with care)</summary>
                <form action="order" method="post" class="actions mt-1">
                    <%= csrf %><input type="hidden" name="id" value="<%= o.getId() %>"><input type="hidden" name="action" value="status">
                    <select name="status" class="form-control" style="width:auto">
                        <% for (String s : new String[]{"pending", "confirmed", "processing", "assigned", "picked_up", "out_for_delivery", "delivered"}) { %>
                            <option value="<%= s %>"<%= sel(s.equals(st)) %>><%= h(label(s)) %></option>
                        <% } %>
                    </select>
                    <input name="remarks" class="form-control" style="flex:1; min-width:180px" placeholder="Why? (saved in history)" required maxlength="200">
                    <button class="btn btn-ghost">Save</button>
                </form>
            </details>
        </div>
    </div>
    <% } %>

    <% if (!returns.isEmpty()) { %>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("undo") %> Return requests</span>
            <% if (isAdmin) { %><a class="btn btn-ghost btn-sm" href="admin/returns">Manage returns</a><% } %></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Requested</th><th>Reason</th><th>Status</th></tr></thead>
            <tbody><% for (ReturnRequest r : returns) { %>
                <tr><td class="nowrap"><%= dt(r.getRequestedAt()) %></td><td><%= h(r.getReason()) %></td><td><%= badge(r.getStatus()) %></td></tr>
            <% } %></tbody>
        </table></div>
    </div>
    <% } %>

    <% if (assignments != null && !assignments.isEmpty()) { %>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("truck") %> Delivery attempts</span></div>
        <div class="table-wrap"><table>
            <thead><tr><th>Rider</th><th>Assigned</th><th>Status</th><th>Note</th></tr></thead>
            <tbody><% for (DeliveryAssignment a : assignments) { %>
                <tr><td class="fw-600"><%= h(a.getPartnerName()) %><div class="muted-sm"><%= h(a.getPartnerPhone()) %></div></td>
                    <td class="nowrap"><%= dt(a.getAssignedAt()) %></td><td><%= badge(a.getStatus()) %></td><td><%= h(Web.orEmpty(a.getFailureReason(), "")) %></td></tr>
            <% } %></tbody>
        </table></div>
    </div>
    <% } %>
  </div>

  <div class="stack">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("home") %> Delivery details</span></div>
        <dl class="kv card-pad">
            <dt>Deliver to</dt><dd><%= h(o.getShippingName()) %></dd>
            <% if (!isSeller) { %><dt>Phone</dt><dd><a class="link" href="tel:<%= h(o.getShippingPhone()) %>"><%= h(o.getShippingPhone()) %></a></dd><% } %>
            <dt>Address</dt><dd><%= h(o.getShippingAddress()) %></dd>
            <% if (o.getNotes() != null) { %><dt>Instructions</dt><dd><%= h(o.getNotes()) %></dd><% } %>
            <dt>Expected by</dt><dd><%= o.getActualDelivery() != null ? "Delivered " + dt(o.getActualDelivery()) : d(o.getEstimatedDelivery()) %></dd>
            <% if (o.getDeliveryPartnerName() != null && !isSeller) { %>
                <dt>Rider</dt><dd><%= h(o.getDeliveryPartnerName()) %><% if (o.getDeliveryPartnerPhone() != null) { %><br><a class="link" href="tel:<%= h(o.getDeliveryPartnerPhone()) %>"><%= h(o.getDeliveryPartnerPhone()) %></a><% } %></dd>
            <% } %>
        </dl>
    </div>
    <% if (!isSeller) { %>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("rupee") %> Payment</span></div>
        <dl class="kv card-pad">
            <dt>Method</dt><dd><%= "cod".equals(o.getPaymentMethod()) ? "Cash on delivery" : h(Web.orEmpty(o.getPaymentMethod(), "").toUpperCase()) + " (demo)" %></dd>
            <dt>Status</dt><dd><%= badge(o.getPaymentStatus()) %></dd>
            <dt>Amount</dt><dd class="fw-800"><%= money(o.getTotalAmount()) %></dd>
        </dl>
    </div>
    <% } %>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("list") %> History</span></div>
        <ul class="vtimeline">
        <% for (Map<String, Object> e : history) {
               String ns = (String) e.get("newStatus"), os = (String) e.get("oldStatus");
               boolean changed = os == null || !os.equals(ns); %>
            <li>
                <div class="vt-title"><%= changed ? h(label(ns)) : "Update" %></div>
                <div class="vt-meta"><%= dt((java.sql.Timestamp) e.get("changedAt")) %><% if (e.get("changedBy") != null && (isAdmin || !"admin".equals(e.get("changedByRole")))) { %> &middot; <%= h(Web.roleLabel((String) e.get("changedByRole"))) %><% if (isAdmin) { %> <%= h(e.get("changedBy")) %><% } %><% } %></div>
                <% if (e.get("remarks") != null) { %><div class="vt-note"><%= h(e.get("remarks")) %></div><% } %>
            </li>
        <% } %>
        <% if (history.isEmpty()) { %><li><div class="vt-title">Placed</div><div class="vt-meta"><%= dt(o.getOrderDate()) %></div></li><% } %>
        </ul>
    </div>
  </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
