package com.quickbite.order.client;

import com.quickbite.order.dto.PaymentClientRequest;
import com.quickbite.order.dto.PaymentClientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ms-payment-service")
public interface PaymentClient {

    @PostMapping("/api/payments")
    PaymentClientResponse processPayment(@RequestBody PaymentClientRequest request);

    @PostMapping("/api/payments/order/{orderId}/refund")
    PaymentClientResponse refundOrderPayment(@PathVariable("orderId") Long orderId);
}
