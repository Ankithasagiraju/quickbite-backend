package com.quickbite.delivery.dto;

import com.quickbite.delivery.entity.AssignmentStatus;
import com.quickbite.delivery.entity.DeliveryStatus;
import java.time.LocalDateTime;
import java.util.List;

public class DeliveryResponse {
    private Long id;
    private Long orderId;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private String deliveryAddress;
    private Long restaurantId;
    private String restaurantName;
    private String pickupAddress;
    private Long assignedPartnerId;
    private String assignedPartnerName;
    private String assignedPartnerPhone;
    private DeliveryStatus status;
    private Integer estimatedMinutes;
    private LocalDateTime estimatedDeliveryTime;
    private LocalDateTime actualDeliveryTime;
    private LocalDateTime createdAt;
    private List<AssignmentDto> assignments;
    private List<HistoryDto> history;

    public static class AssignmentDto {
        private Long id;
        private Long partnerId;
        private String partnerName;
        private AssignmentStatus status;
        private String rejectionReason;
        private LocalDateTime assignedAt;
        private LocalDateTime respondedAt;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public Long getPartnerId() {
            return partnerId;
        }

        public void setPartnerId(Long partnerId) {
            this.partnerId = partnerId;
        }

        public String getPartnerName() {
            return partnerName;
        }

        public void setPartnerName(String partnerName) {
            this.partnerName = partnerName;
        }

        public AssignmentStatus getStatus() {
            return status;
        }

        public void setStatus(AssignmentStatus status) {
            this.status = status;
        }

        public String getRejectionReason() {
            return rejectionReason;
        }

        public void setRejectionReason(String rejectionReason) {
            this.rejectionReason = rejectionReason;
        }

        public LocalDateTime getAssignedAt() {
            return assignedAt;
        }

        public void setAssignedAt(LocalDateTime assignedAt) {
            this.assignedAt = assignedAt;
        }

        public LocalDateTime getRespondedAt() {
            return respondedAt;
        }

        public void setRespondedAt(LocalDateTime respondedAt) {
            this.respondedAt = respondedAt;
        }
    }

    public static class HistoryDto {
        private Long id;
        private DeliveryStatus status;
        private String notes;
        private String updatedBy;
        private LocalDateTime timestamp;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public DeliveryStatus getStatus() {
            return status;
        }

        public void setStatus(DeliveryStatus status) {
            this.status = status;
        }

        public String getNotes() {
            return notes;
        }

        public void setNotes(String notes) {
            this.notes = notes;
        }

        public String getUpdatedBy() {
            return updatedBy;
        }

        public void setUpdatedBy(String updatedBy) {
            this.updatedBy = updatedBy;
        }

        public LocalDateTime getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public void setRestaurantName(String restaurantName) {
        this.restaurantName = restaurantName;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public void setPickupAddress(String pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public Long getAssignedPartnerId() {
        return assignedPartnerId;
    }

    public void setAssignedPartnerId(Long assignedPartnerId) {
        this.assignedPartnerId = assignedPartnerId;
    }

    public String getAssignedPartnerName() {
        return assignedPartnerName;
    }

    public void setAssignedPartnerName(String assignedPartnerName) {
        this.assignedPartnerName = assignedPartnerName;
    }

    public String getAssignedPartnerPhone() {
        return assignedPartnerPhone;
    }

    public void setAssignedPartnerPhone(String assignedPartnerPhone) {
        this.assignedPartnerPhone = assignedPartnerPhone;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public Integer getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(Integer estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public LocalDateTime getEstimatedDeliveryTime() {
        return estimatedDeliveryTime;
    }

    public void setEstimatedDeliveryTime(LocalDateTime estimatedDeliveryTime) {
        this.estimatedDeliveryTime = estimatedDeliveryTime;
    }

    public LocalDateTime getActualDeliveryTime() {
        return actualDeliveryTime;
    }

    public void setActualDeliveryTime(LocalDateTime actualDeliveryTime) {
        this.actualDeliveryTime = actualDeliveryTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<AssignmentDto> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<AssignmentDto> assignments) {
        this.assignments = assignments;
    }

    public List<HistoryDto> getHistory() {
        return history;
    }

    public void setHistory(List<HistoryDto> history) {
        this.history = history;
    }
}
