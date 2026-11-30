CREATE TABLE advisory_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop_type VARCHAR(60) NOT NULL,
    growth_stage VARCHAR(60) NOT NULL,
    season VARCHAR(60),
    region VARCHAR(60),
    advice_en VARCHAR(1000) NOT NULL,
    advice_bn VARCHAR(1000) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    priority INT,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);