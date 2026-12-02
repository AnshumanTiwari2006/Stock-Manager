<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "My profile";
    User me = (User) request.getAttribute("me");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">My profile</div>
        <div class="page-subtitle">@<%= h(me.getUsername()) %> &middot; <%= h(Web.roleLabel(me.getRole())) %> &middot; member since <%= d(me.getCreatedAt()) %></div>
    </div>
</div>
<div class="grid-main-side">
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("user") %> Details &amp; address</span></div>
        <form class="card-pad" action="profile" method="post">
            <%= csrf %><input type="hidden" name="action" value="details">
            <div class="form-row">
                <div class="form-group"><label class="form-label"><%= "seller".equals(role) ? "Shop / full name" : "Full name" %></label><input name="fullName" class="form-control" required maxlength="100" value="<%= h(me.getFullName()) %>"></div>
                <div class="form-group"><label class="form-label">Phone</label><input name="phone" class="form-control" pattern="[0-9]{10,15}" value="<%= h(me.getPhone()) %>"></div>
                <div class="form-group"><label class="form-label">Email</label><input name="email" type="email" class="form-control" value="<%= h(me.getEmail()) %>"></div>
            </div>
            <div class="form-group"><label class="form-label"><%= "seller".equals(role) ? "Pickup address (riders collect parcels here)" : "Address" %></label><input name="address1" class="form-control" maxlength="255" value="<%= h(me.getAddressLine1()) %>"></div>
            <div class="form-group"><label class="form-label">Area / landmark</label><input name="address2" class="form-control" maxlength="255" value="<%= h(me.getAddressLine2()) %>"></div>
            <div class="form-row">
                <div class="form-group"><label class="form-label">City</label><input name="city" class="form-control" value="<%= h(me.getCity()) %>"></div>
                <div class="form-group"><label class="form-label">State</label><input name="state" class="form-control" value="<%= h(me.getState()) %>"></div>
                <div class="form-group"><label class="form-label">Pincode</label><input name="pincode" class="form-control" pattern="[0-9]{6}" value="<%= h(me.getPincode()) %>"></div>
            </div>
            <button class="btn btn-primary">Save details</button>
        </form>
    </div>
    <div class="card">
        <div class="card-header"><span class="card-title"><%= icon("shield") %> Change password</span></div>
        <form class="card-pad" action="profile" method="post">
            <%= csrf %><input type="hidden" name="action" value="password">
            <div class="form-group"><label class="form-label">Current password</label><input type="password" name="current" class="form-control" required autocomplete="current-password"></div>
            <div class="form-group"><label class="form-label">New password</label><input type="password" name="newPassword" class="form-control" required minlength="6" autocomplete="new-password"></div>
            <div class="form-group"><label class="form-label">Repeat new password</label><input type="password" name="confirm" class="form-control" required minlength="6" autocomplete="new-password"></div>
            <button class="btn btn-secondary">Change password</button>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
