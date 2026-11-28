package com.quickbite.delivery;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.delivery.client.OrderClient;
import com.quickbite.delivery.dto.CreateDeliveryRequest;
import com.quickbite.delivery.dto.DeliveryPartnerRequest;
import com.quickbite.delivery.dto.UpdateDeliveryStatusRequest;
import com.quickbite.delivery.entity.DeliveryStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DeliveryServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderClient orderClient;

    @Test
    void partnerRegistrationAssignmentRejectionReassignmentAndDeliveryCompletion() throws Exception {
        DeliveryPartnerRequest p1 = new DeliveryPartnerRequest();
        p1.setUserId(201L);
        p1.setFullName("Ravi Rider");
        p1.setPhone("9000011111");
        p1.setVehicleType("Scooter");
        p1.setVehicleNumber("KA01AB1234");
        MvcResult r1 = mockMvc.perform(post("/api/delivery-partners/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p1)))
                .andExpect(status().isCreated())
                .andReturn();
        Long partner1Id = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asLong();

        DeliveryPartnerRequest p2 = new DeliveryPartnerRequest();
        p2.setUserId(202L);
        p2.setFullName("Sita Courier");
        p2.setPhone("9000022222");
        p2.setVehicleType("Bike");
        p2.setVehicleNumber("KA02CD5678");
        MvcResult r2 = mockMvc.perform(post("/api/delivery-partners/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(p2)))
                .andExpect(status().isCreated())
                .andReturn();
        Long partner2Id = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asLong();

        CreateDeliveryRequest dReq = new CreateDeliveryRequest();
        dReq.setOrderId(501L);
        dReq.setCustomerId(11L);
        dReq.setCustomerName("Alice");
        dReq.setCustomerPhone("9998887776");
        dReq.setDeliveryAddress("742 Evergreen Terrace");
        dReq.setRestaurantId(3L);
        dReq.setRestaurantName("Spice Garden");
        dReq.setPickupAddress("42 Curry Lane");

        MvcResult created = mockMvc.perform(post("/api/deliveries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedPartnerId").value(partner1Id))
                .andReturn();
        Long deliveryId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Partner 1 rejects -> automatically reassigns to Partner 2
        mockMvc.perform(post("/api/deliveries/" + deliveryId + "/reject")
                        .param("partnerId", String.valueOf(partner1Id))
                        .param("reason", "Flat tire"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedPartnerId").value(partner2Id));

        // Partner 2 accepts & completes delivery
        mockMvc.perform(post("/api/deliveries/" + deliveryId + "/accept")
                        .param("partnerId", String.valueOf(partner2Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        UpdateDeliveryStatusRequest deliveredReq = new UpdateDeliveryStatusRequest();
        deliveredReq.setStatus(DeliveryStatus.DELIVERED);
        deliveredReq.setNotes("Handed to customer");

        mockMvc.perform(patch("/api/deliveries/" + deliveryId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveredReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        verify(orderClient).updateOrderStatus(501L, "DELIVERED");
    }
}
