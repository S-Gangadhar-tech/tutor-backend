package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarketplaceTutorResponse {
    private UUID id;
    private String firstName;
    private String lastName;
    private String tagline;
    private String bio;
    private String profileImageUrl;
    private List<String> subjects;
    private Double hourlyRate;
    private Double averageRating;
    private Integer totalReviews;
    private Integer experienceYears;
    private String languageProficiency;
}
