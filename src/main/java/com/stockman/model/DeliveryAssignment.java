package com.stockman.model;

import java.sql.Timestamp;

public class DeliveryAssignment {
    private int id;
    private int orderId;
    private int partnerId;
    private String partnerName;
    private String partnerPhone;
    private String customerName;
    private String shippingAddress;
    private double orderAmount;
    private Timestamp assignedAt;
    private Timestamp acceptedAt;
    private Timestamp pickedUpAt;
    private Timestamp deliveredAt;
    private String status;
    private String failureReason;
    private String deliveryProofUrl;

    public DeliveryAssignment() {
        this.status = "assigned";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getPartnerId() { return partnerId; }
    public void setPartnerId(int partnerId) { this.partnerId = partnerId; }

    public String getPartnerName() { return partnerName; }
    public void setPartnerName(String partnerName) { this.partnerName = partnerName; }

    public String getPartnerPhone() { return partnerPhone; }
    public void setPartnerPhone(String partnerPhone) { this.partnerPhone = partnerPhone; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public double getOrderAmount() { return orderAmount; }
    public void setOrderAmount(double orderAmount) { this.orderAmount = orderAmount; }

    public Timestamp getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Timestamp assignedAt) { this.assignedAt = assignedAt; }

    public Timestamp getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(Timestamp acceptedAt) { this.acceptedAt = acceptedAt; }

    public Timestamp getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(Timestamp pickedUpAt) { this.pickedUpAt = pickedUpAt; }

    public Timestamp getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Timestamp deliveredAt) { this.deliveredAt = deliveredAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getDeliveryProofUrl() { return deliveryProofUrl; }
    public void setDeliveryProofUrl(String deliveryProofUrl) { this.deliveryProofUrl = deliveryProofUrl; }

    /** Returns a human-readable status label. */
    public String getStatusLabel() {
        if (status == null) return "Unknown";
        switch (status) {
            case "assigned":   return "Assigned";
            case "accepted":   return "Accepted";
            case "picked_up":  return "Picked Up";
            case "in_transit": return "In Transit";
            case "delivered":  return "Delivered";
            case "failed":     return "Failed";
            case "declined":   return "Declined";
            default:           return status;
        }
    }

    /** Returns CSS class for the status badge. */
    public String getStatusBadgeClass() {
        if (status == null) return "badge-muted";
        switch (status) {
            case "delivered":  return "badge-success";
            case "failed":
            case "declined":   return "badge-danger";
            case "in_transit": return "badge-info";
            case "assigned":   return "badge-warning";
            default:           return "badge-primary";
        }
    }

    // ---- extra fields for the rider's job card ----
    private String customerPhone;
    private String paymentMethod;
    private String paymentStatus;
    private String orderStatus;
    private java.util.List<OrderItem> items = new java.util.ArrayList<>();
    private String pickupInfo;

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String v) { this.customerPhone = v; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String v) { this.paymentMethod = v; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String v) { this.paymentStatus = v; }
    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String v) { this.orderStatus = v; }
    public java.util.List<OrderItem> getItems() { return items; }
    public void setItems(java.util.List<OrderItem> v) { this.items = v; }
    public String getPickupInfo() { return pickupInfo; }
    public void setPickupInfo(String v) { this.pickupInfo = v; }
    /** Cash the rider must collect at the door. */
    public double getCodToCollect() { return "cod".equals(paymentMethod) && !"paid".equals(paymentStatus) ? orderAmount : 0; }
}
