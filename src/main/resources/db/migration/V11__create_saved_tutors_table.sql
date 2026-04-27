-- V11: Create Saved Tutors Table

CREATE TABLE IF NOT EXISTS saved_tutors (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL,
    tutor_profile_id UUID NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    CONSTRAINT fk_saved_tutors_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_saved_tutors_tutor FOREIGN KEY (tutor_profile_id) REFERENCES tutor_profiles(user_id) ON DELETE CASCADE,
    CONSTRAINT uk_student_tutor UNIQUE (student_id, tutor_profile_id)
);

CREATE INDEX idx_saved_tutors_student ON saved_tutors(student_id);
