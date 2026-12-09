package com.cdran.dto;

import com.cdran.model.entity.DiseaseCase;

/**
 * One row of the field officer's verification queue (Feature 20).
 * Why the case is high-risk: it lies inside an active outbreak zone (outbreakDisease + distanceKm set),
 * and/or someone reported it (flagged = true).
 */
public record HighRiskCase(DiseaseCase diseaseCase, String outbreakDisease, Double distanceKm, boolean flagged) {

    public boolean nearOutbreak() {
        return outbreakDisease != null;
    }
}
