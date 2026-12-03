-- Feature 14 (Seasonal Risk Forecast). The SeasonalRisk entity was added without a migration,
-- so with ddl-auto=validate the app could not start on MySQL. This creates the missing table.

CREATE TABLE seasonal_risk_forecasts (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    region              VARCHAR(255)  NOT NULL,
    crop                VARCHAR(255)  NOT NULL,
    season              VARCHAR(20)   NOT NULL,
    risk_score          INT           NOT NULL,
    risk_level          VARCHAR(20)   NOT NULL,
    last_calculated_at  TIMESTAMP(6)  NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX idx_forecasts_region ON seasonal_risk_forecasts (region);
