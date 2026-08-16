package com.tutor.tutor_backend.exception;

/**
 * Thrown when a payment is attempted but no gateway is configured on this
 * deployment. Distinct from a payment *failure*: nothing was attempted, and the
 * caller should be told the feature is unavailable rather than declined.
 */
public class PaymentUnavailableException extends RuntimeException {
    public PaymentUnavailableException(String message) {
        super(message);
    }
}
