-- Drop old tables (safely cascading constraints)
DROP TABLE IF EXISTS session_bookings CASCADE;
DROP TABLE IF EXISTS session_slots CASCADE;
DROP TABLE IF EXISTS tutor_packages CASCADE;

-- Create Monthly Contracts Table
CREATE TABLE monthly_contracts (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    subject VARCHAR(255),
    monthly_fee DECIMAL(10, 2) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_PAYMENT',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    payment_id VARCHAR(255),
    razorpay_order_id VARCHAR(255),
    razorpay_signature VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create Contract Schedules Table
CREATE TABLE contract_schedules (
    id UUID PRIMARY KEY,
    contract_id UUID NOT NULL REFERENCES monthly_contracts(id) ON DELETE CASCADE,
    day_of_week VARCHAR(20) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for fast collision checking
CREATE INDEX idx_monthly_contracts_tutor_id ON monthly_contracts(tutor_id);
CREATE INDEX idx_monthly_contracts_student_id ON monthly_contracts(student_id);
CREATE INDEX idx_monthly_contracts_status ON monthly_contracts(status);
CREATE INDEX idx_contract_schedules_contract_id ON contract_schedules(contract_id);
