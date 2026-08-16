package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.ReviewEligibilityResponse;
import com.tutor.tutor_backend.dto.ReviewResponse;
import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.entity.Review;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.exception.ResourceNotFoundException;
import com.tutor.tutor_backend.repository.MonthlyContractRepository;
import com.tutor.tutor_backend.repository.ReviewRepository;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

        private final ReviewRepository reviewRepository;
        private final MonthlyContractRepository contractRepository;
        private final TutorProfileRepository tutorProfileRepository;
        private final UserRepository userRepository;

        @Transactional
        public ReviewResponse submitReview(UUID studentId, UUID tutorId, int rating, String comment) {
                User student = userRepository.findById(studentId)
                                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

                if (!hasMentorship(student, tutorId)) {
                        throw new IllegalStateException(
                                        "Only students who have an active or completed mentorship with this tutor can leave a review");
                }

                TutorProfile profile = tutorProfileRepository.findByUserId(tutorId)
                                .orElseThrow(() -> new ResourceNotFoundException("Tutor profile not found"));

                // One review per student per tutor — a resubmission edits the existing one.
                Review review = reviewRepository.findByStudentIdAndTutorId(studentId, tutorId)
                                .orElseGet(() -> Review.builder()
                                                .student(student)
                                                .tutor(profile.getUser())
                                                .build());
                review.setRating(rating);
                review.setComment(comment);

                Review savedReview = reviewRepository.save(review);

                // Update aggregated ratings in TutorProfile
                updateTutorAggregates(profile);

                return mapToResponse(savedReview);
        }

        public List<ReviewResponse> getTutorReviews(UUID tutorId) {
                return reviewRepository.findByTutorIdOrderByCreatedAtDesc(tutorId).stream()
                                .map(this::mapToResponse)
                                .collect(Collectors.toList());
        }

        /** Whether this student may review this tutor, and what they said last time. */
        public ReviewEligibilityResponse getEligibility(UUID studentId, UUID tutorId) {
                User student = userRepository.findById(studentId).orElse(null);
                if (student == null) {
                        return ReviewEligibilityResponse.builder().canReview(false).hasReviewed(false).build();
                }

                Optional<Review> existing = reviewRepository.findByStudentIdAndTutorId(studentId, tutorId);

                return ReviewEligibilityResponse.builder()
                                .canReview(hasMentorship(student, tutorId))
                                .hasReviewed(existing.isPresent())
                                .existingRating(existing.map(Review::getRating).orElse(null))
                                .existingComment(existing.map(Review::getComment).orElse(null))
                                .build();
        }

        /** A review is only legitimate off the back of a real mentorship. */
        private boolean hasMentorship(User student, UUID tutorId) {
                User tutor = userRepository.findById(tutorId).orElse(null);
                if (tutor == null) {
                        return false;
                }
                return contractRepository.findByStudentAndTutor(student, tutor).stream()
                                .anyMatch(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE
                                                || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED);
        }

        private void updateTutorAggregates(TutorProfile profile) {
                List<Review> reviews = reviewRepository.findByTutorIdOrderByCreatedAtDesc(profile.getUser().getId());
                double average = reviews.stream()
                                .mapToInt(Review::getRating)
                                .average()
                                .orElse(0.0);

                profile.setAverageRating(average);
                profile.setTotalReviews(reviews.size());
                tutorProfileRepository.save(profile);
        }

        private ReviewResponse mapToResponse(Review r) {
                return ReviewResponse.builder()
                                .id(r.getId())
                                .tutorId(r.getTutor().getId())
                                .studentId(r.getStudent().getId())
                                .studentName(r.getStudent().getFirstName() + " "
                                                + (r.getStudent().getLastName() != null ? r.getStudent().getLastName()
                                                                : ""))
                                .rating(r.getRating())
                                .comment(r.getComment())
                                .createdAt(r.getCreatedAt())
                                .build();
        }
}
