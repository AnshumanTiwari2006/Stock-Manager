<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Audit log";
    List<Map<String, Object>> activity = (List<Map<String, Object>>) request.getAttribute("activity");
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Audit log</div>
        <div class="page-subtitle">The last 300 important actions: logins, orders, stock changes, approvals and more.</div>
    </div>
</div>
<div class="card">
    <div class="table-wrap"><table>
        <thead><tr><th>When</th><th>Who</th><th>Action</th><th>On</th><th>Details</th><th>IP</th></tr></thead>
        <tbody>
        <% if (activity.isEmpty()) { %><tr><td colspan="6" class="text-muted">Nothing logged yet.</td></tr><% } %>
        <% for (Map<String, Object> a : activity) { %>
            <tr><td class="nowrap muted-sm"><%= dt((java.sql.Timestamp) a.get("createdAt")) %></td>
                <td class="fw-600"><%= h(Web.orEmpty((String) a.get("username"), "guest")) %></td>
                <td><span class="pill-note"><%= h(a.get("action")) %></span></td>
                <td class="muted-sm"><% if (a.get("entityType") != null) { %><%= "order".equals(a.get("entityType")) && a.get("entityId") != null ? "<a class='link' href='order?id=" + a.get("entityId") + "'>order #" + a.get("entityId") + "</a>" : h(a.get("entityType")) + (a.get("entityId") != null ? " #" + a.get("entityId") : "") %><% } %></td>
                <td class="muted-sm" style="max-width:320px"><%= h(Web.orEmpty((String) a.get("details"), "")) %></td>
                <td class="muted-sm"><%= h(a.get("ip")) %></td></tr>
        <% } %>
        </tbody>
    </table></div>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
