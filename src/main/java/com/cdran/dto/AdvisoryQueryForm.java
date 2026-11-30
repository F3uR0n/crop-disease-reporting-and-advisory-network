package com.cdran.dto;

import jakarta.validation.constraints.NotBlank;

public class AdvisoryQueryForm {

    @NotBlank(message = "Crop type is required")
    private String cropType;

    @NotBlank(message = "Growth stage is required")
    private String growthStage;

    private String season;
    private String region;

    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }

    public String getGrowthStage() { return growthStage; }
    public void setGrowthStage(String growthStage) { this.growthStage = growthStage; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
}