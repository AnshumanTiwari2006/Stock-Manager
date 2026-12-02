<%@ page contentType="text/html;charset=UTF-8" isErrorPage="true" %><%@ page import="com.stockman.util.Web,com.stockman.model.User" %><%
    Integer code = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
    if (code == null) code = 500;
    String msg = (String) request.getAttribute("jakarta.servlet.error.message");
    Throwable ex = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
    if (ex != null) { log("Unhandled error", ex); }
    String title = code == 404 ? "Page not found" : code == 403 ? "Not allowed" : "Something went wrong";
    String text = code == 404 ? "The page you asked for doesn't exist."
                : code == 403 ? (msg != null && !msg.isEmpty() ? msg : "You don't have permission to do that.")
                : "An unexpected error happened. It has been logged. Please try again.";
    User u = (User) session.getAttribute("user");
    String home = u == null ? "index.jsp" : Web.homeFor(u.getRole());
%><!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
<base href="<%= request.getContextPath() %>/">
<title><%= title %> &mdash; StockManager</title>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="css/style.css"></head>
<body><div class="page-wrapper" style="align-items:center; justify-content:center; padding:1.5rem">
    <div class="card" style="max-width:460px; width:100%; text-align:center; padding:2.5rem 2rem">
        <div style="font-size:3rem; font-weight:800; color:var(--accent-hover)"><%= code %></div>
        <div class="page-title" style="margin:.5rem 0"><%= title %></div>
        <p class="text-muted" style="margin-bottom:1.5rem"><%= Web.h(text) %></p>
        <a class="btn btn-primary" href="<%= home %>">Go to my home page</a>
    </div>
</div></body></html>
