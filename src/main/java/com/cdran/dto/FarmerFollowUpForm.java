package com.cdran.dto;

import com.cdran.model.enums.RecoveryOutcome;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FarmerFollowUpForm {

    @NotNull(message = "{followup.validation.outcome.required}")
    private RecoveryOutcome recoveryOutcome;

    @NotBlank(message = "{followup.validation.notes.required}")
    @Size(max = 1000, message = "{followup.validation.notes.size}")
    private String farmerNotes;

    public RecoveryOutcome getRecoveryOutcome() {
        return recoveryOutcome;
    }

    public void setRecoveryOutcome(RecoveryOutcome recoveryOutcome) {
        this.recoveryOutcome = recoveryOutcome;
    }

    public String getFarmerNotes() {
        return farmerNotes;
    }

    public void setFarmerNotes(String farmerNotes) {
        this.farmerNotes = farmerNotes;
    }
}
