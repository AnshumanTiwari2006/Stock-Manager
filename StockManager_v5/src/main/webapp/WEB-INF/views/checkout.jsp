<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Checkout";
    List<CartItem> lines = (List<CartItem>) request.getAttribute("lines");
    double total = (Double) request.getAttribute("total");
    String err = (String) request.getAttribute("errorMessage");
    // Re-fill from the submitted form after an error, otherwise from the profile.
    boolean posted = "POST".equals(request.getMethod());
    String fName  = posted ? request.getParameter("shipName") : nameOf(user);
    String fPhone = posted ? request.getParameter("shipPhone") : user.getPhone();
    String fA1    = posted ? request.getParameter("address1") : user.getAddressLine1();
    String fA2    = posted ? request.getParameter("address2") : user.getAddressLine2();
    String fCity  = posted ? request.getParameter("city") : user.getCity();
    String fState = posted ? request.getParameter("state") : user.getState();
    String fPin   = posted ? request.getParameter("pincode") : user.getPincode();
    String fPay   = posted ? request.getParameter("payment") : "cod";
    String fNotes = posted ? request.getParameter("notes") : "";
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Checkout</div>
        <div class="page-subtitle">Where should we deliver, and how will you pay?</div>
    </div>
    <a href="cart" class="btn btn-ghost">&larr; Back to cart</a>
</div>
<% if (err != null) { %><div class="alert alert-danger"><%= h(err) %></div><% } %>

<form action="checkout" method="post">
<%= csrf %>
<div class="grid-main-side">
    <div class="stack">
        <div class="card">
            <div class="card-header"><span class="card-title"><%= icon("home") %> Delivery address</span></div>
            <div class="card-pad">
                <div class="form-row">
                    <div class="form-group"><label class="form-label">Receiver name</label><input name="shipName" class="form-control" required maxlength="100" value="<%= h(fName) %>"></div>
                    <div class="form-group"><label class="form-label">Phone (rider will call this)</label><input name="shipPhone" type="tel" class="form-control" required pattern="[0-9]{10,15}" value="<%= h(fPhone) %>"></div>
                </div>
                <div class="form-group"><label class="form-label">House / flat / street</label><input name="address1" class="form-control" required maxlength="255" value="<%= h(fA1) %>"></div>
                <div class="form-group"><label class="form-label">Area / landmark (optional)</label><input name="address2" class="form-control" maxlength="255" value="<%= h(fA2) %>"></div>
                <div class="form-row">
                    <div class="form-group"><label class="form-label">City</label><input name="city" class="form-control" required maxlength="100" value="<%= h(fCity) %>"></div>
                    <div class="form-group"><label class="form-label">State</label><input name="state" class="form-control" maxlength="100" value="<%= h(fState) %>"></div>
                    <div class="form-group"><label class="form-label">Pincode</label><input name="pincode" class="form-control" required pattern="[0-9]{6}" maxlength="6" value="<%= h(fPin) %>"></div>
                </div>
                <div class="form-group"><label class="form-label">Delivery instructions (optional)</label><textarea name="notes" class="form-control" maxlength="500" placeholder="e.g. Call before coming, leave with security"><%= h(fNotes) %></textarea></div>
            </div>
        </div>
        <div class="card">
            <div class="card-header"><span class="card-title"><%= icon("rupee") %> Payment</span></div>
            <div class="card-pad">
                <div class="role-select">
                    <div class="role-option"><input type="radio" name="payment" id="payCod" value="cod" <%= "cod".equals(fPay) || fPay == null ? "checked" : "" %>><label for="payCod">Cash on delivery</label></div>
                    <div class="role-option"><input type="radio" name="payment" id="payUpi" value="upi" <%= "upi".equals(fPay) ? "checked" : "" %>><label for="payUpi">UPI (demo)</label></div>
                    <div class="role-option"><input type="radio" name="payment" id="payCard" value="card" <%= "card".equals(fPay) ? "checked" : "" %>><label for="payCard">Card (demo)</label></div>
                </div>
                <p class="muted-sm mt-1">UPI and card are simulated for this project. They are marked as paid straight away.</p>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-header"><span class="card-title">Your order</span></div>
        <div class="card-pad">
            <% for (CartItem ci : lines) { %>
                <div class="flex justify-between gap-1 mb-1" style="font-size:.86rem">
                    <span><%= h(ci.getName()) %> <span class="text-muted">&times; <%= ci.getQuantity() %></span></span>
                    <span class="nowrap"><%= money(ci.getSubtotal()) %></span>
                </div>
            <% } %>
            <hr class="divider">
            <div class="flex justify-between mb-1 text-muted"><span>Delivery</span><span class="text-success">Free</span></div>
            <div class="flex justify-between mb-3 fw-800 text-lg"><span>Total</span><span><%= money(total) %></span></div>
            <button class="btn btn-primary w-full" style="justify-content:center">Place order</button>
        </div>
    </div>
</div>
</form>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
