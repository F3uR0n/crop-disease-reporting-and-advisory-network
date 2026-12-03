-- Feature 16: Disease and Treatment Knowledge Base.
-- One article = one disease of one crop, written by an expert, stored in English and (optionally) Bangla.
-- Long text columns are VARCHAR(1000) like the rest of the schema, which keeps the MySQL row size safe.

CREATE TABLE knowledge_articles (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    crop_id          BIGINT        NOT NULL,
    author_id        BIGINT        NOT NULL,
    disease_name_en  VARCHAR(160)  NOT NULL,
    disease_name_bn  VARCHAR(160),
    symptoms_en      VARCHAR(1000) NOT NULL,
    symptoms_bn      VARCHAR(1000),
    causes_en        VARCHAR(1000) NOT NULL,
    causes_bn        VARCHAR(1000),
    prevention_en    VARCHAR(1000) NOT NULL,
    prevention_bn    VARCHAR(1000),
    treatment_en     VARCHAR(1000) NOT NULL,
    treatment_bn     VARCHAR(1000),
    status           VARCHAR(20)   NOT NULL,
    published_at     TIMESTAMP(6),
    created_at       TIMESTAMP(6)  NOT NULL,
    updated_at       TIMESTAMP(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_crop_disease UNIQUE (crop_id, disease_name_en),
    CONSTRAINT fk_knowledge_crop   FOREIGN KEY (crop_id)   REFERENCES crops (id),
    CONSTRAINT fk_knowledge_author FOREIGN KEY (author_id) REFERENCES experts (id)
);

CREATE INDEX idx_knowledge_status ON knowledge_articles (status);
