package com.quickbite.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.payment.client.OrderClient;
import com.quickbite.payment.dto.OrderSummaryDto;
import com.quickbite.payment.dto.PaymentRequest;
import com.quickbite.payment.entity.PaymentMethod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderClient orderClient;

    @Test
    void processPaymentIdempotencyAndFailureHandling() throws Exception {
        OrderSummaryDto order = new OrderSummaryDto();
        order.setId(101L);
        order.setCustomerId(7L);
        order.setTotalAmount(new BigDecimal("25.50"));
        order.setStatus("PENDING");
        when(orderClient.getOrderById(101L)).thenReturn(order);

        PaymentRequest req = new PaymentRequest();
        req.setOrderId(101L);
        req.setCustomerId(7L);
        req.setAmount(new BigDecimal("25.50"));
        req.setPaymentMethod(PaymentMethod.UPI);
        req.setUpiId("alice@okaxis");
        req.setIdempotencyKey("idem-order-101");

        // First call creates payment
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.duplicatePrevented").value(false));

        // Second call with same idempotencyKey returns replay without charging again
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicatePrevented").value(true));

        // Third call with different idempotencyKey for same already-paid order returns 409 Conflict
        req.setIdempotencyKey("idem-order-101-retry");
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }
}
