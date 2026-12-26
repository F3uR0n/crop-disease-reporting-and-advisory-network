package com.cdran.dto;

import java.util.List;

public class AnalyticsDTO {
    private List<String> diseaseLabels;
    private List<Long> diseaseCounts;
    private List<String> regionLabels;
    private List<Long> regionCounts;
    private List<String> cropLabels;
    private List<Long> cropCounts;
    private List<String> monthLabels;
    private List<Long> monthCounts;

    private int totalCases;

    /** Null while there is no feedback to measure it from. */
    private Double aiAccuracy;
    /** Null while no case has been resolved. */
    private Double avgExpertResponseTimeHours;

    // Getters and Setters
    public List<String> getMonthLabels() { return monthLabels; }
    public void setMonthLabels(List<String> monthLabels) { this.monthLabels = monthLabels; }

    public List<Long> getMonthCounts() { return monthCounts; }
    public void setMonthCounts(List<Long> monthCounts) { this.monthCounts = monthCounts; }

    public int getTotalCases() { return totalCases; }
    public void setTotalCases(int totalCases) { this.totalCases = totalCases; }

    public List<String> getDiseaseLabels() { return diseaseLabels; }
    public void setDiseaseLabels(List<String> diseaseLabels) { this.diseaseLabels = diseaseLabels; }

    public List<Long> getDiseaseCounts() { return diseaseCounts; }
    public void setDiseaseCounts(List<Long> diseaseCounts) { this.diseaseCounts = diseaseCounts; }

    public List<String> getRegionLabels() { return regionLabels; }
    public void setRegionLabels(List<String> regionLabels) { this.regionLabels = regionLabels; }

    public List<Long> getRegionCounts() { return regionCounts; }
    public void setRegionCounts(List<Long> regionCounts) { this.regionCounts = regionCounts; }

    public List<String> getCropLabels() { return cropLabels; }
    public void setCropLabels(List<String> cropLabels) { this.cropLabels = cropLabels; }

    public List<Long> getCropCounts() { return cropCounts; }
    public void setCropCounts(List<Long> cropCounts) { this.cropCounts = cropCounts; }

    public Double getAiAccuracy() { return aiAccuracy; }
    public void setAiAccuracy(Double aiAccuracy) { this.aiAccuracy = aiAccuracy; }

    public Double getAvgExpertResponseTimeHours() { return avgExpertResponseTimeHours; }
    public void setAvgExpertResponseTimeHours(Double avgExpertResponseTimeHours) { this.avgExpertResponseTimeHours = avgExpertResponseTimeHours; }
}