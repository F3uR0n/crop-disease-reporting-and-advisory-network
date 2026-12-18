-- Feature: Expert Workload Balancing.
-- Adds the expert assignment column to disease_cases.
ALTER TABLE disease_cases
    ADD COLUMN assigned_expert_id BIGINT;

ALTER TABLE disease_cases
    ADD CONSTRAINT fk_disease_cases_assigned_expert
        FOREIGN KEY (assigned_expert_id)
        REFERENCES users (id);