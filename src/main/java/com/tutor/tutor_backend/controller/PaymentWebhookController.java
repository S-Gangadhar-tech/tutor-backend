package com.tutor.tutor_backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tutor.tutor_backend.service.BookingSystemService;
import com.tutor.tutor_backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Receives payment notifications straight from the gateway.
 *
 * <p>Why this exists: the browser callback that activates a contract is
 * best-effort. If a student is charged and then closes the tab, loses signal, or
 * the request times out, we would keep their money while the contract stayed in
 * PENDING_PAYMENT. The gateway retries this endpoint until it gets a 2xx, so it
 * is the authoritative activation path; the browser callback is just the fast one.
 *
 * <p>Unauthenticated by necessity — the gateway has no session. Trust comes from
 * the HMAC signature over the raw body, so an unsigned or mis-signed request is
 * rejected before anything is read.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookController {

    private final PaymentService paymentService;
    private final BookingSystemService bookingSystemService;
    private final ObjectMapper objectMapper;

    @PostMapping("/razorpay")
    public ResponseEntity<String> handleRazorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {

        if (signature == null || signature.isBlank()) {
            log.warn("[WEBHOOK] Rejected unsigned request");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Missing signature");
        }

        // Verify against the raw body before parsing — re-serialized JSON would
        // not match the bytes the gateway signed.
        if (!paymentService.verifyWebhookSignature(payload, signature)) {
            log.warn("[WEBHOOK] Rejected request with an invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid signature");
        }

        try {
            JsonNode root = objectMapper.readTree(payload);
            String event = root.path("event").asText();

            // Both events carry the captured payment, which is all we need.
            if (!"order.paid".equals(event) && !"payment.captured".equals(event)) {
                log.debug("[WEBHOOK] Ignoring unhandled event: {}", event);
                return ResponseEntity.ok("Ignored");
            }

            JsonNode payment = root.path("payload").path("payment").path("entity");
            String orderId = payment.path("order_id").asText(null);
            String paymentId = payment.path("id").asText(null);
            Integer amountPaid = payment.hasNonNull("amount") ? payment.get("amount").asInt() : null;

            if (orderId == null || paymentId == null) {
                log.warn("[WEBHOOK] Event {} had no order/payment id — ignoring", event);
                return ResponseEntity.ok("Ignored");
            }

            bookingSystemService.activateFromWebhook(orderId, paymentId, amountPaid);

            // Always 200 once the signature checks out: the payment is real, and a
            // non-2xx would make the gateway retry an event we cannot act on.
            return ResponseEntity.ok("OK");

        } catch (Exception e) {
            // A 5xx asks the gateway to redeliver, which is what we want for a
            // transient database failure.
            log.error("[WEBHOOK] Failed to process payload: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Processing failed");
        }
    }
}
