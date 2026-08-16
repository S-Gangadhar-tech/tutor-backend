package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

/**
 * Response returned after creating a Razorpay order.
 * Frontend uses these values to open the Razorpay checkout popup.
 */
@Data
@Builder
public class CreateOrderResponse {
    private UUID bookingId;
    private String razorpayOrderId;
    private int amount;         // Amount in paise
    private String currency;
    private String keyId;       // Razorpay public key
    private String provider;    // "razorpay" → open the hosted checkout; "dummy" → simulate
}
