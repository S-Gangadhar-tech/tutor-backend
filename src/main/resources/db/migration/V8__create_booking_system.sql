-- V8: Booking System — Tutor Availability, Packages, Session Slots & Bookings
-- This is SEPARATE from the admin verification_slots / bookings tables.

-- Tutor weekly availability template (which days + what time window)
CREATE TABLE tutor_availability (
    id          UUID PRIMARY KEY,
    tutor_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    day_of_week VARCHAR(10) NOT NULL,   -- MONDAY, TUESDAY, ...
    start_time  TIME NOT NULL,
    end_time    TIME NOT NULL,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Tutor-defined session packages / offerings
CREATE TABLE tutor_packages (
    id          UUID PRIMARY KEY,
    tutor_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(255) NOT NULL,
    description TEXT,
    price       NUMERIC(10, 2) NOT NULL,
    sessions    INTEGER NOT NULL DEFAULT 1,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Concrete session slots (generated from availability or added manually)
CREATE TABLE session_slots (
    id          UUID PRIMARY KEY,
    tutor_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    slot_date   DATE NOT NULL,
    start_time  TIME NOT NULL,
    end_time    TIME NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',  -- AVAILABLE | BOOKED
    created_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Student session bookings
CREATE TABLE session_bookings (
    id             UUID PRIMARY KEY,
    slot_id        UUID NOT NULL REFERENCES session_slots(id),
    student_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    package_id     UUID REFERENCES tutor_packages(id),
    payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING | SUCCESS | FAILED
    payment_id     VARCHAR(255),    -- future: Razorpay payment/order ID
    amount_paid    NUMERIC(10, 2),
    created_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Indexes
CREATE INDEX idx_tutor_availability_tutor ON tutor_availability(tutor_id);
CREATE INDEX idx_tutor_packages_tutor     ON tutor_packages(tutor_id);
CREATE INDEX idx_session_slots_tutor      ON session_slots(tutor_id);
CREATE INDEX idx_session_slots_status     ON session_slots(status);
CREATE INDEX idx_session_bookings_student ON session_bookings(student_id);
CREATE INDEX idx_session_bookings_slot    ON session_bookings(slot_id);
