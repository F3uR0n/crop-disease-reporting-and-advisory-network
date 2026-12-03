package com.cdran.model.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "seasonal_risk_forecasts")
public class SeasonalRisk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String crop;

    // VARCHAR enum column, same convention as User (see the comment there); without @JdbcTypeCode
    // Hibernate expects a native MySQL ENUM and schema validation fails.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Season season;

    @Column(nullable = false)
    private int riskScore;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(nullable = false)
    private LocalDateTime lastCalculatedAt;

    // Getters and Setters omitted for brevity
    public void setRegion(String region) { this.region = region; }
    public void setCrop(String crop) { this.crop = crop; }
    public void setSeason(Season season) { this.season = season; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }
    public void setRiskLevel(RiskLevel riskLevel) { this.riskLevel = riskLevel; }
    public void setLastCalculatedAt(LocalDateTime lastCalculatedAt) { this.lastCalculatedAt = lastCalculatedAt; }
    
    public String getRegion() { return region; }
    public String getCrop() { return crop; }
    public Season getSeason() { return season; }
    public int getRiskScore() { return riskScore; }
    public RiskLevel getRiskLevel() { return riskLevel; }
    public LocalDateTime getLastCalculatedAt() { return lastCalculatedAt; }
}

