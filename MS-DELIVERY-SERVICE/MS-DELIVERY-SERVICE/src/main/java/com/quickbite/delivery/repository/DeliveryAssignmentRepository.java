package com.quickbite.delivery.repository;

import com.quickbite.delivery.entity.DeliveryAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryAssignmentRepository extends JpaRepository<DeliveryAssignment, Long> {
    List<DeliveryAssignment> findByPartnerIdOrderByAssignedAtDesc(Long partnerId);
    List<DeliveryAssignment> findByDeliveryIdOrderByAssignedAtDesc(Long deliveryId);
}
