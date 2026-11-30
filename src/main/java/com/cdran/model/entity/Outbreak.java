package com.cdran.model.entity;

import com.cdran.model.enums.OutbreakStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbreaks")
public class Outbreak extends BaseEntity {

    @Column(name = "disease_name", nullable = false, length = 160)
    private String diseaseName;

    @Column(name = "center_latitude", nullable = false)
    private double centerLatitude;

    @Column(name = "center_longitude", nullable = false)
    private double centerLongitude;

    @Column(name = "confirmed_case_count", nullable = false)
    private int confirmedCaseCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OutbreakStatus status = OutbreakStatus.ACTIVE;

    protected Outbreak() {
    }

    public Outbreak(String diseaseName, double centerLatitude, double centerLongitude, int confirmedCaseCount) {
        this.diseaseName = diseaseName;
        this.centerLatitude = centerLatitude;
        this.centerLongitude = centerLongitude;
        this.confirmedCaseCount = confirmedCaseCount;
    }

    public void updateConfirmedCaseCount(int confirmedCaseCount) {
        this.confirmedCaseCount = confirmedCaseCount;
    }

    public String getDiseaseName() { return diseaseName; }
    public double getCenterLatitude() { return centerLatitude; }
    public double getCenterLongitude() { return centerLongitude; }
    public int getConfirmedCaseCount() { return confirmedCaseCount; }
    public OutbreakStatus getStatus() { return status; }
}
