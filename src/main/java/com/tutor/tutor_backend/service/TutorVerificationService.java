package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.AdminTutorListResponse;
import com.tutor.tutor_backend.dto.SlotAllocationRequest;
import com.tutor.tutor_backend.dto.SlotBookingRequest;
import com.tutor.tutor_backend.dto.TutorOnboardingRequest;
import com.tutor.tutor_backend.entity.*;
import com.tutor.tutor_backend.exception.ResourceNotFoundException;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import com.tutor.tutor_backend.repository.VerificationSlotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TutorVerificationService {

        private final UserRepository userRepository;
        private final TutorProfileRepository tutorProfileRepository;
        private final VerificationSlotRepository verificationSlotRepository;
        private final EmailService emailService;

        @Value("${app.frontend.url:http://localhost:3000}")
        private String frontendUrl;

        @Transactional
        public void submitOnboardingDetails(UUID tutorId, TutorOnboardingRequest request) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getRole() != Role.TEACHER) {
                        throw new IllegalStateException("User is not a tutor");
                }

                // Support null as an initial state
                if (tutor.getVerificationStatus() != null &&
                                tutor.getVerificationStatus() != TutorVerificationStatus.NOT_STARTED &&
                                tutor.getVerificationStatus() != TutorVerificationStatus.PENDING_ONBOARDING &&
                                tutor.getVerificationStatus() != TutorVerificationStatus.AWAITING_SLOT_ALLOCATION) {
                        throw new IllegalStateException(
                                        "Tutor has already passed the initial onboarding phase and is being reviewed.");
                }

                TutorProfile profile = tutorProfileRepository.findById(tutorId).orElse(new TutorProfile());
                profile.setUser(tutor);
                profile.setSubjects(request.getSubjects());
                profile.setHasAadhar(request.isHasAadhar());
                profile.setHasMTechCert(request.isHasMTechCert());
                profile.setHasTeachingEligibilityCert(request.isHasTeachingEligibilityCert());
                profile.setLanguageProficiency(request.getLanguageProficiency());
                profile.setBio(request.getBio());
                profile.setHourlyRate(request.getHourlyRate());

                tutorProfileRepository.save(profile);

                log.info("[DB PERSISTENCE TEST] User: {}, Status Before: {}", tutor.getEmail(),
                                tutor.getVerificationStatus());
                tutor.setVerificationStatus(TutorVerificationStatus.AWAITING_SLOT_ALLOCATION);
                userRepository.saveAndFlush(tutor);
                log.info("[DB PERSISTENCE TEST] User: {}, Status After: {}", tutor.getEmail(),
                                tutor.getVerificationStatus());

                log.info("Tutor {} submitted onboarding details and is awaiting slot allocation", tutorId);
        }

        @Transactional
        public void triggerVerifyNowEmail(UUID tutorId, String governmentIdUrl) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getRole() != Role.TEACHER) {
                        throw new IllegalStateException("User is not a tutor");
                }

                TutorProfile profile = tutorProfileRepository.findById(tutorId).orElse(new TutorProfile());

                String fullName = tutor.getFirstName() + " " + (tutor.getLastName() != null ? tutor.getLastName() : "");
                String phone = "N/A"; // Could fetch from profile if it exists, otherwise N/A

                emailService.sendVerifyNowEmailToAdmins(tutor.getEmail(), fullName, phone, governmentIdUrl);

                tutor.setVerificationStatus(TutorVerificationStatus.AWAITING_SLOT_ALLOCATION); // Or a new status like PENDING_ADMIN_REVIEW
                userRepository.save(tutor);
        }

        @Transactional
        public void allocateSlots(SlotAllocationRequest request) {
                User tutor = userRepository.findById(request.getTutorId())
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getVerificationStatus() != TutorVerificationStatus.AWAITING_SLOT_ALLOCATION) {
                        throw new IllegalStateException("Tutor is not awaiting slot allocation");
                }

                List<VerificationSlot> slots = request.getSlots().stream().map(dto -> {
                        VerificationSlot slot = new VerificationSlot();
                        slot.setTutor(tutor);
                        slot.setStartTime(dto.getStartTime());
                        slot.setEndTime(dto.getEndTime());
                        slot.setMeetingLink(dto.getMeetingLink());
                        slot.setMeetingPassword(dto.getMeetingPassword());
                        slot.setStatus(VerificationSlotStatus.AVAILABLE);
                        return slot;
                }).collect(Collectors.toList());

                verificationSlotRepository.saveAll(slots);

                tutor.setVerificationStatus(TutorVerificationStatus.SLOT_ALLOCATED);
                userRepository.save(tutor);

                // Send email
                emailService.sendSlotAllocationEmail(tutor.getEmail(), frontendUrl);

                log.info("Allocated {} slots for tutor {}", slots.size(), request.getTutorId());
        }

        public List<VerificationSlot> getAvailableSlotsForTutor(UUID tutorId) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));
                return verificationSlotRepository.findByTutorAndStatus(tutor, VerificationSlotStatus.AVAILABLE);
        }

        @Transactional
        public void bookSlot(UUID tutorId, SlotBookingRequest request) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getVerificationStatus() != TutorVerificationStatus.SLOT_ALLOCATED) {
                        throw new IllegalStateException("Tutor is not in SLOT_ALLOCATED status");
                }

                VerificationSlot slot = verificationSlotRepository.findById(request.getSlotId())
                                .orElseThrow(() -> new ResourceNotFoundException("Slot not found"));

                if (!slot.getTutor().getId().equals(tutorId)) {
                        throw new IllegalStateException("Slot does not belong to this tutor");
                }

                if (slot.getStatus() != VerificationSlotStatus.AVAILABLE) {
                        throw new IllegalStateException("Slot is not available");
                }

                // Mark the selected slot as BOOKED
                slot.setStatus(VerificationSlotStatus.BOOKED);
                verificationSlotRepository.save(slot);

                // Cancel other available slots for this tutor
                List<VerificationSlot> otherSlots = verificationSlotRepository.findByTutorAndStatus(tutor,
                                VerificationSlotStatus.AVAILABLE);
                otherSlots.forEach(s -> s.setStatus(VerificationSlotStatus.CANCELLED));
                verificationSlotRepository.saveAll(otherSlots);

                tutor.setVerificationStatus(TutorVerificationStatus.SLOT_BOOKED);
                userRepository.save(tutor);

                // Send confirmation email with all credentials
                String startTimeStr = slot.getStartTime()
                                .format(java.time.format.DateTimeFormatter
                                                .ofPattern("EEEE, MMMM dd, yyyy 'at' hh:mm a"));
                emailService.sendBookingConfirmationEmail(
                                tutor.getEmail(),
                                startTimeStr,
                                slot.getMeetingLink(),
                                slot.getMeetingPassword());

                log.info("Tutor {} booked slot {}", tutorId, request.getSlotId());
        }

        @Transactional
        public void verifyTutor(UUID tutorId) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getVerificationStatus() != TutorVerificationStatus.SLOT_BOOKED) {
                        throw new IllegalStateException("Tutor is not in SLOT_BOOKED status and cannot be verified");
                }

                tutor.setVerificationStatus(TutorVerificationStatus.VERIFIED);
                userRepository.save(tutor);

                // Update the booked slot to COMPLETED
                List<VerificationSlot> bookedSlots = verificationSlotRepository.findByTutorAndStatus(tutor,
                                VerificationSlotStatus.BOOKED);
                bookedSlots.forEach(s -> {
                        s.setStatus(VerificationSlotStatus.COMPLETED);
                        verificationSlotRepository.save(s);
                });

                // Send confirmation email
                emailService.sendTutorVerifiedEmail(tutor.getEmail(), frontendUrl, tutor.getFirstName());

                log.info("Tutor {} has been successfully verified", tutorId);
        }

        // ----------------------------------------------------------------
        // Admin: paginated tutor list by verification status + search
        // ----------------------------------------------------------------

        @Transactional(readOnly = true)
        public Page<AdminTutorListResponse> getTutorsByStatus(
                        TutorVerificationStatus status,
                        String search,
                        Pageable pageable) {

                String searchTerm = StringUtils.hasText(search) ? search.trim() : null;

                Page<User> userPage = userRepository.findTutorsByStatusAndSearch(
                                Role.TEACHER, status, searchTerm, pageable);

                // --- IDENTITY TRACE LOGS (Only for main list / page size > 1) ---
                if (pageable.getPageSize() > 1) {
                        log.info("[IDENTITY TRACE] Teachers in DB query result: {}", userPage.getTotalElements());
                        userPage.getContent().forEach(u -> log.info(" > Tutor: {}, Status: {}, Role: {}", u.getEmail(),
                                        u.getVerificationStatus(), u.getRole()));
                }
                // ---------------------------

                // --- DIAGNOSTIC LOGS (Only for main list / page size > 1) ---
                if (pageable.getPageSize() > 1) {
                        long totalUsers = userRepository.count();
                        long totalTeachers = userRepository.countByRole(Role.TEACHER);
                        log.info("[DB HEALTH] Total Users: {}, Total Teachers: {}, Found in this query: {}",
                                        totalUsers, totalTeachers, userPage.getTotalElements());
                }
                // -----------------------

                return userPage.map(this::mapToAdminResponse);
        }

        @Transactional
        public void rejectTutor(UUID tutorId) {
                User tutor = userRepository.findById(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor not found"));

                if (tutor.getRole() != Role.TEACHER) {
                        throw new IllegalStateException("User is not a tutor");
                }

                tutor.setVerificationStatus(TutorVerificationStatus.REJECTED);
                userRepository.save(tutor);

                log.info("Tutor {} has been rejected", tutorId);
        }

        private AdminTutorListResponse mapToAdminResponse(User tutor) {
                Optional<TutorProfile> profileOpt = Optional.ofNullable(tutor.getTutorProfile());

                // Find the booked slot (if any)
                Optional<VerificationSlot> bookedSlotOpt = tutor.getVerificationSlots() == null
                                ? Optional.empty()
                                : tutor.getVerificationSlots()
                                                .stream()
                                                .filter(s -> s.getStatus() == VerificationSlotStatus.BOOKED ||
                                                                s.getStatus() == VerificationSlotStatus.COMPLETED)
                                                .findFirst();

                AdminTutorListResponse.AdminTutorListResponseBuilder builder = AdminTutorListResponse.builder()
                                .id(tutor.getId())
                                .firstName(tutor.getFirstName())
                                .lastName(tutor.getLastName())
                                .email(tutor.getEmail())
                                .verificationStatus(tutor.getVerificationStatus() != null
                                                ? tutor.getVerificationStatus().name()
                                                : null)
                                .createdAt(tutor.getCreatedAt());

                profileOpt.ifPresent(p -> builder
                                .subjects(p.getSubjects() != null ? new java.util.ArrayList<>(p.getSubjects()) : null)
                                .bio(p.getBio())
                                .languageProficiency(p.getLanguageProficiency())
                                .hourlyRate(p.getHourlyRate())
                                .hasAadhar(p.isHasAadhar())
                                .hasMTechCert(p.isHasMTechCert())
                                .hasTeachingEligibilityCert(p.isHasTeachingEligibilityCert())
                                .profileUpdatedAt(p.getUpdatedAt()));

                bookedSlotOpt.ifPresent(s -> builder.bookedSlot(
                                AdminTutorListResponse.BookedSlotDto.builder()
                                                .slotId(s.getId())
                                                .startTime(s.getStartTime())
                                                .endTime(s.getEndTime())
                                                .meetingLink(s.getMeetingLink())
                                                .build()));

                return builder.build();
        }
}
