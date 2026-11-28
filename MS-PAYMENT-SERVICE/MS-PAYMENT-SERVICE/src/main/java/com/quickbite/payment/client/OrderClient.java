package com.quickbite.payment.client;

import com.quickbite.payment.dto.OrderSummaryDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-order-service")
public interface OrderClient {

    @GetMapping("/api/orders/{id}")
    OrderSummaryDto getOrderById(@PathVariable("id") Long id);
}
