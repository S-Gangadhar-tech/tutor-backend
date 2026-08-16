package com.tutor.tutor_backend.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Razorpay payment implementation.
 */
@Service
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "razorpay")
@Slf4j
public class RazorpayPaymentServiceImpl implements PaymentService {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    /** Set in the Razorpay dashboard when creating the webhook — NOT the API key secret. */
    @Value("${razorpay.webhook.secret:}")
    private String webhookSecret;

    private RazorpayClient razorpayClient;

    @PostConstruct
    public void init() throws RazorpayException {
        // RazorpayClient accepts blank credentials without complaint, so an
        // unconfigured deployment would boot cleanly and then fail with a 401 in
        // front of the first paying customer. Refuse to start instead.
        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            throw new IllegalStateException(
                    "PAYMENT_PROVIDER is 'razorpay' but RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET are not set. "
                            + "Set both (rzp_test_… for testing, rzp_live_… for real payments), "
                            + "or unset PAYMENT_PROVIDER to fall back to simulated payments.");
        }

        this.razorpayClient = new RazorpayClient(keyId, keySecret);

        boolean liveMode = keyId.startsWith("rzp_live_");
        log.info("✅ Razorpay initialised in {} MODE (key: {})",
                liveMode ? "LIVE" : "TEST", maskKey(keyId));

        if (liveMode) {
            log.warn("⚠️  LIVE payment mode — real money will be charged.");
        }

        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("⚠️  RAZORPAY_WEBHOOK_SECRET is not set. Contracts will activate only from the "
                    + "browser callback, so a student who is charged and then loses their connection "
                    + "will be left with an unactivated contract. Configure the webhook before going live.");
        }
    }

    /** Key ids are semi-public, but there is no reason to print one in full. */
    private String maskKey(String key) {
        return key.length() <= 12 ? "****" : key.substring(0, 12) + "****";
    }

    @Override
    public String getProviderName() {
        return "razorpay";
    }

    @Override
    public Map<String, Object> createOrder(UUID bookingId, BigDecimal amount, String currency) {
        try {
            // Razorpay requires minimum ₹1 (100 paise)
            if (amount.compareTo(BigDecimal.ONE) < 0) {
                amount = BigDecimal.ONE;
            }
            // Razorpay expects amount in paise (smallest currency unit)
            int amountInPaise = amount.multiply(BigDecimal.valueOf(100)).intValue();

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", currency);
            orderRequest.put("receipt", "bk_" + bookingId.toString().replace("-", "").substring(0, 20));
            orderRequest.put("payment_capture", 1); // auto-capture on payment

            Order order = razorpayClient.orders.create(orderRequest);

            Map<String, Object> response = new HashMap<>();
            response.put("orderId", order.get("id"));
            response.put("amount", amountInPaise);
            response.put("currency", currency);
            response.put("keyId", keyId);

            log.info("[RAZORPAY] Created order {} for booking {}, amount: {} {}",
                    order.get("id"), bookingId, amount, currency);

            return response;
        } catch (RazorpayException e) {
            log.error("[RAZORPAY] Failed to create order for booking {}: {}", bookingId, e.getMessage());
            throw new RuntimeException("Failed to create Razorpay order: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.error("[RAZORPAY] Webhook received but RAZORPAY_WEBHOOK_SECRET is not set — rejecting");
            return false;
        }
        try {
            return Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (RazorpayException e) {
            log.error("[RAZORPAY] Webhook signature verification failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public boolean verifyPayment(String orderId, String paymentId, String signature) {
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", orderId);
            attributes.put("razorpay_payment_id", paymentId);
            attributes.put("razorpay_signature", signature);

            boolean isValid = Utils.verifyPaymentSignature(attributes, keySecret);

            log.info("[RAZORPAY] Payment verification for order {}: {}",
                    orderId, isValid ? "SUCCESS" : "FAILED");

            return isValid;
        } catch (RazorpayException e) {
            log.error("[RAZORPAY] Signature verification failed: {}", e.getMessage());
            return false;
        }
    }
}
