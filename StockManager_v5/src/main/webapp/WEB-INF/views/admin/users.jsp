<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Users";
    List<User> users = (List<User>) request.getAttribute("users");
    String fRole = (String) request.getAttribute("role"), fStatus = (String) request.getAttribute("status"), q = (String) request.getAttribute("q");
    String[][] roles = {{"client", "Buyer"}, {"seller", "Seller"}, {"delivery_partner", "Delivery partner"}, {"admin", "Admin"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Users</div>
        <div class="page-subtitle">Approve delivery partners, create accounts, change roles, deactivate or reset passwords.</div>
    </div>
    <button class="btn btn-primary" onclick="document.getElementById('newUser').style.display='block'"><%= icon("plus") %> New account</button>
</div>

<div id="newUser" class="card section-gap" style="display:none">
    <div class="card-header"><span class="card-title">Create an account</span><button class="btn btn-ghost btn-sm" onclick="document.getElementById('newUser').style.display='none'">Close</button></div>
    <form class="card-pad" action="admin/users" method="post">
        <%= csrf %><input type="hidden" name="action" value="create">
        <div class="form-row">
            <div class="form-group"><label class="form-label">Role</label><select name="role" class="form-control"><% for (String[] r : roles) { %><option value="<%= r[0] %>"<%= sel("delivery_partner".equals(r[0])) %>><%= r[1] %></option><% } %></select></div>
            <div class="form-group"><label class="form-label">Username</label><input name="username" class="form-control" required pattern="[A-Za-z0-9_]{3,50}"></div>
            <div class="form-group"><label class="form-label">Temporary password</label><input name="password" class="form-control" required minlength="6"></div>
        </div>
        <div class="form-row">
            <div class="form-group"><label class="form-label">Full name</label><input name="fullName" class="form-control" maxlength="100"></div>
            <div class="form-group"><label class="form-label">Phone</label><input name="phone" class="form-control" pattern="[0-9]{10,15}"></div>
            <div class="form-group"><label class="form-label">Email</label><input name="email" type="email" class="form-control"></div>
        </div>
        <div class="form-row">
            <div class="form-group"><label class="form-label">Address</label><input name="address" class="form-control" maxlength="255"></div>
            <div class="form-group"><label class="form-label">City</label><input name="city" class="form-control"></div>
            <div class="form-group"><label class="form-label">Pincode</label><input name="pincode" class="form-control" pattern="[0-9]{6}"></div>
        </div>
        <button class="btn btn-primary">Create account</button>
    </form>
</div>

<form class="filter-bar" method="get" action="admin/users">
    <input name="q" value="<%= h(q) %>" class="form-control" placeholder="Search name, username, email, phone, city" style="flex:1">
    <select name="role" class="form-control" style="width:auto"><option value="">All roles</option><% for (String[] r : roles) { %><option value="<%= r[0] %>"<%= sel(r[0].equals(fRole)) %>><%= r[1] %></option><% } %></select>
    <select name="status" class="form-control" style="width:auto"><option value="">Any status</option><option value="active"<%= sel("active".equals(fStatus)) %>>Active</option><option value="inactive"<%= sel("inactive".equals(fStatus)) %>>Inactive / awaiting approval</option></select>
    <button class="btn btn-secondary">Filter</button>
</form>

<div class="card">
    <div class="card-header"><span class="card-title"><%= icon("users") %> <%= users.size() %> accounts</span></div>
    <div class="table-wrap"><table>
        <thead><tr><th>User</th><th>Contact</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
        <% for (User u : users) { boolean me = u.getId() == user.getId(); %>
            <tr>
                <td><span class="fw-700"><%= h(nameOf(u)) %></span><% if (me) { %> <span class="badge badge-admin">You</span><% } %><div class="muted-sm">@<%= h(u.getUsername()) %> &middot; joined <%= d(u.getCreatedAt()) %></div></td>
                <td><%= h(Web.orEmpty(u.getPhone(), "-")) %><div class="muted-sm"><%= h(Web.orEmpty(u.getEmail(), "")) %> <%= h(Web.orEmpty(u.getCity(), "")) %></div></td>
                <td>
                    <% if (me) { %><span class="badge badge-admin">Admin</span><% } else { %>
                    <form action="admin/users" method="post" class="inline-form"><%= csrf %><input type="hidden" name="action" value="role"><input type="hidden" name="id" value="<%= u.getId() %>">
                        <select name="role" class="form-control" onchange="this.form.submit()"><% for (String[] r : roles) { %><option value="<%= r[0] %>"<%= sel(r[0].equals(u.getRole())) %>><%= r[1] %></option><% } %></select></form>
                    <% } %>
                </td>
                <td><%= u.isActive() ? "<span class='badge badge-green'>Active</span>" : ("delivery_partner".equals(u.getRole()) ? "<span class='badge badge-amber'>Awaiting approval</span>" : "<span class='badge badge-red'>Inactive</span>") %></td>
                <td class="nowrap">
                    <% if (!me) { %>
                    <form action="admin/users" method="post" style="display:inline"><%= csrf %><input type="hidden" name="id" value="<%= u.getId() %>"><input type="hidden" name="action" value="<%= u.isActive() ? "deactivate" : "activate" %>">
                        <button class="btn btn-sm <%= u.isActive() ? "btn-ghost" : "btn-success" %>"><%= u.isActive() ? "Deactivate" : ("delivery_partner".equals(u.getRole()) ? "Approve" : "Activate") %></button></form>
                    <details style="display:inline-block"><summary class="btn btn-ghost btn-sm">Reset password</summary>
                        <form action="admin/users" method="post" class="inline-form mt-1"><%= csrf %><input type="hidden" name="id" value="<%= u.getId() %>"><input type="hidden" name="action" value="password">
                            <input name="password" class="form-control" placeholder="New password" minlength="6" required><button class="btn btn-primary btn-sm">Set</button></form></details>
                    <% } else { %><a class="link" href="profile">Edit my profile</a><% } %>
                </td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
