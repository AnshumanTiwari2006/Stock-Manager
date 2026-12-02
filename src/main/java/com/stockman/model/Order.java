package com.stockman.model;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private int id;
    private int userId;
    private String customerName;
    private String customerUsername;
    private double totalAmount;
    private String status;
    private String shippingName;
    private String shippingPhone;
    private String shippingAddress;
    private String billingAddress;
    private String paymentMethod;
    private String paymentStatus;
    private int deliveryPartnerId;
    private String deliveryPartnerName;
    private String trackingNumber;
    private java.sql.Date estimatedDelivery;
    private Timestamp actualDelivery;
    private String notes;
    private String cancelledReason;
    private Timestamp cancelledAt;
    private Timestamp orderDate;
    private Timestamp updatedAt;
    private List<OrderItem> items;

    public Order() {
        this.items = new ArrayList<>();
        this.paymentMethod = "cod";
        this.paymentStatus = "pending";
        this.status = "pending";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerUsername() { return customerUsername; }
    public void setCustomerUsername(String customerUsername) { this.customerUsername = customerUsername; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getShippingName() { return shippingName; }
    public void setShippingName(String shippingName) { this.shippingName = shippingName; }

    public String getShippingPhone() { return shippingPhone; }
    public void setShippingPhone(String shippingPhone) { this.shippingPhone = shippingPhone; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public String getBillingAddress() { return billingAddress; }
    public void setBillingAddress(String billingAddress) { this.billingAddress = billingAddress; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public int getDeliveryPartnerId() { return deliveryPartnerId; }
    public void setDeliveryPartnerId(int deliveryPartnerId) { this.deliveryPartnerId = deliveryPartnerId; }

    public String getDeliveryPartnerName() { return deliveryPartnerName; }
    public void setDeliveryPartnerName(String deliveryPartnerName) { this.deliveryPartnerName = deliveryPartnerName; }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public java.sql.Date getEstimatedDelivery() { return estimatedDelivery; }
    public void setEstimatedDelivery(java.sql.Date estimatedDelivery) { this.estimatedDelivery = estimatedDelivery; }

    public Timestamp getActualDelivery() { return actualDelivery; }
    public void setActualDelivery(Timestamp actualDelivery) { this.actualDelivery = actualDelivery; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCancelledReason() { return cancelledReason; }
    public void setCancelledReason(String cancelledReason) { this.cancelledReason = cancelledReason; }

    public Timestamp getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(Timestamp cancelledAt) { this.cancelledAt = cancelledAt; }

    public Timestamp getOrderDate() { return orderDate; }
    public void setOrderDate(Timestamp orderDate) { this.orderDate = orderDate; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    /** Returns a human-readable status label. */
    public String getStatusLabel() {
        if (status == null) return "Unknown";
        switch (status) {
            case "pending":          return "Pending";
            case "confirmed":        return "Confirmed";
            case "processing":       return "Processing";
            case "assigned":         return "Assigned";
            case "picked_up":        return "Picked Up";
            case "in_transit":       return "In Transit";
            case "out_for_delivery": return "Out for Delivery";
            case "delivered":        return "Delivered";
            case "cancelled":        return "Cancelled";
            case "returned":         return "Returned";
            default:                 return status;
        }
    }

    /** Returns CSS class for the order status badge. */
    public String getStatusBadgeClass() {
        if (status == null) return "badge-muted";
        switch (status) {
            case "delivered":        return "badge-success";
            case "cancelled":
            case "returned":         return "badge-danger";
            case "in_transit":
            case "out_for_delivery": return "badge-info";
            case "pending":          return "badge-warning";
            default:                 return "badge-primary";
        }
    }

    /** Returns CSS class for payment status badge. */
    public String getPaymentBadgeClass() {
        if ("paid".equals(paymentStatus)) return "badge-success";
        if ("refunded".equals(paymentStatus)) return "badge-danger";
        return "badge-warning";
    }

    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    // ---- extra view fields (seller view / dispatch) ----
    private double sellerSubtotal;
    private int sellerItemCount;
    private boolean sellerPacked;
    private String deliveryPartnerPhone;
    private int activeAssignmentId;

    public double getSellerSubtotal() { return sellerSubtotal; }
    public void setSellerSubtotal(double v) { this.sellerSubtotal = v; }
    public int getSellerItemCount() { return sellerItemCount; }
    public void setSellerItemCount(int v) { this.sellerItemCount = v; }
    public boolean isSellerPacked() { return sellerPacked; }
    public void setSellerPacked(boolean v) { this.sellerPacked = v; }
    public String getDeliveryPartnerPhone() { return deliveryPartnerPhone; }
    public void setDeliveryPartnerPhone(String v) { this.deliveryPartnerPhone = v; }
    public int getActiveAssignmentId() { return activeAssignmentId; }
    public void setActiveAssignmentId(int v) { this.activeAssignmentId = v; }
}
