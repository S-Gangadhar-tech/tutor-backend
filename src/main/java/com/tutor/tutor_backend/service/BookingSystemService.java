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

        if (request.getSchedules() == null || request.getSchedules().isEmpty()) {
            throw new IllegalArgumentException("You must select at least one schedule.");
        }

        // 1. Validate Collisions
        List<MonthlyContract> activeTutorContracts = contractRepository.findByTutorAndStatus(tutor, MonthlyContract.ContractStatus.ACTIVE);
        List<MonthlyContract> activeStudentContracts = contractRepository.findByStudentAndStatus(student, MonthlyContract.ContractStatus.ACTIVE);
        
        for (MonthlyContractRequest.ScheduleItem reqSch : request.getSchedules()) {
            // Check Tutor Collision
            for (MonthlyContract c : activeTutorContracts) {
                for (ContractSchedule sch : c.getSchedules()) {
                    if (sch.getDayOfWeek() == reqSch.getDayOfWeek() && sch.getStartTime().equals(reqSch.getStartTime())) {
                        throw new IllegalStateException("Tutor is already booked on " + reqSch.getDayOfWeek() + " at " + reqSch.getStartTime());
                    }
                }
            }
            // Check Student Collision
            for (MonthlyContract c : activeStudentContracts) {
                for (ContractSchedule sch : c.getSchedules()) {
                    if (sch.getDayOfWeek() == reqSch.getDayOfWeek() && sch.getStartTime().equals(reqSch.getStartTime())) {
                        throw new IllegalStateException("You already have a class scheduled on " + reqSch.getDayOfWeek() + " at " + reqSch.getStartTime());
                    }
                }
            }
        }

        // 2. Calculate Pricing (Sessions per week * 4 weeks * hourlyRate)
        int sessionsPerWeek = request.getSchedules().size();
        int totalSessions = sessionsPerWeek * 4;
        
        TutorProfile tutorProfile = tutorProfileRepository.findById(tutor.getId()).orElse(null);
        BigDecimal hourlyRate = tutorProfile != null && tutorProfile.getHourlyRate() != null 
                ? BigDecimal.valueOf(tutorProfile.getHourlyRate()) 
                : BigDecimal.valueOf(500); // Default fallback
                
        BigDecimal totalMonthlyFee = hourlyRate.multiply(BigDecimal.valueOf(totalSessions));

        // 3. Create Pending Contract
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(30);

        MonthlyContract contract = MonthlyContract.builder()
                .tutor(tutor)
                .student(student)
                .subject("Monthly Tuition")
                .monthlyFee(totalMonthlyFee)
                .status(MonthlyContract.ContractStatus.PENDING_PAYMENT)
                .startDate(startDate)
                .endDate(endDate)
                .build();

        for (MonthlyContractRequest.ScheduleItem reqSch : request.getSchedules()) {
            ContractSchedule sch = ContractSchedule.builder()
                    .dayOfWeek(reqSch.getDayOfWeek())
                    .startTime(reqSch.getStartTime())
                    .endTime(reqSch.getEndTime())
                    .build();
            contract.addSchedule(sch);
        }

        contract = contractRepository.save(contract);

        // 4. Generate Razorpay Order
        Map<String, Object> orderDetails = paymentService.createOrder(contract.getId(), totalMonthlyFee, "INR");
        contract.setRazorpayOrderId((String) orderDetails.get("orderId"));
        contractRepository.save(contract);

        return CreateOrderResponse.builder()
                .bookingId(contract.getId())
                .razorpayOrderId((String) orderDetails.get("orderId"))
                .amount(((Integer) orderDetails.get("amount")))
                .currency("INR")
                .keyId((String) orderDetails.get("keyId"))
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
        
        BigDecimal totalEarnings = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED)
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        BigDecimal thisMonthEarnings = allContracts.stream()
                .filter(c -> (c.getStatus() == MonthlyContract.ContractStatus.ACTIVE || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED))
                .filter(c -> c.getCreatedAt().getMonth() == now.getMonth() && c.getCreatedAt().getYear() == now.getYear())
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
                
        long activeCount = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE)
                .count();
                
        BigDecimal projected = allContracts.stream()
                .filter(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE)
                .map(MonthlyContract::getMonthlyFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return TutorEarningsResponse.builder()
                .totalEarnings(totalEarnings)
                .thisMonthEarnings(thisMonthEarnings)
                .activeSubscriptions((int) activeCount)
                .monthlyProjectedEarnings(projected)
                .availableBalance(totalEarnings) // Simple logic for now: all verified is available
                .recentContracts(allContracts.stream().limit(10).map(this::toContractResponse).collect(Collectors.toList()))
                .build();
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
