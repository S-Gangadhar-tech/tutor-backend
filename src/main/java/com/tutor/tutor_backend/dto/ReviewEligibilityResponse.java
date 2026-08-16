package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Lets the UI decide whether to offer a "write a review" action, without the
 * student having to submit and be rejected to find out.
 */
@Data
@Builder
public class ReviewEligibilityResponse {

    /** True when the student has an ACTIVE or COMPLETED contract with this tutor. */
    private boolean canReview;

    /** True when a review already exists; submitting again edits it. */
    private boolean hasReviewed;

    private Integer existingRating;
    private String existingComment;
}
