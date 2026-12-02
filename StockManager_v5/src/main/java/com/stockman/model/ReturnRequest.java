package com.stockman.model;

import java.sql.Timestamp;

public class ReturnRequest {
    private int id;
    private int orderId;
    private int orderItemId;
    private String productName;
    private String customerName;
    private String reason;
    private String status;
    private Timestamp requestedAt;
    private Timestamp resolvedAt;
    private int resolvedBy;
    private String resolvedByName;

    public ReturnRequest() {
        this.status = "requested";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getOrderItemId() { return orderItemId; }
    public void setOrderItemId(int orderItemId) { this.orderItemId = orderItemId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Timestamp requestedAt) { this.requestedAt = requestedAt; }

    public Timestamp getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Timestamp resolvedAt) { this.resolvedAt = resolvedAt; }

    public int getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(int resolvedBy) { this.resolvedBy = resolvedBy; }

    public String getResolvedByName() { return resolvedByName; }
    public void setResolvedByName(String resolvedByName) { this.resolvedByName = resolvedByName; }

    public String getStatusLabel() {
        if (status == null) return "Unknown";
        switch (status) {
            case "requested": return "Requested";
            case "approved":  return "Approved";
            case "rejected":  return "Rejected";
            case "picked_up": return "Picked Up";
            case "refunded":  return "Refunded";
            default:          return status;
        }
    }

    public String getStatusBadgeClass() {
        if (status == null) return "badge-muted";
        switch (status) {
            case "refunded":  return "badge-success";
            case "rejected":  return "badge-danger";
            case "approved":
            case "picked_up": return "badge-info";
            default:          return "badge-warning";
        }
    }

    private int customerId;
    private double orderAmount;
    public int getCustomerId() { return customerId; }
    public void setCustomerId(int v) { this.customerId = v; }
    public double getOrderAmount() { return orderAmount; }
    public void setOrderAmount(double v) { this.orderAmount = v; }
}
