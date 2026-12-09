package com.cdran.model.entity;

import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.VerificationResult;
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

/**
 * A field officer's on-ground verdict for one disease case (Feature 20).
 * One verification per case (unique case_id). The rule "a SUSPICIOUS or FAKE verdict must explain why"
 * lives here in the Model, so no caller can create an unexplained negative verdict.
 */
@Entity
@Table(name = "field_verifications")
public class FieldVerification extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false, unique = true)
    private DiseaseCase diseaseCase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "officer_id", nullable = false)
    private FieldOfficer officer;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private VerificationResult result;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime verifiedAt;

    protected FieldVerification() {
    }

    public FieldVerification(DiseaseCase diseaseCase, FieldOfficer officer, VerificationResult result,
                             String notes, LocalDateTime verifiedAt) {
        String cleanNotes = notes == null || notes.isBlank() ? null : notes.trim();
        if (result != VerificationResult.VERIFIED && cleanNotes == null) {
            throw new BusinessRuleException("notes", "verification.validation.notes.required");
        }
        this.diseaseCase = diseaseCase;
        this.officer = officer;
        this.result = result;
        this.notes = cleanNotes;
        this.verifiedAt = verifiedAt;
    }

    /** SUSPICIOUS and FAKE verdicts need an admin decision. */
    public boolean needsAdminReview() {
        return result != VerificationResult.VERIFIED;
    }

    public DiseaseCase getDiseaseCase() {
        return diseaseCase;
    }

    public FieldOfficer getOfficer() {
        return officer;
    }

    public VerificationResult getResult() {
        return result;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }
}
