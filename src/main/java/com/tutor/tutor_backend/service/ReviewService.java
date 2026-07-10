package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.ReviewResponse;
import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.entity.Review;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.MonthlyContractRepository;
import com.tutor.tutor_backend.repository.ReviewRepository;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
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
                                .orElseThrow(() -> new RuntimeException("Student not found"));

                // Validate legitimate review (student must have an ACTIVE or COMPLETED contract
                // with tutor)
                boolean hasContract = contractRepository.findByStudentAndTutor(student,
                                userRepository.findById(tutorId)
                                                .orElseThrow(() -> new RuntimeException("Tutor not found")))
                                .stream()
                                .anyMatch(c -> c.getStatus() == MonthlyContract.ContractStatus.ACTIVE
                                                || c.getStatus() == MonthlyContract.ContractStatus.COMPLETED);

                if (!hasContract) {
                        throw new RuntimeException(
                                        "Only students who have an active or completed mentorship with this tutor can leave a review");
                }

                TutorProfile profile = tutorProfileRepository.findByUserId(tutorId)
                                .orElseThrow(() -> new RuntimeException("Tutor profile not found"));

                Review review = Review.builder()
                                .student(student)
                                .tutor(profile.getUser())
                                .rating(rating)
                                .comment(comment)
                                .build();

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
