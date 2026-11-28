package com.quickbite.delivery.repository;

import com.quickbite.delivery.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findByOrderId(Long orderId);
    List<Delivery> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Delivery> findByAssignedPartnerIdOrderByCreatedAtDesc(Long assignedPartnerId);
}
