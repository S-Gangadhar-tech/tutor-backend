package com.tutor.tutor_backend.service;

import lombok.extern.slf4j.Slf4j;

import com.tutor.tutor_backend.dto.MarketplaceTutorResponse;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.TutorVerificationStatus;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class TutorMarketplaceService {

    private final TutorProfileRepository tutorProfileRepository;

    public Page<MarketplaceTutorResponse> searchTutors(String query, String subject, Pageable pageable) {
        Specification<TutorProfile> spec = Specification
                .where((root, q, cb) -> cb.equal(root.get("user").get("verificationStatus"), TutorVerificationStatus.VERIFIED));

        if (query != null && !query.isEmpty()) {
            spec = spec.and((root, q, cb) -> {
                String likePattern = "%" + query.toLowerCase() + "%";
                return cb.or(
                        cb.like(cb.lower(root.get("user").get("firstName")), likePattern),
                        cb.like(cb.lower(root.get("bio")), likePattern),
                        cb.like(cb.lower(root.get("tagline")), likePattern));
            });
        }

        if (subject != null && !subject.isEmpty()) {
            spec = spec.and((root, q, cb) -> cb.isMember(subject, root.get("subjects")));
        }

        return tutorProfileRepository.findAll(spec, pageable)
                .map(this::mapToResponse);
    }

    public MarketplaceTutorResponse getTutorById(UUID id) {
        TutorProfile profile = tutorProfileRepository.findByUserId(id)
                .orElseThrow(() -> new RuntimeException("Tutor not found"));

        log.info("[STUDENT VIEW] Fetching profile for Tutor: {} (ID: {}). Today: {}.",
                profile.getUser().getFirstName() + " "
                        + (profile.getUser().getLastName() != null ? profile.getUser().getLastName() : ""),
                id, LocalDate.now());

        return mapToResponse(profile);
    }

    public MarketplaceTutorResponse getProfileByUserId(UUID id) {
        TutorProfile profile = tutorProfileRepository.findByUserId(id)
                .orElseThrow(() -> new RuntimeException("Profile not found"));
        return mapToResponse(profile);
    }

    public MarketplaceTutorResponse mapToResponse(TutorProfile p) {
        return MarketplaceTutorResponse.builder()
                .id(p.getUser().getId())
                .firstName(p.getUser().getFirstName())
                .lastName(p.getUser().getLastName())
                .tagline(p.getTagline())
                .bio(p.getBio())
                .profileImageUrl(p.getProfileImageUrl())
                .subjects(p.getSubjects() != null ? new java.util.ArrayList<>(p.getSubjects()) : null)
                .hourlyRate(p.getHourlyRate())
                .averageRating(p.getAverageRating())
                .totalReviews(p.getTotalReviews())
                .experienceYears(p.getExperienceYears())
                .languageProficiency(p.getLanguageProficiency())
                .build();
    }
}
