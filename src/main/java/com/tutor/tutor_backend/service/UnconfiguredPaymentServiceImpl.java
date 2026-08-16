package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.exception.PaymentUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * The fallback when no payment gateway is configured.
 *
 * <p>It deliberately does <em>not</em> simulate a successful payment. An earlier
 * version auto-approved everything, which meant any environment missing its
 * credentials silently handed out paid contracts for free, and made earnings and
 * revenue figures fiction. Instead, every operation refuses, and the UI reports
 * that payments are unavailable.
 *
 * <p>To enable payments set {@code PAYMENT_PROVIDER=razorpay} together with
 * {@code RAZORPAY_KEY_ID} / {@code RAZORPAY_KEY_SECRET} — {@code rzp_test_…} for
 * the full checkout flow without charging anyone, {@code rzp_live_…} for real
 * money. Nothing else changes between the two.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "none", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class UnconfiguredPaymentServiceImpl implements PaymentService {

    private static final String UNAVAILABLE_MESSAGE =
            "Online payments aren't available right now. Please contact support to arrange your booking.";

    private final Environment environment;

    @PostConstruct
    void warnLoudly() {
        if (environment.matchesProfiles("prod", "production")) {
            throw new IllegalStateException(
                    "Refusing to start: no payment gateway is configured under a production profile. "
                            + "Set PAYMENT_PROVIDER=razorpay along with RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }
        log.warn("╔═══════════════════════════════════════════════════════════════════════╗");
        log.warn("║  No payment gateway configured — booking checkout is DISABLED.        ║");
        log.warn("║  Students will see 'payments unavailable' instead of a checkout.      ║");
        log.warn("║  Enable with PAYMENT_PROVIDER=razorpay + RAZORPAY_KEY_ID/SECRET.      ║");
        log.warn("║  Test keys (rzp_test_…) give the full flow without charging anyone.   ║");
        log.warn("╚═══════════════════════════════════════════════════════════════════════╝");
    }

    @Override
    public String getProviderName() {
        return "none";
    }

    @Override
    public Map<String, Object> createOrder(UUID bookingId, BigDecimal amount, String currency) {
        log.warn("[PAYMENTS DISABLED] Refused order for booking {} ({} {})", bookingId, amount, currency);
        throw new PaymentUnavailableException(UNAVAILABLE_MESSAGE);
    }

    @Override
    public boolean verifyPayment(String orderId, String paymentId, String signature) {
        // Never approve. Without a gateway there is no signature worth trusting,
        // so no contract can be activated by forging one.
        log.warn("[PAYMENTS DISABLED] Refused verification for order {}", orderId);
        return false;
    }
}
