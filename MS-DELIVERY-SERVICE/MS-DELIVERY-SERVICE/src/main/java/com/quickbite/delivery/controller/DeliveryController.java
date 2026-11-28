package com.quickbite.delivery.controller;

import com.quickbite.delivery.dto.CreateDeliveryRequest;
import com.quickbite.delivery.dto.DeliveryPartnerRequest;
import com.quickbite.delivery.dto.DeliveryPartnerResponse;
import com.quickbite.delivery.dto.DeliveryResponse;
import com.quickbite.delivery.dto.UpdateDeliveryStatusRequest;
import com.quickbite.delivery.service.DeliveryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/delivery-partners/register")
    public ResponseEntity<DeliveryPartnerResponse> registerPartner(@Valid @RequestBody DeliveryPartnerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryService.registerOrUpdatePartner(request));
    }

    @GetMapping("/delivery-partners")
    public ResponseEntity<List<DeliveryPartnerResponse>> getAllPartners() {
        return ResponseEntity.ok(deliveryService.getAllPartners());
    }

    @GetMapping("/delivery-partners/available")
    public ResponseEntity<List<DeliveryPartnerResponse>> getAvailablePartners() {
        return ResponseEntity.ok(deliveryService.getAvailablePartners());
    }

    @GetMapping("/delivery-partners/user/{userId}")
    public ResponseEntity<DeliveryPartnerResponse> getPartnerByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(deliveryService.getPartnerByUserId(userId));
    }

    @PatchMapping("/delivery-partners/{partnerId}/availability")
    public ResponseEntity<DeliveryPartnerResponse> updateAvailability(@PathVariable Long partnerId,
                                                                      @RequestParam boolean available) {
        return ResponseEntity.ok(deliveryService.updatePartnerAvailability(partnerId, available));
    }

    @PatchMapping("/delivery-partners/{partnerId}/status")
    public ResponseEntity<DeliveryPartnerResponse> updateActiveStatus(@PathVariable Long partnerId,
                                                                      @RequestParam boolean active) {
        return ResponseEntity.ok(deliveryService.updatePartnerActiveStatus(partnerId, active));
    }

    @PostMapping("/deliveries")
    public ResponseEntity<DeliveryResponse> createDelivery(@Valid @RequestBody CreateDeliveryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deliveryService.createDelivery(request));
    }

    @PostMapping("/deliveries/{deliveryId}/assign")
    public ResponseEntity<DeliveryResponse> assignPartner(@PathVariable Long deliveryId,
                                                          @RequestParam(required = false) Long partnerId) {
        return ResponseEntity.ok(deliveryService.assignPartner(deliveryId, partnerId));
    }

    @PostMapping("/deliveries/{deliveryId}/accept")
    public ResponseEntity<DeliveryResponse> acceptAssignment(@PathVariable Long deliveryId,
                                                             @RequestParam Long partnerId) {
        return ResponseEntity.ok(deliveryService.acceptAssignment(deliveryId, partnerId));
    }

    @PostMapping("/deliveries/{deliveryId}/reject")
    public ResponseEntity<DeliveryResponse> rejectAssignment(@PathVariable Long deliveryId,
                                                             @RequestParam Long partnerId,
                                                             @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(deliveryService.rejectAssignment(deliveryId, partnerId, reason));
    }

    @PatchMapping("/deliveries/{deliveryId}/status")
    public ResponseEntity<DeliveryResponse> updateStatus(@PathVariable Long deliveryId,
                                                         @Valid @RequestBody UpdateDeliveryStatusRequest request) {
        return ResponseEntity.ok(deliveryService.updateStatus(deliveryId, request));
    }

    @GetMapping("/deliveries/{deliveryId}")
    public ResponseEntity<DeliveryResponse> getDeliveryById(@PathVariable Long deliveryId) {
        return ResponseEntity.ok(deliveryService.getDeliveryById(deliveryId));
    }

    @GetMapping("/deliveries/order/{orderId}")
    public ResponseEntity<DeliveryResponse> getDeliveryByOrderId(@PathVariable Long orderId) {
        return ResponseEntity.ok(deliveryService.getDeliveryByOrderId(orderId));
    }

    @GetMapping("/deliveries/customer/{customerId}")
    public ResponseEntity<List<DeliveryResponse>> getDeliveriesByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(deliveryService.getDeliveriesByCustomer(customerId));
    }

    @GetMapping("/deliveries/partner/{partnerId}/assignments")
    public ResponseEntity<List<DeliveryResponse>> getPartnerAssignments(@PathVariable Long partnerId) {
        return ResponseEntity.ok(deliveryService.getPartnerDeliveries(partnerId));
    }

    @GetMapping("/deliveries/{deliveryId}/history")
    public ResponseEntity<List<DeliveryResponse.HistoryDto>> getDeliveryHistory(@PathVariable Long deliveryId) {
        return ResponseEntity.ok(deliveryService.getDeliveryHistory(deliveryId));
    }

    @GetMapping("/deliveries")
    public ResponseEntity<List<DeliveryResponse>> getAllDeliveries() {
        return ResponseEntity.ok(deliveryService.getAllDeliveries());
    }
}
