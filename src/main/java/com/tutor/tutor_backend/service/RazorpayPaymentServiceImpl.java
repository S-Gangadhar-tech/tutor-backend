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

    private RazorpayClient razorpayClient;

    @PostConstruct
    public void init() throws RazorpayException {
        this.razorpayClient = new RazorpayClient(keyId, keySecret);
        log.info("✅ Razorpay client initialized with key: {}", keyId);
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
