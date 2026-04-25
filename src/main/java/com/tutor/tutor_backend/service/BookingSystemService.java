package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.*;
import com.tutor.tutor_backend.entity.*;
import com.tutor.tutor_backend.exception.ResourceNotFoundException;
import com.tutor.tutor_backend.repository.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingSystemService {

    private final UserRepository userRepository;
    private final TutorAvailabilityRepository availabilityRepository;
    private final TutorPackageRepository packageRepository;
    private final SessionSlotRepository slotRepository;
    private final SessionBookingRepository bookingRepository;
    private final PaymentService paymentService;
    private final TutorProfileRepository tutorProfileRepository;

    // ─────────────────────────────────────────────
    // AVAILABILITY
    // ─────────────────────────────────────────────

    @Transactional
    public List<AvailabilityResponse> setAvailability(UUID tutorId, List<AvailabilityRequest> requests) {
        User tutor = getTutor(tutorId);

        // 1. Replace existing availability template
        availabilityRepository.deleteByTutor(tutor);

        log.info("[SCHEDULE UPDATE] Tutor {} is saving availability. Incoming requests: {}", tutorId, requests);

        List<TutorAvailability> saved = requests.stream().map(req -> {
            TutorAvailability av = TutorAvailability.builder()
                    .tutor(tutor)
                    .dayOfWeek(req.getDayOfWeek())
                    .startTime(req.getStartTime())
                    .endTime(req.getEndTime())
                    .isActive(true)
                    .build();
            return availabilityRepository.save(av);
        }).collect(Collectors.toList());

        log.info("Tutor {} set {} availability day(s)", tutorId, saved.size());

        // 2. Smart Sync: Refresh slots for the next 14 days
        LocalDate now = LocalDate.now();
        LocalDate end = now.plusDays(14);

        // Remove only unbooked (AVAILABLE) slots in this range
        slotRepository.deleteByTutorAndStatusAndSlotDateBetween(
                tutor, SessionSlot.SlotStatus.AVAILABLE, now, end);

        // Regenerate based on new availability
        generateSlotsInternal(tutor, saved, now, end, 60);

        return saved.stream().map(this::toAvailabilityResponse).collect(Collectors.toList());
    }

    public List<AvailabilityResponse> getAvailability(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return availabilityRepository.findByTutor(tutor).stream()
                .map(this::toAvailabilityResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────
    // SLOT GENERATION
    // ─────────────────────────────────────────────

    @Transactional
    public List<TutorSlotResponse> generateSlots(UUID tutorId, SlotGenerationRequest request) {
        User tutor = getTutor(tutorId);
        List<TutorAvailability> availability = availabilityRepository.findByTutorAndIsActiveTrue(tutor);

        if (availability.isEmpty()) {
            throw new IllegalStateException("No active availability set. Please configure your weekly schedule first.");
        }

        int created = generateSlotsInternal(
                tutor,
                availability,
                request.getFromDate(),
                request.getToDate(),
                request.getSlotDurationMinutes() != null ? request.getSlotDurationMinutes() : 60);

        log.info("Manually generated {} slots for tutor {} from {} to {}", created, tutorId, request.getFromDate(),
                request.getToDate());
        return getTutorSlots(tutorId);
    }

    private int generateSlotsInternal(User tutor, List<TutorAvailability> availability, LocalDate from, LocalDate to,
            int duration) {
        if (duration <= 0)
            duration = 60; // Safety guard
        int created = 0;
        LocalDate current = from;

        while (!current.isAfter(to)) {
            LocalDate date = current;
            for (TutorAvailability av : availability) {
                if (av.getDayOfWeek() == date.getDayOfWeek()) {
                    log.info("[SLOT GEN MATCH] Found match for Date: {}! Pattern: {} to {}",
                            date, av.getStartTime(), av.getEndTime());
                    java.time.LocalTime slotStart = av.getStartTime();
                    java.time.LocalTime windowEnd = av.getEndTime();

                    while (true) {
                        java.time.LocalTime slotEnd = slotStart.plusMinutes(duration);

                        // If slot wraps around to next day or exceeds availability window, stop
                        if (slotEnd.isBefore(slotStart) || slotEnd.isAfter(windowEnd)) {
                            break;
                        }

                        // Avoid duplicate slots
                        boolean exists = slotRepository.existsByTutorAndSlotDateAndStartTime(tutor, date, slotStart);
                        if (!exists) {
                            SessionSlot slot = SessionSlot.builder()
                                    .tutor(tutor)
                                    .slotDate(date)
                                    .startTime(slotStart)
                                    .endTime(slotEnd)
                                    .status(SessionSlot.SlotStatus.AVAILABLE)
                                    .build();
                            slotRepository.save(slot);
                            created++;
                        }
                        slotStart = slotEnd;
                    }
                }
            }
            current = current.plusDays(1);
        }
        log.info("[SLOT GEN COMPLETED] Generated {} new slots for Tutor: {}", created, tutor.getEmail());
        return created;
    }

    @Transactional
    public TutorSlotResponse addManualSlot(UUID tutorId, ManualSlotRequest request) {
        User tutor = getTutor(tutorId);

        boolean exists = slotRepository.existsByTutorAndSlotDateAndStartTime(
                tutor, request.getSlotDate(), request.getStartTime());
        if (exists) {
            throw new IllegalStateException("A slot already exists at this date and time.");
        }

        SessionSlot slot = SessionSlot.builder()
                .tutor(tutor)
                .slotDate(request.getSlotDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .status(SessionSlot.SlotStatus.AVAILABLE)
                .build();

        slot = slotRepository.save(slot);
        log.info("Tutor {} added manual slot on {}", tutorId, request.getSlotDate());
        return toTutorSlotResponse(slot, null);
    }

    @Transactional
    public void deleteSlot(UUID tutorId, UUID slotId) {
        SessionSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found"));

        if (!slot.getTutor().getId().equals(tutorId)) {
            throw new IllegalStateException("Slot does not belong to this tutor");
        }
        if (slot.getStatus() == SessionSlot.SlotStatus.BOOKED) {
            throw new IllegalStateException("Cannot delete a booked slot");
        }

        slotRepository.delete(slot);
        log.info("Tutor {} deleted slot {}", tutorId, slotId);
    }

    public List<TutorSlotResponse> getTutorSlots(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return slotRepository.findByTutorOrderBySlotDateAscStartTimeAsc(tutor).stream()
                .map(slot -> {
                    SessionBooking booking = bookingRepository.findBySlot(slot).orElse(null);
                    return toTutorSlotResponse(slot, booking);
                })
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────
    // PACKAGES
    // ─────────────────────────────────────────────

    @Transactional
    public TutorPackageResponse createPackage(UUID tutorId, PackageRequest request) {
        User tutor = getTutor(tutorId);
        TutorPackage pkg = TutorPackage.builder()
                .tutor(tutor)
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .sessions(request.getSessions() != null ? request.getSessions() : 1)
                .isActive(true)
                .build();
        pkg = packageRepository.save(pkg);
        log.info("Tutor {} created package '{}'", tutorId, pkg.getName());
        return toPackageResponse(pkg);
    }

    @Transactional
    public TutorPackageResponse updatePackage(UUID tutorId, UUID packageId, PackageRequest request) {
        TutorPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));

        if (!pkg.getTutor().getId().equals(tutorId)) {
            throw new IllegalStateException("Package does not belong to this tutor");
        }

        pkg.setName(request.getName());
        pkg.setDescription(request.getDescription());
        pkg.setPrice(request.getPrice());
        if (request.getSessions() != null)
            pkg.setSessions(request.getSessions());

        return toPackageResponse(packageRepository.save(pkg));
    }

    @Transactional
    public void deletePackage(UUID tutorId, UUID packageId) {
        TutorPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));

        if (!pkg.getTutor().getId().equals(tutorId)) {
            throw new IllegalStateException("Package does not belong to this tutor");
        }
        pkg.setActive(false);
        packageRepository.save(pkg);
    }

    public List<TutorPackageResponse> getPackagesByTutor(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return packageRepository.findByTutor(tutor).stream()
                .map(this::toPackageResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────
    // STUDENT-FACING
    // ─────────────────────────────────────────────

    public List<SessionSlotResponse> getPublicAvailableSlots(UUID tutorId) {
        User tutor = getTutor(tutorId);
        List<SessionSlot> availableSlots = slotRepository.findAvailableByTutorId(
                tutorId, LocalDate.now(), SessionSlot.SlotStatus.AVAILABLE);

        log.info(
                "[STUDENT VIEW] Student is fetching slots for Tutor: {} (ID: {}). Today: {}. Found {} available slots.",
                tutor.getFirstName() + " " + (tutor.getLastName() != null ? tutor.getLastName() : ""),
                tutorId, LocalDate.now(), availableSlots.size());

        return availableSlots.stream()
                .map(slot -> SessionSlotResponse.builder()
                        .id(slot.getId())
                        .tutorId(tutor.getId())
                        .tutorName(
                                tutor.getFirstName() + (tutor.getLastName() != null ? " " + tutor.getLastName() : ""))
                        .slotDate(slot.getSlotDate())
                        .startTime(slot.getStartTime())
                        .endTime(slot.getEndTime())
                        .status(slot.getStatus().name())
                        .build())
                .collect(Collectors.toList());
    }

    public List<TutorPackageResponse> getPublicPackages(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return packageRepository.findByTutorAndIsActiveTrue(tutor).stream()
                .map(this::toPackageResponse)
                .collect(Collectors.toList());
    }

    /**
     * STEP 1: Reserve slot + create Razorpay order.
     * The slot is marked BOOKED immediately to prevent double-booking.
     * Booking stays in PENDING state until payment is verified.
     */
    @Transactional
    public CreateOrderResponse createBookingOrder(UUID studentId, BookSlotRequest request) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        SessionSlot slot = slotRepository.findById(request.getSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Slot not found"));

        if (slot.getStatus() != SessionSlot.SlotStatus.AVAILABLE) {
            throw new IllegalStateException("This slot is no longer available");
        }

        TutorPackage pkg = null;
        if (request.getPackageId() != null) {
            pkg = packageRepository.findById(request.getPackageId())
                    .orElseThrow(() -> new ResourceNotFoundException("Package not found"));
        }

        // Mark slot as booked immediately to prevent double-booking
        slot.setStatus(SessionSlot.SlotStatus.BOOKED);
        slotRepository.save(slot);

        // Determine session price:
        //   - If a package is selected → use package price
        //   - Otherwise → use the tutor's hourly rate as the base per-session price
        BigDecimal sessionPrice;
        if (pkg != null) {
            sessionPrice = pkg.getPrice();
        } else {
            TutorProfile tutorProfile = tutorProfileRepository.findByUserId(slot.getTutor().getId())
                    .orElse(null);
            Double hourlyRate = tutorProfile != null ? tutorProfile.getHourlyRate() : null;
            sessionPrice = (hourlyRate != null && hourlyRate > 0)
                    ? BigDecimal.valueOf(hourlyRate)
                    : BigDecimal.ONE; // fallback minimum ₹1
        }

        // Create booking record in PENDING state
        SessionBooking booking = SessionBooking.builder()
                .slot(slot)
                .student(student)
                .pkg(pkg)
                .paymentStatus(SessionBooking.PaymentStatus.PENDING)
                .amountPaid(sessionPrice)
                .build();
        booking = bookingRepository.save(booking);

        // Create Razorpay order
        BigDecimal amount = booking.getAmountPaid();

        java.util.Map<String, Object> orderData = paymentService.createOrder(
                booking.getId(), amount, "INR");

        // Store the Razorpay order ID on the booking
        String razorpayOrderId = (String) orderData.get("orderId");
        booking.setRazorpayOrderId(razorpayOrderId);
        bookingRepository.save(booking);

        log.info("Student {} created order {} for slot {} — awaiting payment",
                studentId, razorpayOrderId, slot.getId());

        return CreateOrderResponse.builder()
                .bookingId(booking.getId())
                .razorpayOrderId(razorpayOrderId)
                .amount((int) orderData.get("amount"))
                .currency((String) orderData.get("currency"))
                .keyId((String) orderData.get("keyId"))
                .build();
    }

    /**
     * STEP 2: Verify Razorpay payment signature and finalize the booking.
     */
    @Transactional
    public SessionBookingResponse confirmBookingPayment(VerifyPaymentRequest request) {
        SessionBooking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getPaymentStatus() != SessionBooking.PaymentStatus.PENDING) {
            throw new IllegalStateException("This booking has already been processed");
        }

        boolean verified = paymentService.verifyPayment(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature());

        booking.setPaymentId(request.getRazorpayPaymentId());
        booking.setRazorpaySignature(request.getRazorpaySignature());

        if (verified) {
            booking.setPaymentStatus(SessionBooking.PaymentStatus.SUCCESS);
            log.info("Payment verified for booking {} — payment ID: {}",
                    booking.getId(), request.getRazorpayPaymentId());
        } else {
            booking.setPaymentStatus(SessionBooking.PaymentStatus.FAILED);
            // Release the slot back to available
            SessionSlot slot = booking.getSlot();
            slot.setStatus(SessionSlot.SlotStatus.AVAILABLE);
            slotRepository.save(slot);
            log.warn("Payment verification FAILED for booking {} — slot released",
                    booking.getId());
        }

        booking = bookingRepository.save(booking);
        return toBookingResponse(booking);
    }

    public List<SessionBookingResponse> getStudentBookings(UUID studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return bookingRepository.findByStudentOrderByCreatedAtDesc(student).stream()
                .map(this::toBookingResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────
    // MAPPERS
    // ─────────────────────────────────────────────

    private AvailabilityResponse toAvailabilityResponse(TutorAvailability av) {
        return AvailabilityResponse.builder()
                .id(av.getId())
                .dayOfWeek(av.getDayOfWeek())
                .startTime(av.getStartTime())
                .endTime(av.getEndTime())
                .isActive(av.isActive())
                .build();
    }

    private TutorSlotResponse toTutorSlotResponse(SessionSlot slot, SessionBooking booking) {
        TutorSlotResponse.TutorSlotResponseBuilder builder = TutorSlotResponse.builder()
                .id(slot.getId())
                .slotDate(slot.getSlotDate())
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .status(slot.getStatus().name());

        if (booking != null) {
            User student = booking.getStudent();
            builder.bookingId(booking.getId())
                    .bookedByStudentName(student.getFirstName() +
                            (student.getLastName() != null ? " " + student.getLastName() : ""))
                    .bookedByStudentEmail(student.getEmail())
                    .paymentStatus(booking.getPaymentStatus().name())
                    .amountPaid(booking.getAmountPaid() != null ? booking.getAmountPaid().toPlainString() : null);

            if (booking.getPkg() != null) {
                builder.packageName(booking.getPkg().getName())
                        .packageSessions(booking.getPkg().getSessions());
            }
        }

        return builder.build();
    }

    private TutorPackageResponse toPackageResponse(TutorPackage pkg) {
        return TutorPackageResponse.builder()
                .id(pkg.getId())
                .name(pkg.getName())
                .description(pkg.getDescription())
                .price(pkg.getPrice())
                .sessions(pkg.getSessions())
                .isActive(pkg.isActive())
                .build();
    }

    private SessionBookingResponse toBookingResponse(SessionBooking booking) {
        SessionSlot slot = booking.getSlot();
        User tutor = slot.getTutor();

        SessionBookingResponse.SessionBookingResponseBuilder builder = SessionBookingResponse.builder()
                .bookingId(booking.getId())
                .slotId(slot.getId())
                .slotDate(slot.getSlotDate())
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .tutorId(tutor.getId())
                .tutorName(tutor.getFirstName() + (tutor.getLastName() != null ? " " + tutor.getLastName() : ""))
                .paymentStatus(booking.getPaymentStatus().name())
                .paymentId(booking.getPaymentId())
                .amountPaid(booking.getAmountPaid())
                .createdAt(booking.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        if (booking.getPkg() != null) {
            builder.packageId(booking.getPkg().getId())
                    .packageName(booking.getPkg().getName())
                    .packageSessions(booking.getPkg().getSessions());
        }

        return builder.build();
    }

    private User getTutor(UUID tutorId) {
        return userRepository.findById(tutorId)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));
    }
}
