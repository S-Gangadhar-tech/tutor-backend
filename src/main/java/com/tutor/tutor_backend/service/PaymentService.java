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
     * Identifies the active gateway so the frontend knows how to collect payment.
     * "razorpay" → open the real hosted checkout.
     * "dummy"    → no gateway is configured; the client simulates a successful capture.
     *
     * Swapping providers is a deployment concern, never a code change: set
     * PAYMENT_PROVIDER=razorpay plus RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET.
     */
    String getProviderName();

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

    /**
     * Verifies an inbound webhook really came from the gateway.
     *
     * <p>Defaults to rejecting, so a provider without webhook support can never
     * have unauthenticated callbacks activate a contract.
     *
     * @param payload   the raw request body, exactly as received — re-serializing
     *                  it would change the bytes and break the signature
     * @param signature the signature header sent by the gateway
     */
    default boolean verifyWebhookSignature(String payload, String signature) {
        return false;
    }
}
