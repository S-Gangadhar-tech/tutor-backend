package com.tutor.tutor_backend.service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Payment abstraction — implement with Razorpay (or any gateway) by swapping the @Primary bean.
 * The rest of the booking flow never changes.
 */
public interface PaymentService {

    /**
     * Initiate a payment for a booking.
     *
     * @param bookingId internal booking UUID
     * @param amount    amount to charge
     * @param currency  ISO 4217 currency code (e.g. "INR")
     * @return a gateway-supplied payment/order ID to store on the booking
     */
    String initiatePayment(UUID bookingId, BigDecimal amount, String currency);

    /**
     * Verify/capture a payment after the gateway redirects back.
     * For the dummy impl this always returns true.
     *
     * @param paymentId gateway payment identifier
     * @return true if verified successfully
     */
    boolean verifyPayment(String paymentId);
}
