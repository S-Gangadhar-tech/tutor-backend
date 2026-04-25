package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.*;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.BookingSystemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final BookingSystemService bookingSystemService;

    /**
     * STEP 1: Student selects slot + package → create Razorpay order.
     * Returns the order details needed to open the Razorpay checkout popup.
     */
    @PostMapping("/create-order")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createOrder(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody BookSlotRequest request) {

        log.info("[PAYMENT] Student {} is creating order for slot {}",
                userDetails.getId(), request.getSlotId());

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.createBookingOrder(userDetails.getId(), request),
                "Order created — proceed to payment"));
    }

    /**
     * STEP 2: After Razorpay checkout completes → verify payment signature.
     * Finalizes the booking as SUCCESS or FAILED.
     */
    @PostMapping("/verify")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<SessionBookingResponse>> verifyPayment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody VerifyPaymentRequest request) {

        log.info("[PAYMENT] Student {} is verifying payment for booking {}",
                userDetails.getId(), request.getBookingId());

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.confirmBookingPayment(request),
                "Payment verified"));
    }
}
