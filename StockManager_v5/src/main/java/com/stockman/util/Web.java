package com.stockman.util;

import com.stockman.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Locale;

/**
 * Small helpers shared by servlets and JSPs:
 * HTML escaping, money formatting, flash messages, status labels/badges.
 */
public final class Web {

    private Web() {}

    // ---------- output ----------

    /** HTML-escapes any value (null becomes ""). Use for EVERY user-supplied value printed in a JSP. */
    public static String h(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (char c : s.toCharArray()) {
            switch (c) {
                case '<':  sb.append("&lt;"); break;
                case '>':  sb.append("&gt;"); break;
                case '&':  sb.append("&amp;"); break;
                case '"':  sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Formats an amount as Indian Rupees, e.g. ₹1,299.00 */
    public static String money(double v) {
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(new Locale("en", "IN"));
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "₹" + nf.format(v);
    }

    public static String orEmpty(String s, String fallback) {
        return (s == null || s.trim().isEmpty()) ? fallback : s;
    }

    // ---------- session / request ----------

    public static User currentUser(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (User) s.getAttribute("user");
    }

    /** Stores a one-time message shown on the next page (type: success | danger | amber). */
    public static void flash(HttpServletRequest req, String type, String msg) {
        req.getSession().setAttribute("flashType", type);
        req.getSession().setAttribute("flashMsg", msg);
    }

    public static int intParam(HttpServletRequest req, String name, int def) {
        return ValidationUtil.parseInt(req.getParameter(name), def);
    }

    public static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    // ---------- status helpers ----------

    public static String statusLabel(String status) {
        if (status == null) return "Unknown";
        switch (status) {
            case "pending":          return "Placed";
            case "confirmed":        return "Confirmed";
            case "processing":       return "Packed · Ready to ship";
            case "assigned":         return "Rider assigned";
            case "accepted":         return "Rider accepted";
            case "picked_up":        return "Picked up";
            case "in_transit":       return "Out for delivery";
            case "out_for_delivery": return "Out for delivery";
            case "delivered":        return "Delivered";
            case "cancelled":        return "Cancelled";
            case "returned":         return "Returned";
            case "failed":           return "Delivery failed";
            case "declined":         return "Declined";
            case "requested":        return "Return requested";
            case "approved":         return "Approved";
            case "rejected":         return "Rejected";
            case "refunded":         return "Refunded";
            case "paid":             return "Paid";
            default:
                String s = status.replace('_', ' ');
                return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
        }
    }

    /** Returns the CSS badge class for any order / delivery / return / payment status. */
    public static String badge(String status) {
        if (status == null) return "badge-muted";
        switch (status) {
            case "delivered": case "paid": case "refunded": case "approved": return "badge-green";
            case "cancelled": case "failed": case "rejected": case "returned": case "declined": return "badge-red";
            case "in_transit": case "out_for_delivery": case "picked_up": return "badge-blue";
            case "processing": case "assigned": case "accepted": return "badge-accepted";
            default: return "badge-amber";
        }
    }

    public static String roleLabel(String role) {
        if (role == null) return "";
        switch (role) {
            case "client": return "Buyer";
            case "seller": return "Seller";
            case "admin": return "Admin";
            case "delivery_partner": return "Delivery partner";
            default: return role;
        }
    }

    /** Where each role lands after login. */
    public static String homeFor(String role) {
        if ("admin".equals(role)) return "admin";
        if ("seller".equals(role)) return "seller-dashboard";
        if ("delivery_partner".equals(role)) return "delivery-dashboard";
        return "catalog";
    }

    public static String clientIp(HttpServletRequest req) {
        String f = req.getHeader("X-Forwarded-For");
        return (f != null && !f.isEmpty()) ? f.split(",")[0].trim() : req.getRemoteAddr();
    }
}
