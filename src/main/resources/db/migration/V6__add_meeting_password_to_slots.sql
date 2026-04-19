-- Migration to add meeting_password column to verification_slots table
ALTER TABLE verification_slots ADD COLUMN meeting_password VARCHAR(255);
