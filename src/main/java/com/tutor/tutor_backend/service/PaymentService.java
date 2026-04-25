package com.tutor.tutor_backend.service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Payment abstraction — implement with Razorpay (or any gateway) by swapping the @Primary bean.
 * The rest of the booking flow never changes.
 */
public interface PaymentService {

    /**
     * Create a payment order with the gateway.
     *
     * @param bookingId internal booking UUID
     * @param amount    amount to charge
     * @param currency  ISO 4217 currency code (e.g. "INR")
     * @return a map with keys: orderId, amount, currency, keyId
     */
    Map<String, Object> createOrder(UUID bookingId, BigDecimal amount, String currency);

    /**
     * Verify/capture a payment after the gateway redirects back.
     *
     * @param orderId   gateway order identifier
     * @param paymentId gateway payment identifier
     * @param signature gateway-generated signature
     * @return true if verified successfully
     */
    boolean verifyPayment(String orderId, String paymentId, String signature);
}
