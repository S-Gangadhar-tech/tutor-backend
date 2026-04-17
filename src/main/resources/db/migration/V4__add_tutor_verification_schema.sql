-- Add verification_status to users table
ALTER TABLE users ADD COLUMN verification_status VARCHAR(255) DEFAULT 'NOT_STARTED';

-- Create tutor_profiles table
CREATE TABLE tutor_profiles (
    user_id UUID PRIMARY KEY,
    has_aadhar BOOLEAN NOT NULL DEFAULT FALSE,
    has_mtech_cert BOOLEAN NOT NULL DEFAULT FALSE,
    has_teaching_eligibility_cert BOOLEAN NOT NULL DEFAULT FALSE,
    language_proficiency VARCHAR(255),
    bank_account_number VARCHAR(255),
    bank_ifsc_code VARCHAR(255),
    bio VARCHAR(1000),
    hourly_rate DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_tutor_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Create tutor_subjects table (for ElementCollection)
CREATE TABLE tutor_subjects (
    tutor_id UUID NOT NULL,
    subject VARCHAR(255) NOT NULL,
    CONSTRAINT fk_tutor_subjects_profile FOREIGN KEY (tutor_id) REFERENCES tutor_profiles(user_id) ON DELETE CASCADE
);

-- Create verification_slots table
CREATE TABLE verification_slots (
    id UUID PRIMARY KEY,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    status VARCHAR(255) NOT NULL,
    tutor_id UUID,
    meeting_link VARCHAR(255),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_verification_slot_user FOREIGN KEY (tutor_id) REFERENCES users(id) ON DELETE CASCADE
);
