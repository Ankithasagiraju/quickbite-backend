package com.quickbite.payment.repository;

import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    Optional<Payment> findTopByOrderIdOrderByCreatedAtDesc(Long orderId);
    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    List<Payment> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    boolean existsByOrderIdAndStatus(Long orderId, PaymentStatus status);
}
