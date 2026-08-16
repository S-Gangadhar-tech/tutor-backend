-- V16: Class delivery on monthly contracts, per-user notification preferences,
--      and a one-review-per-student-per-tutor guarantee.

-- ── Class delivery ────────────────────────────────────────────────
-- Booked monthly contracts previously had no way to actually hold a class.
ALTER TABLE monthly_contracts
    ADD COLUMN meeting_link     VARCHAR(500),
    ADD COLUMN meeting_password VARCHAR(100);

-- ── Notification preferences ──────────────────────────────────────
ALTER TABLE users
    ADD COLUMN notify_sessions  BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN notify_messages  BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN notify_marketing BOOLEAN NOT NULL DEFAULT FALSE;

-- ── One review per student per tutor ──────────────────────────────
-- Collapse any pre-existing duplicates (keep one arbitrary row per pair)
-- before the constraint can be applied.
DELETE FROM reviews a
      USING reviews b
      WHERE a.student_id = b.student_id
        AND a.tutor_id   = b.tutor_id
        AND a.ctid       < b.ctid;

ALTER TABLE reviews
    ADD CONSTRAINT uq_reviews_student_tutor UNIQUE (student_id, tutor_id);
