package com.tutor.tutor_backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Dummy payment implementation — auto-succeeds every payment.
 * Annotated @Primary so Spring picks this bean by default.
 * When Razorpay is ready: create RazorpayPaymentServiceImpl, remove @Primary here,
 * add @Primary there. Zero other code changes needed.
 */
@Service
@Primary
@Slf4j
public class DummyPaymentServiceImpl implements PaymentService {

    @Override
    public String initiatePayment(UUID bookingId, BigDecimal amount, String currency) {
        String fakePaymentId = "DUMMY_PAY_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("[DUMMY PAYMENT] Booking {} | Amount: {} {} | PaymentId: {}", bookingId, amount, currency, fakePaymentId);
        return fakePaymentId;
    }

    @Override
    public boolean verifyPayment(String paymentId) {
        log.info("[DUMMY PAYMENT] Verification always passes for paymentId: {}", paymentId);
        return true;
    }
}
