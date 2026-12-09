package com.cdran.dto;

import com.cdran.model.entity.DiseaseCase;

/**
 * A pair of cases that look like the same report sent twice (Feature 20):
 * same farmer, same crop, close in time and place. {@code duplicate} is the later one.
 */
public record DuplicateCandidate(DiseaseCase original, DiseaseCase duplicate, long hoursApart, double distanceKm) {
}
