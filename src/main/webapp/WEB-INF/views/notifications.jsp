<%@ include file="/WEB-INF/layout/init.jspf" %><%
    String pageTitle = "Notifications";
    List<Notification> list = (List<Notification>) request.getAttribute("notifications");
    boolean anyUnread = false;
    for (Notification n : list) if (!n.isRead()) anyUnread = true;
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-title">Notifications</div>
        <div class="page-subtitle">Updates about your orders, deliveries and account.</div>
    </div>
    <% if (anyUnread) { %><form action="notifications" method="post"><%= csrf %><button class="btn btn-ghost">Mark all as read</button></form><% } %>
</div>
<div class="card">
    <% if (list.isEmpty()) { %><div class="empty-state"><div class="empty-icon">All quiet</div><div>You have no notifications yet.</div></div><% } %>
    <% for (Notification n : list) { %>
        <a class="notif <%= n.isRead() ? "" : "unread" %>" href="notifications?open=<%= n.getId() %>">
            <span class="n-dot"></span>
            <span>
                <div class="n-title"><%= h(n.getTitle()) %></div>
                <% if (n.getMessage() != null && !n.getMessage().isEmpty()) { %><div class="n-msg"><%= h(n.getMessage()) %></div><% } %>
                <div class="n-time"><%= ago(n.getCreatedAt()) %></div>
            </span>
        </a>
    <% } %>
</div>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
