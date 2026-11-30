package com.cdran.model.entity;

import com.cdran.model.enums.TreatmentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "treatment_prescriptions")
public class TreatmentPrescription extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disease_case_id", nullable = false, unique = true)
    private DiseaseCase diseaseCase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescribed_by_id", nullable = false)
    private Expert prescribedBy;

    @Column(name = "disease_name", nullable = false, length = 160)
    private String diseaseName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "treatment_type", nullable = false, length = 20)
    private TreatmentType treatmentType;

    @Column(name = "product_or_method", nullable = false, length = 200)
    private String productOrMethod;

    @Column(nullable = false, length = 300)
    private String dosage;

    @Column(nullable = false, length = 300)
    private String schedule;

    @Column(nullable = false, length = 1000)
    private String precautions;

    @Column(name = "confirmed_at", nullable = false)
    private LocalDateTime confirmedAt;

    protected TreatmentPrescription() {
    }

    public static TreatmentPrescription create() {
        return new TreatmentPrescription();
    }

    public void prescribe(DiseaseCase diseaseCase, Expert expert, String diseaseName,
                          TreatmentType treatmentType, String productOrMethod,
                          String dosage, String schedule, String precautions) {
        this.diseaseCase = diseaseCase;
        this.prescribedBy = expert;
        this.diseaseName = diseaseName.trim();
        this.treatmentType = treatmentType;
        this.productOrMethod = productOrMethod.trim();
        this.dosage = dosage.trim();
        this.schedule = schedule.trim();
        this.precautions = precautions.trim();
        this.confirmedAt = LocalDateTime.now();
    }

    public DiseaseCase getDiseaseCase() { return diseaseCase; }
    public Expert getPrescribedBy() { return prescribedBy; }
    public String getDiseaseName() { return diseaseName; }
    public TreatmentType getTreatmentType() { return treatmentType; }
    public String getProductOrMethod() { return productOrMethod; }
    public String getDosage() { return dosage; }
    public String getSchedule() { return schedule; }
    public String getPrecautions() { return precautions; }
    public LocalDateTime getConfirmedAt() { return confirmedAt; }
}
