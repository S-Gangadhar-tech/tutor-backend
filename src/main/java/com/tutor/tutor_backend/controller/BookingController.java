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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/booking")
@RequiredArgsConstructor
@Slf4j
public class BookingController {

        private final BookingSystemService bookingSystemService;

        // ── TUTOR: Availability ──────────────────────────────────────

        @GetMapping("/tutor/availability")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> getAvailability(
                        @AuthenticationPrincipal CustomUserDetails userDetails) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getAvailability(userDetails.getId()),
                                "Availability retrieved"));
        }

        @PutMapping("/tutor/availability")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> setAvailability(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @Valid @RequestBody List<AvailabilityRequest> requests) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.setAvailability(userDetails.getId(), requests),
                                "Availability updated"));
        }

        // ── TUTOR: Slot Management ────────────────────────────────────

        @GetMapping("/tutor/slots")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<List<TutorSlotResponse>>> getTutorSlots(
                        @AuthenticationPrincipal CustomUserDetails userDetails) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getTutorSlots(userDetails.getId()),
                                "Slots retrieved"));
        }

        @PostMapping("/tutor/slots/generate")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<List<TutorSlotResponse>>> generateSlots(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @Valid @RequestBody SlotGenerationRequest request) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.generateSlots(userDetails.getId(), request),
                                "Slots generated successfully"));
        }

        @PostMapping("/tutor/slots/manual")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<TutorSlotResponse>> addManualSlot(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @Valid @RequestBody ManualSlotRequest request) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.addManualSlot(userDetails.getId(), request),
                                "Slot added successfully"));
        }

        @DeleteMapping("/tutor/slots/{slotId}")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<String>> deleteSlot(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @PathVariable UUID slotId) {

                bookingSystemService.deleteSlot(userDetails.getId(), slotId);
                return ResponseEntity.ok(ApiResponse.success("Slot deleted successfully"));
        }

        // ── TUTOR: Package Management ─────────────────────────────────

        @GetMapping("/tutor/packages")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<List<TutorPackageResponse>>> getTutorPackages(
                        @AuthenticationPrincipal CustomUserDetails userDetails) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getPackagesByTutor(userDetails.getId()),
                                "Packages retrieved"));
        }

        @PostMapping("/tutor/packages")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<TutorPackageResponse>> createPackage(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @Valid @RequestBody PackageRequest request) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.createPackage(userDetails.getId(), request),
                                "Package created"));
        }

        @PutMapping("/tutor/packages/{packageId}")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<TutorPackageResponse>> updatePackage(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @PathVariable UUID packageId,
                        @Valid @RequestBody PackageRequest request) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.updatePackage(userDetails.getId(), packageId, request),
                                "Package updated"));
        }

        @DeleteMapping("/tutor/packages/{packageId}")
        @PreAuthorize("hasRole('TEACHER')")
        public ResponseEntity<ApiResponse<String>> deletePackage(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @PathVariable UUID packageId) {

                bookingSystemService.deletePackage(userDetails.getId(), packageId);
                return ResponseEntity.ok(ApiResponse.success("Package deleted"));
        }

        // ── STUDENT: Browse & Book ────────────────────────────────────

        @GetMapping("/student/tutors/{tutorId}/slots")
        public ResponseEntity<ApiResponse<List<SessionSlotResponse>>> getAvailableSlots(
                        @PathVariable UUID tutorId) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getPublicAvailableSlots(tutorId),
                                "Available slots retrieved"));
        }

        @GetMapping("/student/tutors/{tutorId}/packages")
        @PreAuthorize("hasRole('STUDENT')")
        public ResponseEntity<ApiResponse<List<TutorPackageResponse>>> getPublicPackages(
                        @PathVariable UUID tutorId) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getPublicPackages(tutorId),
                                "Packages retrieved"));
        }

        /**
         * @deprecated Use POST /api/v1/payment/create-order + POST /api/v1/payment/verify instead.
         * This endpoint is kept for backward compatibility but now redirects to the new payment flow.
         */
        @PostMapping("/student/book")
        @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
        public ResponseEntity<ApiResponse<CreateOrderResponse>> bookSlot(
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        @Valid @RequestBody BookSlotRequest request) {

                log.info("[BOOKING] Student {} — redirecting to payment flow for slot {}",
                                userDetails.getId(), request.getSlotId());

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.createBookingOrder(userDetails.getId(), request),
                                "Order created — proceed to payment"));
        }

        @GetMapping("/student/bookings")
        @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
        public ResponseEntity<ApiResponse<List<SessionBookingResponse>>> getStudentBookings(
                        @AuthenticationPrincipal CustomUserDetails userDetails) {

                return ResponseEntity.ok(ApiResponse.success(
                                bookingSystemService.getStudentBookings(userDetails.getId()),
                                "Bookings retrieved"));
        }
}
