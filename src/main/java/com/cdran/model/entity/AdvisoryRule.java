package com.cdran.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "advisory_rules")
public class AdvisoryRule extends BaseEntity {

    @Column(nullable = false, length = 60)
    private String cropType;

    @Column(nullable = false, length = 60)
    private String growthStage;

    @Column(length = 60)
    private String season;

    @Column(length = 60)
    private String region;

    @Column(nullable = false, length = 1000)
    private String adviceEn;

    @Column(nullable = false, length = 1000)
    private String adviceBn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    private Integer priority;

    protected AdvisoryRule() {
    }

    public AdvisoryRule(String cropType, String growthStage, String season, String region, 
                        String adviceEn, String adviceBn, Severity severity, Integer priority) {
        this.cropType = cropType;
        this.growthStage = growthStage;
        this.season = season;
        this.region = region;
        this.adviceEn = adviceEn;
        this.adviceBn = adviceBn;
        this.severity = severity;
        this.priority = priority;
    }

    public enum Severity {
        LOW, MEDIUM, HIGH
    }

    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }

    public String getGrowthStage() { return growthStage; }
    public void setGrowthStage(String growthStage) { this.growthStage = growthStage; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getAdviceEn() { return adviceEn; }
    public void setAdviceEn(String adviceEn) { this.adviceEn = adviceEn; }

    public String getAdviceBn() { return adviceBn; }
    public void setAdviceBn(String adviceBn) { this.adviceBn = adviceBn; }

    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
}