-- Add Razorpay-specific columns to session_bookings
ALTER TABLE session_bookings ADD COLUMN razorpay_order_id VARCHAR(255);
ALTER TABLE session_bookings ADD COLUMN razorpay_signature VARCHAR(512);
