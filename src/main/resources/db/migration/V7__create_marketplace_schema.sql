-- V7: Create Marketplace Schema (Bookings, Reviews, and Profile Updates)

-- Create Bookings table
CREATE TABLE IF NOT EXISTS bookings (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES users(id),
    student_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE
);

-- Create Reviews table
CREATE TABLE IF NOT EXISTS reviews (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES users(id),
    student_id UUID NOT NULL REFERENCES users(id),
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Update tutor_profiles with marketplace fields
ALTER TABLE tutor_profiles 
    ADD COLUMN IF NOT EXISTS tagline VARCHAR(255),
    ADD COLUMN IF NOT EXISTS experience_years INTEGER,
    ADD COLUMN IF NOT EXISTS average_rating DOUBLE PRECISION DEFAULT 0.0,
    ADD COLUMN IF NOT EXISTS total_reviews INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS profile_image_url VARCHAR(255);

-- Indexes for performance
CREATE INDEX idx_bookings_tutor ON bookings(tutor_id);
CREATE INDEX idx_bookings_student ON bookings(student_id);
CREATE INDEX idx_reviews_tutor ON reviews(tutor_id);
