-- Feature 20: Field Officer Verification and Moderation.
-- field_verifications: one on-ground verdict per case, written by a field officer.
-- admin_action_logs: audit trail, every moderation action an admin takes is recorded here.

CREATE TABLE field_verifications (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    case_id      BIGINT         NOT NULL,
    officer_id   BIGINT         NOT NULL,
    result       VARCHAR(20)    NOT NULL,
    notes        VARCHAR(1000),
    verified_at  TIMESTAMP(6)   NOT NULL,
    created_at   TIMESTAMP(6)   NOT NULL,
    updated_at   TIMESTAMP(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_field_verifications_case UNIQUE (case_id),
    CONSTRAINT fk_field_verifications_case    FOREIGN KEY (case_id)    REFERENCES disease_cases (id),
    CONSTRAINT fk_field_verifications_officer FOREIGN KEY (officer_id) REFERENCES field_officers (id)
);

CREATE TABLE admin_action_logs (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    admin_id     BIGINT         NOT NULL,
    action       VARCHAR(30)    NOT NULL,
    target_type  VARCHAR(30)    NOT NULL,
    target_id    BIGINT         NOT NULL,
    details      VARCHAR(500),
    created_at   TIMESTAMP(6)   NOT NULL,
    updated_at   TIMESTAMP(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_admin_action_logs_admin FOREIGN KEY (admin_id) REFERENCES users (id)
);

CREATE INDEX idx_field_verifications_officer ON field_verifications (officer_id);
CREATE INDEX idx_admin_action_logs_created ON admin_action_logs (created_at);
