package com.quickbite.delivery.repository;

import com.quickbite.delivery.entity.DeliveryHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryHistoryRepository extends JpaRepository<DeliveryHistory, Long> {
    List<DeliveryHistory> findByDeliveryIdOrderByTimestampAsc(Long deliveryId);
}
