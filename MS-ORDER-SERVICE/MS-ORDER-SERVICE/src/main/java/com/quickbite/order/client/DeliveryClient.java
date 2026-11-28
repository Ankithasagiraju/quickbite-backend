package com.quickbite.order.client;

import com.quickbite.order.dto.CreateDeliveryClientRequest;
import com.quickbite.order.dto.DeliveryClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "ms-delivery-service")
public interface DeliveryClient {

    @PostMapping("/api/deliveries")
    DeliveryClientResponse createDelivery(@RequestBody CreateDeliveryClientRequest request);

    @PatchMapping("/api/deliveries/{deliveryId}/status")
    DeliveryClientResponse updateDeliveryStatus(@PathVariable("deliveryId") Long deliveryId,
                                                @RequestBody Map<String, String> body);
}
