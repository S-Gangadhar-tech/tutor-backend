CREATE TABLE platform_settings (
    id UUID PRIMARY KEY,
    setting_key VARCHAR(255) NOT NULL UNIQUE,
    setting_value VARCHAR(255),
    description VARCHAR(255)
);
