package com.cdran.dto;

import jakarta.validation.constraints.Size;

public class ExpertFollowUpReviewForm {

    private boolean recoveryConfirmed;

    @Size(max = 1000, message = "{followup.validation.expertNotes.size}")
    private String expertNotes;

    public boolean isRecoveryConfirmed() {
        return recoveryConfirmed;
    }

    public void setRecoveryConfirmed(boolean recoveryConfirmed) {
        this.recoveryConfirmed = recoveryConfirmed;
    }

    public String getExpertNotes() {
        return expertNotes;
    }

    public void setExpertNotes(String expertNotes) {
        this.expertNotes = expertNotes;
    }
}
