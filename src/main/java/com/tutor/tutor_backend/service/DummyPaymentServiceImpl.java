package com.tutor.tutor_backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * Dummy payment implementation — auto-succeeds every payment.
 * Now set as conditional since Razorpay is not yet fully integrated.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "dummy", matchIfMissing = true)
@Slf4j
public class DummyPaymentServiceImpl implements PaymentService {

    @Override
    public Map<String, Object> createOrder(UUID bookingId, BigDecimal amount, String currency) {
        String fakeOrderId = "DUMMY_ORDER_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("[DUMMY PAYMENT] Booking {} | Amount: {} {} | OrderId: {}", bookingId, amount, currency, fakeOrderId);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", fakeOrderId);
        response.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValue());
        response.put("currency", currency);
        response.put("keyId", "dummy_key");
        return response;
    }

    @Override
    public boolean verifyPayment(String orderId, String paymentId, String signature) {
        log.info("[DUMMY PAYMENT] Verification always passes for orderId: {}", orderId);
        return true;
    }
}
