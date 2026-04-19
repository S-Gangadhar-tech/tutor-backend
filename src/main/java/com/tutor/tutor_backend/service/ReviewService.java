package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.entity.Booking;
import com.tutor.tutor_backend.entity.Review;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.BookingRepository;
import com.tutor.tutor_backend.repository.ReviewRepository;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final TutorProfileRepository tutorProfileRepository;

    @Transactional
    public Review submitReview(User student, UUID tutorId, int rating, String comment) {
        // Validate legitimate review (student must have a completed or confirmed booking with tutor)
        boolean hasBooking = bookingRepository.existsByStudentIdAndTutorIdAndStatus(
                student.getId(), tutorId, Booking.BookingStatus.COMPLETED) ||
                bookingRepository.existsByStudentIdAndTutorIdAndStatus(
                student.getId(), tutorId, Booking.BookingStatus.CONFIRMED);

        if (!hasBooking) {
            throw new RuntimeException("Only students who have taken a course with this tutor can leave a review");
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

        return savedReview;
    }

    public List<Review> getTutorReviews(UUID tutorId) {
        return reviewRepository.findByTutorIdOrderByCreatedAtDesc(tutorId);
    }

    private void updateTutorAggregates(TutorProfile profile) {
        List<Review> reviews = reviewRepository.findByTutorIdOrderByCreatedAtDesc(profile.getId());
        double average = reviews.stream()
                .mapToInt(Review::getRating)
                .average()
                .orElse(0.0);
        
        profile.setAverageRating(average);
        profile.setTotalReviews(reviews.size());
        tutorProfileRepository.save(profile);
    }
}
