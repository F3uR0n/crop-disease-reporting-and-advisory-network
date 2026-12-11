package com.cdran.model.entity;

import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.RecoveryOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "case_follow_ups")
public class CaseFollowUp extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disease_case_id", nullable = false)
    private DiseaseCase diseaseCase;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "recovery_outcome", nullable = false, length = 20)
    private RecoveryOutcome recoveryOutcome;

    @Column(name = "farmer_notes", nullable = false, length = 1000)
    private String farmerNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private Expert reviewedBy;

    @Column(name = "expert_notes", length = 1000)
    private String expertNotes;

    @Column(name = "recovery_confirmed", nullable = false)
    private boolean recoveryConfirmed;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    protected CaseFollowUp() {
    }

    public CaseFollowUp(DiseaseCase diseaseCase, RecoveryOutcome recoveryOutcome, String farmerNotes) {
        this.diseaseCase = diseaseCase;
        this.recoveryOutcome = recoveryOutcome;
        this.farmerNotes = farmerNotes.trim();
    }

    public void review(Expert expert, boolean confirmRecovery, String notes, LocalDateTime reviewedAt) {
        if (this.reviewedAt != null) {
            throw new BusinessRuleException(null, "followup.error.alreadyReviewed");
        }
        if (confirmRecovery && recoveryOutcome != RecoveryOutcome.RECOVERED) {
            throw new BusinessRuleException(null, "followup.error.confirmationRequiresRecovered");
        }

        this.reviewedBy = expert;
        this.expertNotes = notes == null || notes.isBlank() ? null : notes.trim();
        this.recoveryConfirmed = confirmRecovery;
        this.reviewedAt = reviewedAt;
    }

    public DiseaseCase getDiseaseCase() {
        return diseaseCase;
    }

    public RecoveryOutcome getRecoveryOutcome() {
        return recoveryOutcome;
    }

    public String getFarmerNotes() {
        return farmerNotes;
    }

    public Expert getReviewedBy() {
        return reviewedBy;
    }

    public String getExpertNotes() {
        return expertNotes;
    }

    public boolean isRecoveryConfirmed() {
        return recoveryConfirmed;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public boolean isReviewed() {
        return reviewedAt != null;
    }
}
