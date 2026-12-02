<%@ include file="/WEB-INF/layout/init.jspf" %><%
    int orderId = (Integer) request.getAttribute("orderId");
    String pageTitle = "Journey of order #" + orderId;
%><%@ include file="/WEB-INF/layout/top.jspf" %>
<div class="page-header">
    <div>
        <div class="page-subtitle"><a class="link" href="journey">&larr; Live board</a> &middot; <a class="link" href="order?id=<%= orderId %>">Order details</a></div>
        <div class="page-title">Live order journey</div>
        <div class="page-subtitle">Every stage from the seller's listing to the doorstep. Updates by itself every few seconds.</div>
    </div>
    <% if ("admin".equals(role)) { %><a class="btn btn-primary" href="admin/simulator?id=<%= orderId %>">Auto-play this order</a><% } %>
</div>
<div id="journey"></div>
<script src="js/journey.js"></script>
<script>
Journey.poll(document.getElementById('journey'), 'journey?id=<%= orderId %>&json=1', <%= request.getAttribute("initialJson") %>);
</script>
<%@ include file="/WEB-INF/layout/bottom.jspf" %>
