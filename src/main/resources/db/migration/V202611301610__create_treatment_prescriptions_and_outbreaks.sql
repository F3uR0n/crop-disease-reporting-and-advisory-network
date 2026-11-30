CREATE TABLE treatment_prescriptions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    disease_case_id BIGINT NOT NULL,
    prescribed_by_id BIGINT NOT NULL,
    disease_name VARCHAR(160) NOT NULL,
    treatment_type VARCHAR(20) NOT NULL,
    product_or_method VARCHAR(200) NOT NULL,
    dosage VARCHAR(300) NOT NULL,
    schedule VARCHAR(300) NOT NULL,
    precautions VARCHAR(1000) NOT NULL,
    confirmed_at TIMESTAMP(6) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_treatment_prescriptions_case UNIQUE (disease_case_id),
    CONSTRAINT fk_treatment_prescriptions_case FOREIGN KEY (disease_case_id) REFERENCES disease_cases (id),
    CONSTRAINT fk_treatment_prescriptions_expert FOREIGN KEY (prescribed_by_id) REFERENCES experts (id)
);

CREATE INDEX idx_treatment_prescriptions_disease_confirmed
    ON treatment_prescriptions (disease_name, confirmed_at);

CREATE TABLE outbreaks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    disease_name VARCHAR(160) NOT NULL,
    center_latitude DOUBLE NOT NULL,
    center_longitude DOUBLE NOT NULL,
    confirmed_case_count INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX idx_outbreaks_disease_status ON outbreaks (disease_name, status);
