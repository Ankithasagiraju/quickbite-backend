package com.quickbite.payment.service;

import com.quickbite.payment.client.OrderClient;
import com.quickbite.payment.dto.OrderSummaryDto;
import com.quickbite.payment.dto.PaymentRequest;
import com.quickbite.payment.dto.PaymentResponse;
import com.quickbite.payment.dto.TransactionDto;
import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentMethod;
import com.quickbite.payment.entity.PaymentStatus;
import com.quickbite.payment.entity.Transaction;
import com.quickbite.payment.repository.PaymentRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderClient orderClient;

    public PaymentService(PaymentRepository paymentRepository, OrderClient orderClient) {
        this.paymentRepository = paymentRepository;
        this.orderClient = orderClient;
    }

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request, String headerIdempotencyKey) {
        String idempotencyKey = resolveIdempotencyKey(request, headerIdempotencyKey);

        Optional<Payment> existingByKey = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existingByKey.isPresent()) {
            PaymentResponse replay = toPaymentResponse(existingByKey.get());
            replay.setDuplicatePrevented(true);
            return replay;
        }

        if (paymentRepository.existsByOrderIdAndStatus(request.getOrderId(), PaymentStatus.SUCCESS)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Duplicate payment prevented: Order " + request.getOrderId() + " is already paid");
        }

        OrderSummaryDto order = fetchAndValidateOrder(request);

        String txnId = "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setCustomerId(request.getCustomerId());
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("USD");
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionId(txnId);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setGatewayMode("SANDBOX");
        payment.setPaymentDetailsSummary(buildSafePaymentSummary(request));

        String failureReason = evaluateSandboxFailure(request);
        Transaction txn = new Transaction();
        txn.setPayment(payment);
        txn.setTransactionId(txnId);
        txn.setTransactionType("CHARGE");
        txn.setAmount(order.getTotalAmount());

        if (failureReason != null) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(failureReason);
            txn.setStatus(PaymentStatus.FAILED);
            txn.setGatewayResponse("SANDBOX_DECLINED: " + failureReason);
        } else {
            payment.setStatus(PaymentStatus.SUCCESS);
            txn.setStatus(PaymentStatus.SUCCESS);
            txn.setGatewayResponse("SANDBOX_APPROVED: " + request.getPaymentMethod().name());
        }

        payment.getTransactions().add(txn);
        Payment saved = paymentRepository.save(payment);
        return toPaymentResponse(saved);
    }

    @Transactional
    public PaymentResponse refundOrderPayment(Long orderId) {
        Payment payment = paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No payment record found for orderId: " + orderId));

        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            PaymentResponse replay = toPaymentResponse(payment);
            replay.setDuplicatePrevented(true);
            return replay;
        }
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only successful payments can be refunded. Current status: " + payment.getStatus());
        }

        String refundTxnId = "RFND-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        payment.setStatus(PaymentStatus.REFUNDED);

        Transaction refundTxn = new Transaction();
        refundTxn.setPayment(payment);
        refundTxn.setTransactionId(refundTxnId);
        refundTxn.setTransactionType("REFUND");
        refundTxn.setAmount(payment.getAmount());
        refundTxn.setStatus(PaymentStatus.REFUNDED);
        refundTxn.setGatewayResponse("SANDBOX_REFUND_COMPLETED");

        payment.getTransactions().add(refundTxn);
        return toPaymentResponse(paymentRepository.save(payment));
    }

    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found: " + id));
        return toPaymentResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByOrderId(Long orderId) {
        return paymentRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    public List<PaymentResponse> getPaymentsByCustomerId(Long customerId) {
        return paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(this::toPaymentResponse)
                .toList();
    }

    private OrderSummaryDto fetchAndValidateOrder(PaymentRequest request) {
        OrderSummaryDto order;
        try {
            order = orderClient.getOrderById(request.getOrderId());
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found with id: " + request.getOrderId());
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to verify order with Order Service: " + ex.getMessage());
        }

        if (order == null || order.getTotalAmount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order details returned");
        }
        if ("CANCELLED".equals(order.getStatus()) || "REJECTED".equals(order.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot pay for an order in status: " + order.getStatus());
        }
        if (order.getCustomerId() != null && !order.getCustomerId().equals(request.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Customer ID does not match order owner");
        }
        BigDecimal expected = order.getTotalAmount();
        if (request.getAmount().compareTo(expected) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment amount mismatch. Expected " + expected + " but received " + request.getAmount());
        }
        return order;
    }

    private String resolveIdempotencyKey(PaymentRequest request, String headerKey) {
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            return request.getIdempotencyKey().trim();
        }
        if (headerKey != null && !headerKey.isBlank()) {
            return headerKey.trim();
        }
        return "AUTO-" + request.getOrderId() + "-" + UUID.randomUUID();
    }

    private String evaluateSandboxFailure(PaymentRequest request) {
        if (request.isSimulateFailure()) {
            return "Simulated sandbox payment decline requested";
        }
        if (request.getPaymentMethod() == PaymentMethod.UPI) {
            if (request.getUpiId() == null || request.getUpiId().isBlank() || !request.getUpiId().contains("@")) {
                return "Invalid UPI handle format";
            }
            if (request.getUpiId().toLowerCase().endsWith("@fail")) {
                return "UPI transaction declined by sandbox bank";
            }
        }
        if (request.getPaymentMethod() == PaymentMethod.CREDIT_CARD
                || request.getPaymentMethod() == PaymentMethod.DEBIT_CARD) {
            if (request.getCardLast4() == null || !request.getCardLast4().matches("^[0-9]{4}$")) {
                return "Valid last 4 digits of card are required for sandbox card payment";
            }
            if ("0000".equals(request.getCardLast4())) {
                return "Card declined by sandbox issuer (test suffix 0000)";
            }
        }
        return null;
    }

    private String buildSafePaymentSummary(PaymentRequest request) {
        return switch (request.getPaymentMethod()) {
            case UPI -> "UPI (" + maskUpi(request.getUpiId()) + ")";
            case CREDIT_CARD -> "Credit Card ending in " + (request.getCardLast4() != null ? request.getCardLast4() : "****");
            case DEBIT_CARD -> "Debit Card ending in " + (request.getCardLast4() != null ? request.getCardLast4() : "****");
            case CASH_ON_DELIVERY -> "Cash on Delivery";
        };
    }

    private String maskUpi(String upiId) {
        if (upiId == null || !upiId.contains("@")) {
            return "invalid";
        }
        int at = upiId.indexOf('@');
        String prefix = upiId.substring(0, at);
        String visible = prefix.length() <= 2 ? prefix : prefix.substring(0, 2) + "***";
        return visible + upiId.substring(at);
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        PaymentResponse dto = new PaymentResponse();
        dto.setId(payment.getId());
        dto.setOrderId(payment.getOrderId());
        dto.setCustomerId(payment.getCustomerId());
        dto.setAmount(payment.getAmount());
        dto.setCurrency(payment.getCurrency());
        dto.setPaymentMethod(payment.getPaymentMethod());
        dto.setStatus(payment.getStatus());
        dto.setTransactionId(payment.getTransactionId());
        dto.setIdempotencyKey(payment.getIdempotencyKey());
        dto.setPaymentDetailsSummary(payment.getPaymentDetailsSummary());
        dto.setFailureReason(payment.getFailureReason());
        dto.setGatewayMode(payment.getGatewayMode());
        dto.setDuplicatePrevented(false);
        dto.setCreatedAt(payment.getCreatedAt());
        List<TransactionDto> txns = payment.getTransactions().stream().map(t -> {
            TransactionDto td = new TransactionDto();
            td.setId(t.getId());
            td.setTransactionId(t.getTransactionId());
            td.setTransactionType(t.getTransactionType());
            td.setAmount(t.getAmount());
            td.setStatus(t.getStatus());
            td.setGatewayResponse(t.getGatewayResponse());
            td.setCreatedAt(t.getCreatedAt());
            return td;
        }).toList();
        dto.setTransactions(txns);
        return dto;
    }
}
