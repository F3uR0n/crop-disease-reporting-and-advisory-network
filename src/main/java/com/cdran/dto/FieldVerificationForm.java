package com.cdran.dto;

import com.cdran.model.enums.VerificationResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form backing object for an officer's on-ground verdict (Feature 20).
 * "Notes required for SUSPICIOUS/FAKE" depends on two fields, so that rule is checked in the
 * FieldVerification entity instead of here.
 */
public class FieldVerificationForm {

    @NotNull(message = "{verification.validation.result.required}")
    private VerificationResult result;

    @Size(max = 1000, message = "{verification.validation.notes.size}")
    private String notes;

    public VerificationResult getResult() {
        return result;
    }

    public void setResult(VerificationResult result) {
        this.result = result;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
