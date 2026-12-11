CREATE TABLE case_follow_ups (
    id BIGINT NOT NULL AUTO_INCREMENT,
    disease_case_id BIGINT NOT NULL,
    recovery_outcome VARCHAR(20) NOT NULL,
    farmer_notes VARCHAR(1000) NOT NULL,
    reviewed_by_id BIGINT,
    expert_notes VARCHAR(1000),
    recovery_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    reviewed_at TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_case_follow_ups_case FOREIGN KEY (disease_case_id) REFERENCES disease_cases (id),
    CONSTRAINT fk_case_follow_ups_expert FOREIGN KEY (reviewed_by_id) REFERENCES experts (id)
);

CREATE INDEX idx_case_follow_ups_case_created ON case_follow_ups (disease_case_id, created_at);
CREATE INDEX idx_case_follow_ups_reviewed_at ON case_follow_ups (reviewed_at);
