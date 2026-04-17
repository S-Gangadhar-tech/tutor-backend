package com.tutor.tutor_backend.entity;

public enum TutorVerificationStatus {
    NOT_STARTED,
    PENDING_ONBOARDING,
    AWAITING_SLOT_ALLOCATION,
    SLOT_ALLOCATED,
    SLOT_BOOKED,
    VERIFIED,
    REJECTED
}
