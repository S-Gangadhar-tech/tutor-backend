CREATE TABLE tutor_resources (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    file_url VARCHAR(1024) NOT NULL,
    file_type VARCHAR(100),
    file_size VARCHAR(100),
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    shared_with INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_tutor_resources_tutor FOREIGN KEY (tutor_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_tutor_resources_tutor_id ON tutor_resources(tutor_id);
