package com.quickbite.delivery.service;

import com.quickbite.delivery.client.OrderClient;
import com.quickbite.delivery.dto.CreateDeliveryRequest;
import com.quickbite.delivery.dto.DeliveryPartnerRequest;
import com.quickbite.delivery.dto.DeliveryPartnerResponse;
import com.quickbite.delivery.dto.DeliveryResponse;
import com.quickbite.delivery.dto.UpdateDeliveryStatusRequest;
import com.quickbite.delivery.entity.*;
import com.quickbite.delivery.repository.DeliveryPartnerRepository;
import com.quickbite.delivery.repository.DeliveryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DeliveryService {

    private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

    private final DeliveryRepository deliveryRepository;
    private final DeliveryPartnerRepository partnerRepository;
    private final OrderClient orderClient;

    public DeliveryService(DeliveryRepository deliveryRepository,
                           DeliveryPartnerRepository partnerRepository,
                           OrderClient orderClient) {
        this.deliveryRepository = deliveryRepository;
        this.partnerRepository = partnerRepository;
        this.orderClient = orderClient;
    }

    @Transactional
    public DeliveryPartnerResponse registerOrUpdatePartner(DeliveryPartnerRequest request) {
        DeliveryPartner partner = partnerRepository.findByUserId(request.getUserId())
                .orElseGet(DeliveryPartner::new);
        partner.setUserId(request.getUserId());
        partner.setFullName(request.getFullName().trim());
        partner.setPhone(request.getPhone().trim());
        partner.setVehicleType(request.getVehicleType().trim());
        partner.setVehicleNumber(request.getVehicleNumber().trim());
        partner.setCurrentZone(request.getCurrentZone());
        if (request.getAvailable() != null) {
            partner.setAvailable(request.getAvailable());
        }
        return toPartnerResponse(partnerRepository.save(partner));
    }

    public List<DeliveryPartnerResponse> getAllPartners() {
        return partnerRepository.findAll().stream().map(this::toPartnerResponse).toList();
    }

    public List<DeliveryPartnerResponse> getAvailablePartners() {
        return partnerRepository.findByAvailableTrueAndActiveTrueOrderByTotalDeliveriesAsc()
                .stream().map(this::toPartnerResponse).toList();
    }

    public DeliveryPartnerResponse getPartnerByUserId(Long userId) {
        DeliveryPartner partner = partnerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Delivery partner profile not found for userId: " + userId));
        return toPartnerResponse(partner);
    }

    @Transactional
    public DeliveryPartnerResponse updatePartnerAvailability(Long partnerId, boolean available) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        partner.setAvailable(available);
        return toPartnerResponse(partnerRepository.save(partner));
    }

    @Transactional
    public DeliveryPartnerResponse updatePartnerActiveStatus(Long partnerId, boolean active) {
        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        partner.setActive(active);
        if (!active) {
            partner.setAvailable(false);
        }
        return toPartnerResponse(partnerRepository.save(partner));
    }

    @Transactional
    public DeliveryResponse createDelivery(CreateDeliveryRequest request) {
        Optional<Delivery> existing = deliveryRepository.findByOrderId(request.getOrderId());
        if (existing.isPresent()) {
            return toDeliveryResponse(existing.get());
        }

        Delivery delivery = new Delivery();
        delivery.setOrderId(request.getOrderId());
        delivery.setCustomerId(request.getCustomerId());
        delivery.setCustomerName(request.getCustomerName());
        delivery.setCustomerPhone(request.getCustomerPhone());
        delivery.setDeliveryAddress(request.getDeliveryAddress());
        delivery.setRestaurantId(request.getRestaurantId());
        delivery.setRestaurantName(request.getRestaurantName());
        delivery.setPickupAddress(request.getPickupAddress());
        delivery.setEstimatedMinutes(request.getEstimatedMinutes() != null ? request.getEstimatedMinutes() : 35);
        delivery.setStatus(DeliveryStatus.WAITING_FOR_ASSIGNMENT);

        addHistory(delivery, DeliveryStatus.WAITING_FOR_ASSIGNMENT,
                "Delivery created and queued for partner assignment", "SYSTEM");

        Delivery saved = deliveryRepository.save(delivery);
        autoAssignNextPartner(saved, Set.of());
        return toDeliveryResponse(deliveryRepository.save(saved));
    }

    @Transactional
    public DeliveryResponse assignPartner(Long deliveryId, Long partnerId) {
        Delivery delivery = findDeliveryOrThrow(deliveryId);
        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot assign delivery in status: " + delivery.getStatus());
        }

        if (partnerId == null) {
            autoAssignNextPartner(delivery, Set.of());
            return toDeliveryResponse(deliveryRepository.save(delivery));
        }

        DeliveryPartner partner = findPartnerOrThrow(partnerId);
        if (!partner.isActive() || !partner.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected delivery partner is unavailable");
        }

        releaseCurrentPartnerIfAny(delivery, AssignmentStatus.REASSIGNED);
        assignSpecificPartner(delivery, partner);
        return toDeliveryResponse(deliveryRepository.save(delivery));
    }

    @Transactional
    public DeliveryResponse acceptAssignment(Long deliveryId, Long partnerId) {
        Delivery delivery = findDeliveryOrThrow(deliveryId);
        if (delivery.getAssignedPartnerId() == null || !delivery.getAssignedPartnerId().equals(partnerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Delivery is not currently assigned to partnerId: " + partnerId);
        }

        delivery.setStatus(DeliveryStatus.ACCEPTED);
        delivery.getAssignments().stream()
                .filter(a -> a.getPartnerId().equals(partnerId) && a.getStatus() == AssignmentStatus.OFFERED)
                .forEach(a -> {
                    a.setStatus(AssignmentStatus.ACCEPTED);
                    a.setRespondedAt(LocalDateTime.now());
                });

        addHistory(delivery, DeliveryStatus.ACCEPTED,
                "Delivery accepted by partner " + delivery.getAssignedPartnerName(),
                delivery.getAssignedPartnerName());

        return toDeliveryResponse(deliveryRepository.save(delivery));
    }

    @Transactional
    public DeliveryResponse rejectAssignment(Long deliveryId, Long partnerId, String reason) {
        Delivery delivery = findDeliveryOrThrow(deliveryId);
        if (delivery.getAssignedPartnerId() == null || !delivery.getAssignedPartnerId().equals(partnerId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Delivery is not currently assigned to partnerId: " + partnerId);
        }

        delivery.getAssignments().stream()
                .filter(a -> a.getPartnerId().equals(partnerId) && a.getStatus() == AssignmentStatus.OFFERED)
                .forEach(a -> {
                    a.setStatus(AssignmentStatus.REJECTED);
                    a.setRejectionReason(reason != null && !reason.isBlank() ? reason : "Partner declined assignment");
                    a.setRespondedAt(LocalDateTime.now());
                });

        DeliveryPartner rejectingPartner = partnerRepository.findById(partnerId).orElse(null);
        if (rejectingPartner != null) {
            rejectingPartner.setAvailable(true);
            partnerRepository.save(rejectingPartner);
        }

        delivery.setAssignedPartnerId(null);
        delivery.setAssignedPartnerName(null);
        delivery.setAssignedPartnerPhone(null);
        delivery.setStatus(DeliveryStatus.WAITING_FOR_ASSIGNMENT);

        addHistory(delivery, DeliveryStatus.WAITING_FOR_ASSIGNMENT,
                "Partner " + partnerId + " rejected assignment (" + (reason != null ? reason : "unavailable") + "). Reassigning...",
                "PARTNER_" + partnerId);

        Set<Long> rejectedPartnerIds = delivery.getAssignments().stream()
                .filter(a -> a.getStatus() == AssignmentStatus.REJECTED)
                .map(DeliveryAssignment::getPartnerId)
                .collect(Collectors.toSet());

        autoAssignNextPartner(delivery, rejectedPartnerIds);
        return toDeliveryResponse(deliveryRepository.save(delivery));
    }

    @Transactional
    public DeliveryResponse updateStatus(Long deliveryId, UpdateDeliveryStatusRequest request) {
        Delivery delivery = findDeliveryOrThrow(deliveryId);
        DeliveryStatus target = request.getStatus();

        if (delivery.getStatus() == DeliveryStatus.DELIVERED || delivery.getStatus() == DeliveryStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Delivery is already finalized in status: " + delivery.getStatus());
        }

        delivery.setStatus(target);
        if (target == DeliveryStatus.DELIVERED) {
            delivery.setActualDeliveryTime(LocalDateTime.now());
            completePartnerDelivery(delivery);
        } else if (target == DeliveryStatus.CANCELLED) {
            releaseCurrentPartnerIfAny(delivery, AssignmentStatus.REASSIGNED);
        }

        String actor = request.getUpdatedBy() != null && !request.getUpdatedBy().isBlank()
                ? request.getUpdatedBy()
                : (delivery.getAssignedPartnerName() != null ? delivery.getAssignedPartnerName() : "SYSTEM");
        String notes = request.getNotes() != null && !request.getNotes().isBlank()
                ? request.getNotes()
                : "Delivery status updated to " + target.name();
        addHistory(delivery, target, notes, actor);

        Delivery saved = deliveryRepository.save(delivery);
        syncOrderStatusIfApplicable(saved.getOrderId(), target);
        return toDeliveryResponse(saved);
    }

    public DeliveryResponse getDeliveryById(Long deliveryId) {
        return toDeliveryResponse(findDeliveryOrThrow(deliveryId));
    }

    public DeliveryResponse getDeliveryByOrderId(Long orderId) {
        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Delivery not found for orderId: " + orderId));
        return toDeliveryResponse(delivery);
    }

    public List<DeliveryResponse> getDeliveriesByCustomer(Long customerId) {
        return deliveryRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toDeliveryResponse)
                .toList();
    }

    public List<DeliveryResponse> getPartnerDeliveries(Long partnerId) {
        return deliveryRepository.findByAssignedPartnerIdOrderByCreatedAtDesc(partnerId).stream()
                .map(this::toDeliveryResponse)
                .toList();
    }

    public List<DeliveryResponse.HistoryDto> getDeliveryHistory(Long deliveryId) {
        return toDeliveryResponse(findDeliveryOrThrow(deliveryId)).getHistory();
    }

    public List<DeliveryResponse> getAllDeliveries() {
        return deliveryRepository.findAll().stream().map(this::toDeliveryResponse).toList();
    }

    private void autoAssignNextPartner(Delivery delivery, Set<Long> excludedPartnerIds) {
        List<DeliveryPartner> candidates = partnerRepository
                .findByAvailableTrueAndActiveTrueOrderByTotalDeliveriesAsc()
                .stream()
                .filter(p -> !excludedPartnerIds.contains(p.getId()))
                .toList();

        if (!candidates.isEmpty()) {
            assignSpecificPartner(delivery, candidates.get(0));
        }
    }

    private void assignSpecificPartner(Delivery delivery, DeliveryPartner partner) {
        partner.setAvailable(false);
        partnerRepository.save(partner);

        delivery.setAssignedPartnerId(partner.getId());
        delivery.setAssignedPartnerName(partner.getFullName());
        delivery.setAssignedPartnerPhone(partner.getPhone());
        delivery.setStatus(DeliveryStatus.ASSIGNED);

        DeliveryAssignment assignment = new DeliveryAssignment();
        assignment.setDelivery(delivery);
        assignment.setPartnerId(partner.getId());
        assignment.setPartnerName(partner.getFullName());
        assignment.setStatus(AssignmentStatus.OFFERED);
        delivery.getAssignments().add(assignment);

        addHistory(delivery, DeliveryStatus.ASSIGNED,
                "Assigned to delivery partner " + partner.getFullName(), "DISPATCH");
    }

    private void releaseCurrentPartnerIfAny(Delivery delivery, AssignmentStatus reasonStatus) {
        if (delivery.getAssignedPartnerId() != null) {
            Long prevId = delivery.getAssignedPartnerId();
            partnerRepository.findById(prevId).ifPresent(p -> {
                p.setAvailable(true);
                partnerRepository.save(p);
            });
            delivery.getAssignments().stream()
                    .filter(a -> a.getPartnerId().equals(prevId) && a.getStatus() == AssignmentStatus.OFFERED)
                    .forEach(a -> {
                        a.setStatus(reasonStatus);
                        a.setRespondedAt(LocalDateTime.now());
                    });
        }
    }

    private void completePartnerDelivery(Delivery delivery) {
        if (delivery.getAssignedPartnerId() != null) {
            partnerRepository.findById(delivery.getAssignedPartnerId()).ifPresent(partner -> {
                partner.setAvailable(true);
                partner.setTotalDeliveries((partner.getTotalDeliveries() == null ? 0 : partner.getTotalDeliveries()) + 1);
                partnerRepository.save(partner);
            });
        }
    }

    private void syncOrderStatusIfApplicable(Long orderId, DeliveryStatus status) {
        if (status == DeliveryStatus.OUT_FOR_DELIVERY || status == DeliveryStatus.DELIVERED) {
            try {
                orderClient.updateOrderStatus(orderId, status.name());
            } catch (Exception ex) {
                log.warn("Could not sync order {} status {}: {}", orderId, status, ex.getMessage());
            }
        }
    }

    private void addHistory(Delivery delivery, DeliveryStatus status, String notes, String updatedBy) {
        DeliveryHistory item = new DeliveryHistory();
        item.setDelivery(delivery);
        item.setStatus(status);
        item.setNotes(notes);
        item.setUpdatedBy(updatedBy);
        delivery.getHistory().add(item);
    }

    private Delivery findDeliveryOrThrow(Long id) {
        return deliveryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found: " + id));
    }

    private DeliveryPartner findPartnerOrThrow(Long id) {
        return partnerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery partner not found: " + id));
    }

    private DeliveryPartnerResponse toPartnerResponse(DeliveryPartner partner) {
        DeliveryPartnerResponse dto = new DeliveryPartnerResponse();
        dto.setId(partner.getId());
        dto.setUserId(partner.getUserId());
        dto.setFullName(partner.getFullName());
        dto.setPhone(partner.getPhone());
        dto.setVehicleType(partner.getVehicleType());
        dto.setVehicleNumber(partner.getVehicleNumber());
        dto.setCurrentZone(partner.getCurrentZone());
        dto.setAvailable(partner.isAvailable());
        dto.setActive(partner.isActive());
        dto.setTotalDeliveries(partner.getTotalDeliveries());
        dto.setRating(partner.getRating());
        dto.setCreatedAt(partner.getCreatedAt());
        return dto;
    }

    private DeliveryResponse toDeliveryResponse(Delivery delivery) {
        DeliveryResponse dto = new DeliveryResponse();
        dto.setId(delivery.getId());
        dto.setOrderId(delivery.getOrderId());
        dto.setCustomerId(delivery.getCustomerId());
        dto.setCustomerName(delivery.getCustomerName());
        dto.setCustomerPhone(delivery.getCustomerPhone());
        dto.setDeliveryAddress(delivery.getDeliveryAddress());
        dto.setRestaurantId(delivery.getRestaurantId());
        dto.setRestaurantName(delivery.getRestaurantName());
        dto.setPickupAddress(delivery.getPickupAddress());
        dto.setAssignedPartnerId(delivery.getAssignedPartnerId());
        dto.setAssignedPartnerName(delivery.getAssignedPartnerName());
        dto.setAssignedPartnerPhone(delivery.getAssignedPartnerPhone());
        dto.setStatus(delivery.getStatus());
        dto.setEstimatedMinutes(delivery.getEstimatedMinutes());
        dto.setEstimatedDeliveryTime(delivery.getEstimatedDeliveryTime());
        dto.setActualDeliveryTime(delivery.getActualDeliveryTime());
        dto.setCreatedAt(delivery.getCreatedAt());

        dto.setAssignments(delivery.getAssignments().stream().map(a -> {
            DeliveryResponse.AssignmentDto ad = new DeliveryResponse.AssignmentDto();
            ad.setId(a.getId());
            ad.setPartnerId(a.getPartnerId());
            ad.setPartnerName(a.getPartnerName());
            ad.setStatus(a.getStatus());
            ad.setRejectionReason(a.getRejectionReason());
            ad.setAssignedAt(a.getAssignedAt());
            ad.setRespondedAt(a.getRespondedAt());
            return ad;
        }).toList());

        dto.setHistory(delivery.getHistory().stream().map(h -> {
            DeliveryResponse.HistoryDto hd = new DeliveryResponse.HistoryDto();
            hd.setId(h.getId());
            hd.setStatus(h.getStatus());
            hd.setNotes(h.getNotes());
            hd.setUpdatedBy(h.getUpdatedBy());
            hd.setTimestamp(h.getTimestamp());
            return hd;
        }).toList());

        return dto;
    }
}
