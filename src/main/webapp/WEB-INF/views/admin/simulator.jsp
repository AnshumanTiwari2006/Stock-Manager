<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Simulator";
    List<User> buyers = (List<User>) request.getAttribute("buyers");
    List<User> riders = (List<User>) request.getAttribute("riders");
    List<Product> products = (List<Product>) request.getAttribute("products");
    List<Order> active = (List<Order>) request.getAttribute("activeOrders");
    // Pre-tick one discounted product from each of two different sellers (shows discounts + multi-seller packing).
    Set<Integer> preTicked = new HashSet<>(), sellersUsed = new HashSet<>();
    for (Product p : products) {
        if (preTicked.size() < 2 && p.isDiscounted() && sellersUsed.add(p.getSellerId())) preTicked.add(p.getId());
    }
    if (preTicked.isEmpty() && !products.isEmpty()) preTicked.add(products.get(0).getId());
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">End-to-end simulator</div>
        <div class="page-subtitle">Creates a real order and plays it through every stage: seller packs, admin dispatches, the rider accepts, picks up and delivers. You watch what each portal shows at every step.</div>
    </div>
    <a class="btn btn-ghost" href="journey">Live board</a>
</div>

<form action="admin/simulator" method="post" class="card section-gap">
    <%= csrf %><input type="hidden" name="action" value="start">
    <div class="card-header"><span class="card-title">1. Build a test order</span></div>
    <div class="card-pad">
        <div class="form-row">
            <div class="form-group"><label class="form-label">Buyer</label>
                <select name="buyer" class="form-control"><% for (User b : buyers) { %><option value="<%= b.getId() %>"><%= h(nameOf(b)) %> (<%= h(Web.orEmpty(b.getCity(), "-")) %>)</option><% } %></select></div>
            <div class="form-group"><label class="form-label">Rider</label>
                <select name="rider" class="form-control"><option value="0">Automatic (same city, least busy)</option><% for (User r : riders) { %><option value="<%= r.getId() %>"><%= h(nameOf(r)) %> (<%= h(Web.orEmpty(r.getCity(), "-")) %>)</option><% } %></select></div>
            <div class="form-group"><label class="form-label">Payment</label>
                <select name="payment" class="form-control"><option value="cod">Cash on delivery</option><option value="upi">UPI (prepaid)</option></select></div>
            <div class="form-group"><label class="form-label">Speed</label>
                <select name="speed" class="form-control"><option value="2">Fast (2 s per step)</option><option value="3" selected>Normal (3 s)</option><option value="6">Slow (6 s)</option></select></div>
        </div>
        <label class="form-label">Products (tick from more than one seller to see multi-seller packing)</label>
        <div class="pick-list">
        <% for (Product p : products) { %>
            <label class="pick">
                <input type="checkbox" name="product" value="<%= p.getId() %>" <%= preTicked.contains(p.getId()) ? "checked" : "" %>>
                <span style="flex:1"><strong><%= h(p.getName()) %></strong><br><span class="muted-sm"><%= h(Web.orEmpty(p.getSellerName(), "-")) %> &middot; <%= money(p.getFinalPrice()) %><% if (p.isDiscounted()) { %> <span class="off-tag">-<%= p.getDiscountPercent() %>%</span><% } %></span></span>
                <input type="number" name="qty_<%= p.getId() %>" value="1" min="1" max="<%= Math.min(p.getStockQuantity(), p.getMaxOrderQty()) %>" class="form-control">
            </label>
        <% } %>
        </div>
        <button class="btn btn-primary mt-2">Place order &amp; start simulation</button>
    </div>
</form>

<div class="card">
    <div class="card-header"><span class="card-title">2. Or auto-play an order that already exists</span></div>
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Buyer</th><th>Status</th><th></th></tr></thead>
        <tbody>
        <% if (active.isEmpty()) { %><tr><td colspan="4" class="text-muted">No open orders.</td></tr><% } %>
        <% for (Order o : active) { %>
            <tr><td class="fw-700">#<%= o.getId() %><div class="muted-sm"><%= ago(o.getOrderDate()) %></div></td><td><%= h(Web.orEmpty(o.getCustomerName(), o.getShippingName())) %></td><td><%= badge(o.getStatus()) %></td>
                <td class="text-right"><a class="btn btn-ghost btn-sm" href="admin/simulator?id=<%= o.getId() %>">Open in simulator</a></td></tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
