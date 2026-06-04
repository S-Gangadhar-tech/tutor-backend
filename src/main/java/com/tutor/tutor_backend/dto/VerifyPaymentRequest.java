package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * Request sent from frontend after Razorpay checkout completes.
 * Contains the three values Razorpay returns: order ID, payment ID, and signature.
 */
@Data
public class VerifyPaymentRequest {

    // bookingId removed as razorpayOrderId is globally unique and sufficient for lookup

    @NotBlank(message = "Razorpay order ID is required")
    private String razorpayOrderId;

    @NotBlank(message = "Razorpay payment ID is required")
    private String razorpayPaymentId;

    @NotBlank(message = "Razorpay signature is required")
    private String razorpaySignature;
}
