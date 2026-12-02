<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Returns";
    List<ReturnRequest> returns = (List<ReturnRequest>) request.getAttribute("returns");
    String status = (String) request.getAttribute("status");
    String[][] tabs = {{"", "All"}, {"requested", "New"}, {"approved", "Approved (awaiting refund)"}, {"refunded", "Refunded"}, {"rejected", "Rejected"}};
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Returns</div>
        <div class="page-subtitle">Buyers can request a return within 7 days of delivery. Refunding puts the stock back.</div>
    </div>
</div>
<div class="tabs"><% for (String[] t : tabs) { %><a class="tab <%= t[0].equals(status) ? "active" : "" %>" href="admin/returns?status=<%= t[0] %>"><%= t[1] %></a><% } %></div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>Order</th><th>Buyer</th><th>Reason</th><th>Requested</th><th>Status</th><th class="text-right">Action</th></tr></thead>
        <tbody>
        <% if (returns.isEmpty()) { %><tr><td colspan="6"><div class="empty-state"><div class="empty-icon">No returns</div><div>Nothing in this list.</div></div></td></tr><% } %>
        <% for (ReturnRequest r : returns) { %>
            <tr>
                <td><a class="row-link" href="order?id=<%= r.getOrderId() %>">#<%= r.getOrderId() %></a><div class="muted-sm"><%= money(r.getOrderAmount()) %></div></td>
                <td><%= h(r.getCustomerName()) %></td>
                <td style="max-width:320px"><%= h(r.getReason()) %></td>
                <td class="nowrap muted-sm"><%= dt(r.getRequestedAt()) %></td>
                <td><%= badge(r.getStatus()) %><% if (r.getResolvedByName() != null) { %><div class="muted-sm">by <%= h(r.getResolvedByName()) %></div><% } %></td>
                <td class="text-right nowrap">
                <% if ("requested".equals(r.getStatus())) { %>
                    <form action="admin/returns" method="post" style="display:inline"><%= csrf %><input type="hidden" name="id" value="<%= r.getId() %>"><input type="hidden" name="action" value="approve"><button class="btn btn-success btn-sm">Approve</button></form>
                    <form action="admin/returns" method="post" style="display:inline" data-confirm="Reject this return?"><%= csrf %><input type="hidden" name="id" value="<%= r.getId() %>"><input type="hidden" name="action" value="reject"><button class="btn btn-danger btn-sm">Reject</button></form>
                <% } else if ("approved".equals(r.getStatus())) { %>
                    <form action="admin/returns" method="post" style="display:inline" data-confirm="Parcel received back? This refunds <%= money(r.getOrderAmount()) %> and restores stock."><%= csrf %><input type="hidden" name="id" value="<%= r.getId() %>"><input type="hidden" name="action" value="refund"><button class="btn btn-primary btn-sm">Item received, refund</button></form>
                <% } else { %><span class="muted-sm">Done</span><% } %>
                </td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
