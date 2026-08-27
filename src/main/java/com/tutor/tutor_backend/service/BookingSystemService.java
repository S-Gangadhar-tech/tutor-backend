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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class BookingSystemService {

    private final UserRepository userRepository;
    private final TutorAvailabilityRepository availabilityRepository;
    private final MonthlyContractRepository contractRepository;
    private final ContractScheduleRepository scheduleRepository;
    private final PaymentService paymentService;
    private final TutorProfileRepository tutorProfileRepository;
    private final AdminSettingsService adminSettingsService;

    // ─────────────────────────────────────────────
    // TUTOR AVAILABILITY (Base Templates)
    // ─────────────────────────────────────────────

    @Transactional
    public List<AvailabilityResponse> setAvailability(UUID tutorId, List<AvailabilityRequest> requests) {
        User tutor = getTutor(tutorId);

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

        return saved.stream().map(this::toAvailabilityResponse).collect(Collectors.toList());
    }

    public List<AvailabilityResponse> getAvailability(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return availabilityRepository.findByTutor(tutor).stream()
                .map(this::toAvailabilityResponse)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────
    // AVAILABILITY ENGINE (Student Facing)
    // ─────────────────────────────────────────────

    /**
     * Calculates the actual available recurring slots for a tutor.
     * Base Availability MINUS Active Contracts.
     */
    public List<WeeklyAvailabilityResponse> getStudentAvailableSchedules(UUID tutorId) {
        User tutor = getTutor(tutorId);
        
        // 1. Get base availability template
        List<TutorAvailability> baseAvailability = availabilityRepository.findByTutorAndIsActiveTrue(tutor);
        
        // 2. Get active contracts for this tutor
        List<MonthlyContract> activeContracts = contractRepository.findByTutorAndStatus(tutor, MonthlyContract.ContractStatus.ACTIVE);
        
        List<WeeklyAvailabilityResponse> result = new ArrayList<>();
        
        // 3. For every hour block in base availability, check for collisions
        for (TutorAvailability av : baseAvailability) {
            java.time.LocalTime current = av.getStartTime();
            
            while (current.isBefore(av.getEndTime())) {
                java.time.LocalTime next = current.plusHours(1);
                
                boolean isTaken = false;
                for (MonthlyContract contract : activeContracts) {
                    for (ContractSchedule sch : contract.getSchedules()) {
                        if (sch.getDayOfWeek() == av.getDayOfWeek() && 
                            sch.getStartTime().equals(current)) {
                            isTaken = true;
                            break;
                        }
                    }
                    if (isTaken) break;
                }
                
                result.add(WeeklyAvailabilityResponse.builder()
                        .dayOfWeek(av.getDayOfWeek())
                        .startTime(current)
                        .endTime(next)
                        .isAvailable(!isTaken)
                        .build());
                        
                current = next;
            }
        }
        return result;
    }

    // ─────────────────────────────────────────────
    // MONTHLY CONTRACT CREATION (Booking)
    // ─────────────────────────────────────────────

    @Transactional
    public CreateOrderResponse createMonthlyContractOrder(UUID studentId, MonthlyContractRequest request) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        User tutor = getTutor(request.getTutorId());

        if (request.getStartDate() == null || request.getTimeSlot() == null || request.getHoursPerDay() == null) {
            throw new IllegalArgumentException("Start date, time slot, and hours per day are required.");
        }

        // Determine total class days required based on duration
        int requiredClassDays = 30; // default MONTH
        if ("WEEK".equalsIgnoreCase(request.getDurationType())) requiredClassDays = 7;
        else if ("TWO_WEEKS".equalsIgnoreCase(request.getDurationType())) requiredClassDays = 14;
        else if ("CUSTOM".equalsIgnoreCase(request.getDurationType())) requiredClassDays = 30; // Assuming 30 for custom max

        List<LocalDate> expectedHolidays = request.getExpectedHolidays() != null ? request.getExpectedHolidays() : new ArrayList<>();

        // Calculate end date by skipping holidays
        LocalDate currentDate = request.getStartDate();
        int daysCount = 0;
        while (daysCount < requiredClassDays) {
            if (!expectedHolidays.contains(currentDate)) {
                daysCount++;
            }
            if (daysCount < requiredClassDays) {
                currentDate = currentDate.plusDays(1);
            }
        }
        LocalDate endDate = currentDate;

        // Calculate Pricing
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutor.getId()).orElse(null);
        BigDecimal hourlyRate = tutorProfile != null && tutorProfile.getHourlyRate() != null 
                ? BigDecimal.valueOf(tutorProfile.getHourlyRate()) 
                : BigDecimal.valueOf(500);
                
        BigDecimal totalFee = hourlyRate.multiply(BigDecimal.valueOf((long) requiredClassDays * request.getHoursPerDay()));

        String holidaysStr = expectedHolidays.stream()
                .map(LocalDate::toString)
                .collect(Collectors.joining(","));

        MonthlyContract contract = MonthlyContract.builder()
                .tutor(tutor)
                .student(student)
                .subject(request.getDurationType() + " Tuition")
                .monthlyFee(totalFee)
                .durationType(request.getDurationType())
                .expectedHolidays(holidaysStr)
                .status(MonthlyContract.ContractStatus.PENDING_PAYMENT)
                .startDate(request.getStartDate())
                .endDate(endDate)
                .build();

        // Create schedule entries for all 7 days of the week, so it covers any day in the range
        java.time.LocalTime endTime = request.getTimeSlot().plusHours(request.getHoursPerDay());
        for (java.time.DayOfWeek day : java.time.DayOfWeek.values()) {
            ContractSchedule sch = ContractSchedule.builder()
                    .dayOfWeek(day)
                    .startTime(request.getTimeSlot())
                    .endTime(endTime)
                    .build();
            contract.addSchedule(sch);
        }

        contract = contractRepository.save(contract);

        Map<String, Object> orderDetails = paymentService.createOrder(contract.getId(), totalFee, "INR");
        contract.setRazorpayOrderId((String) orderDetails.get("orderId"));
        contractRepository.save(contract);

        return CreateOrderResponse.builder()
                .bookingId(contract.getId())
                .razorpayOrderId((String) orderDetails.get("orderId"))
                .amount(((Integer) orderDetails.get("amount")))
                .currency("INR")
                .keyId((String) orderDetails.get("keyId"))
                .provider(paymentService.getProviderName())
                .build();
    }

    /** Which gateway the client should use to collect payment. */
    public String getPaymentProvider() {
        return paymentService.getProviderName();
    }

    /**
     * Re-opens payment for a contract the student created but never paid for.
     * A fresh gateway order is issued because the original may have expired.
     */
    @Transactional
    public CreateOrderResponse retryPayment(UUID studentId, UUID contractId) {
        MonthlyContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found"));

        if (!contract.getStudent().getId().equals(studentId)) {
            throw new IllegalStateException("You are not authorized to pay for this contract");
        }
        if (contract.getStatus() != MonthlyContract.ContractStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("This contract is not awaiting payment");
        }

        Map<String, Object> orderDetails = paymentService.createOrder(
                contract.getId(), contract.getMonthlyFee(), "INR");
        contract.setRazorpayOrderId((String) orderDetails.get("orderId"));
        contractRepository.save(contract);

        return CreateOrderResponse.builder()
                .bookingId(contract.getId())
                .razorpayOrderId((String) orderDetails.get("orderId"))
                .amount(((Integer) orderDetails.get("amount")))
                .currency("INR")
                .keyId((String) orderDetails.get("keyId"))
                .provider(paymentService.getProviderName())
                .build();
    }

    // ─────────────────────────────────────────────
    // PAYMENT VERIFICATION
    // ─────────────────────────────────────────────

    @Transactional
    public MonthlyContractResponse verifyPayment(VerifyPaymentRequest request) {
        MonthlyContract contract = contractRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Contract order not found"));

        boolean isValid = paymentService.verifyPayment(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature());

        if (isValid) {
            contract.setStatus(MonthlyContract.ContractStatus.ACTIVE);
            contract.setPaymentId(request.getRazorpayPaymentId());
            contract.setRazorpaySignature(request.getRazorpaySignature());
            contractRepository.save(contract);
            log.info("[PAYMENT VERIFIED] Contract {} activated for Student {}", contract.getId(), contract.getStudent().getEmail());
        } else {
            contract.setStatus(MonthlyContract.ContractStatus.CANCELLED);
            contractRepository.save(contract);
            throw new IllegalStateException("Payment verification failed");
        }

        return toContractResponse(contract);
    }

    /**
     * Activates a contract from a verified gateway webhook.
     *
     * <p>The browser callback is best-effort: a student can be charged and then
     * close the tab before {@code /verify} ever reaches us, which would leave a
     * paid contract stuck in PENDING_PAYMENT. The gateway retries this webhook
     * independently, so it is the authoritative activation path.
     *
     * <p>Safe to call repeatedly — the gateway delivers duplicates by design.
     *
     * @param amountPaidInPaise as reported by the gateway, or null to skip the check
     * @return true if the contract is active once this returns
     */
    @Transactional
    public boolean activateFromWebhook(String orderId, String paymentId, Integer amountPaidInPaise) {
        MonthlyContract contract = contractRepository.findByRazorpayOrderId(orderId).orElse(null);

        if (contract == null) {
            log.warn("[WEBHOOK] No contract found for order {} — ignoring", orderId);
            return false;
        }

        if (contract.getStatus() == MonthlyContract.ContractStatus.ACTIVE) {
            log.info("[WEBHOOK] Contract {} already active — duplicate delivery ignored", contract.getId());
            return true;
        }

        if (contract.getStatus() != MonthlyContract.ContractStatus.PENDING_PAYMENT) {
            log.warn("[WEBHOOK] Contract {} is {} — refusing to activate from payment {}",
                    contract.getId(), contract.getStatus(), paymentId);
            return false;
        }

        // Guard against activating on an underpayment. The gateway may charge
        // slightly more than the fee (orders are clamped to a ₹1 minimum), so
        // only a shortfall is treated as suspicious.
        if (amountPaidInPaise != null) {
            int expectedPaise = contract.getMonthlyFee().multiply(BigDecimal.valueOf(100)).intValue();
            if (amountPaidInPaise < expectedPaise) {
                log.error("[WEBHOOK] Underpayment on contract {}: paid {} paise, expected {} — not activating",
                        contract.getId(), amountPaidInPaise, expectedPaise);
                return false;
            }
        }

        contract.setStatus(MonthlyContract.ContractStatus.ACTIVE);
        contract.setPaymentId(paymentId);
        contractRepository.save(contract);

        log.info("[WEBHOOK] Contract {} activated from payment {} for student {}",
                contract.getId(), paymentId, contract.getStudent().getEmail());
        return true;
    }

    // ─────────────────────────────────────────────
    // RETRIEVAL
    // ─────────────────────────────────────────────

    public List<MonthlyContractResponse> getStudentContracts(UUID studentId) {
        User student = userRepository.findById(studentId).orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        return contractRepository.findByStudentOrderByCreatedAtDesc(student).stream()
                .map(this::toContractResponse)
                .collect(Collectors.toList());
    }

    public List<MonthlyContractResponse> getTutorContracts(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return contractRepository.findByTutorOrderByCreatedAtDesc(tutor).stream()
                .map(this::toContractResponse)
                .collect(Collectors.toList());
    }

    public TutorEarningsResponse getTutorEarnings(UUID tutorId) {
        User tutor = getTutor(tutorId);
        List<MonthlyContract> allContracts = contractRepository.findByTutorOrderByCreatedAtDesc(tutor);

        BigDecimal grossEarnings = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED)
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        BigDecimal grossThisMonth = allContracts.stream()
                .filter(c -> (c.getStatus() == MonthlyContract.ContractStatus.ACTIVE || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED))
                .filter(c -> c.getCreatedAt().getMonth() == now.getMonth() && c.getCreatedAt().getYear() == now.getYear())
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long activeCount = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE)
                .count();

        BigDecimal grossProjected = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE)
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // The platform's COMMISSION_RATE setting is deducted from every figure the
        // tutor sees, so payouts and admin revenue reconcile against the same number.
        BigDecimal commissionRate = adminSettingsService.getCommissionRate();
        BigDecimal tutorShare = adminSettingsService.getTutorShareMultiplier();
        BigDecimal platformFee = grossEarnings.subtract(net(grossEarnings, tutorShare));

        return TutorEarningsResponse.builder()
                .grossEarnings(grossEarnings)
                .commissionRate(commissionRate)
                .platformFee(platformFee)
                .totalEarnings(net(grossEarnings, tutorShare))
                .thisMonthEarnings(net(grossThisMonth, tutorShare))
                .activeSubscriptions((int) activeCount)
                .monthlyProjectedEarnings(net(grossProjected, tutorShare))
                // Everything settled is treated as withdrawable; there is no payout
                // ledger yet, so this deliberately mirrors total net earnings.
                .availableBalance(net(grossEarnings, tutorShare))
                .recentContracts(allContracts.stream().limit(10).map(this::toContractResponse).collect(Collectors.toList()))
                .build();
    }

    private BigDecimal net(BigDecimal gross, BigDecimal tutorShare) {
        return gross.multiply(tutorShare).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    // ─────────────────────────────────────────────
    // CLASS DELIVERY (Sessions & Meeting Links)
    // ─────────────────────────────────────────────

    public List<SessionResponse> getStudentSessions(UUID studentId) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        return expandToSessions(contractRepository.findByStudentOrderByCreatedAtDesc(student));
    }

    public List<SessionResponse> getTutorSessions(UUID tutorId) {
        User tutor = getTutor(tutorId);
        return expandToSessions(contractRepository.findByTutorOrderByCreatedAtDesc(tutor));
    }

    /**
     * A contract stores a recurring weekly pattern ("every Tuesday 17:00") plus a
     * start and end date. Students and tutors need concrete dated classes, so walk
     * each schedule week by week across the contract's lifetime.
     */
    private List<SessionResponse> expandToSessions(List<MonthlyContract> contracts) {
        List<SessionResponse> sessions = new ArrayList<>();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        for (MonthlyContract contract : contracts) {
            if (contract.getStatus() != MonthlyContract.ContractStatus.ACTIVE
                    && contract.getStatus() != MonthlyContract.ContractStatus.COMPLETED) {
                continue;
            }

            List<LocalDate> expectedHolidays = new ArrayList<>();
            if (contract.getExpectedHolidays() != null && !contract.getExpectedHolidays().isEmpty()) {
                for (String hd : contract.getExpectedHolidays().split(",")) {
                    if (!hd.isBlank()) expectedHolidays.add(LocalDate.parse(hd.trim()));
                }
            }

            for (ContractSchedule schedule : contract.getSchedules()) {
                LocalDate date = contract.getStartDate()
                        .with(java.time.temporal.TemporalAdjusters.nextOrSame(schedule.getDayOfWeek()));

                while (!date.isAfter(contract.getEndDate())) {
                    if (!expectedHolidays.contains(date)) {
                        boolean past = date.atTime(schedule.getEndTime()).isBefore(now);

                        sessions.add(SessionResponse.builder()
                                .bookingId(syntheticSessionId(contract.getId(), date, schedule.getStartTime()))
                                .contractId(contract.getId())
                                .tutorId(contract.getTutor().getId())
                                .tutorName(fullName(contract.getTutor()))
                                .studentId(contract.getStudent().getId())
                                .studentName(fullName(contract.getStudent()))
                                .subject(contract.getSubject())
                                .slotDate(date)
                                .startTime(schedule.getStartTime())
                                .endTime(schedule.getEndTime())
                                .status(past ? "COMPLETED" : "UPCOMING")
                                .meetingLink(contract.getMeetingLink())
                                .meetingPassword(contract.getMeetingPassword())
                                .createdAt(contract.getCreatedAt())
                                .build());
                    }

                    date = date.plusWeeks(1);
                }
            }
        }

        sessions.sort(java.util.Comparator
                .comparing(SessionResponse::getSlotDate)
                .thenComparing(SessionResponse::getStartTime));
        return sessions;
    }

    /** Sessions are derived, not stored, so give each a stable id the UI can key on. */
    private UUID syntheticSessionId(UUID contractId, LocalDate date, java.time.LocalTime startTime) {
        return UUID.nameUUIDFromBytes(
                (contractId + "|" + date + "|" + startTime).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Transactional
    public MonthlyContractResponse setMeetingLink(UUID tutorId, UUID contractId, String meetingLink,
            String meetingPassword) {
        MonthlyContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found"));

        if (!contract.getTutor().getId().equals(tutorId)) {
            throw new IllegalStateException("You are not authorized to update this contract");
        }

        String trimmedLink = meetingLink == null || meetingLink.isBlank() ? null : meetingLink.trim();
        if (trimmedLink != null && !trimmedLink.startsWith("http://") && !trimmedLink.startsWith("https://")) {
            throw new IllegalArgumentException("Meeting link must start with http:// or https://");
        }

        contract.setMeetingLink(trimmedLink);
        contract.setMeetingPassword(
                meetingPassword == null || meetingPassword.isBlank() ? null : meetingPassword.trim());
        contract = contractRepository.save(contract);

        log.info("[CLASS LINK] Tutor {} set meeting link on contract {}", tutorId, contractId);
        return toContractResponse(contract);
    }

    private String fullName(User user) {
        return (user.getFirstName() + " " + (user.getLastName() != null ? user.getLastName() : "")).trim();
    }

    @Transactional
    public MonthlyContractResponse updateContractStatus(UUID studentId, UUID contractId, MonthlyContract.ContractStatus newStatus) {
        MonthlyContract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new ResourceNotFoundException("Contract not found"));

        if (!contract.getStudent().getId().equals(studentId)) {
            throw new IllegalStateException("You are not authorized to update this contract");
        }

        // Only ACTIVE contracts can be cancelled or requested for refund/replacement
        if (contract.getStatus() != MonthlyContract.ContractStatus.ACTIVE) {
            throw new IllegalStateException("Only active contracts can be updated");
        }

        contract.setStatus(newStatus);
        contract = contractRepository.save(contract);
        log.info("[CONTRACT UPDATE] Contract {} status changed to {} by Student {}", contract.getId(), newStatus, studentId);
        
        return toContractResponse(contract);
    }

    // ─────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────

    private User getTutor(UUID id) {
        return userRepository.findById(id)
                .filter(u -> u.getRole() == Role.TEACHER)
                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));
    }

    private AvailabilityResponse toAvailabilityResponse(TutorAvailability av) {
        return AvailabilityResponse.builder()
                .id(av.getId())
                .dayOfWeek(av.getDayOfWeek())
                .startTime(av.getStartTime())
                .endTime(av.getEndTime())
                .isActive(av.isActive())
                .build();
    }

    private MonthlyContractResponse toContractResponse(MonthlyContract c) {
        return MonthlyContractResponse.builder()
                .id(c.getId())
                .tutorId(c.getTutor().getId())
                .tutorName(c.getTutor().getFirstName() + " " + (c.getTutor().getLastName() != null ? c.getTutor().getLastName() : ""))
                .tutorEmail(c.getTutor().getEmail())
                .studentId(c.getStudent().getId())
                .studentName(c.getStudent().getFirstName() + " " + (c.getStudent().getLastName() != null ? c.getStudent().getLastName() : ""))
                .studentEmail(c.getStudent().getEmail())
                .subject(c.getSubject())
                .monthlyFee(c.getMonthlyFee())
                .status(c.getStatus())
                .startDate(c.getStartDate())
                .endDate(c.getEndDate())
                .razorpayOrderId(c.getRazorpayOrderId())
                .meetingLink(c.getMeetingLink())
                .meetingPassword(c.getMeetingPassword())
                .createdAt(c.getCreatedAt())
                .schedules(c.getSchedules().stream()
                        .map(s -> MonthlyContractResponse.ScheduleItem.builder()
                                .id(s.getId())
                                .dayOfWeek(s.getDayOfWeek())
                                .startTime(s.getStartTime())
                                .endTime(s.getEndTime())
                                .build())
                        .collect(Collectors.toList()))
                .build();
    }
}
