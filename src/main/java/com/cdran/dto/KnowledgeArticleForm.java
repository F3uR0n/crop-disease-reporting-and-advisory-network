package com.cdran.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Form object for creating/editing a knowledge-base article (Feature 16).
 * English fields are required; Bangla fields are optional (the page falls back to English).
 */
public class KnowledgeArticleForm {

    @NotNull(message = "{knowledge.validation.crop.required}")
    private Long cropId;

    @NotBlank(message = "{knowledge.validation.name.required}")
    @Size(max = 160, message = "{knowledge.validation.name.size}")
    private String diseaseNameEn;

    @Size(max = 160, message = "{knowledge.validation.name.size}")
    private String diseaseNameBn;

    @NotBlank(message = "{knowledge.validation.text.required}")
    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String symptomsEn;

    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String symptomsBn;

    @NotBlank(message = "{knowledge.validation.text.required}")
    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String causesEn;

    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String causesBn;

    @NotBlank(message = "{knowledge.validation.text.required}")
    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String preventionEn;

    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String preventionBn;

    @NotBlank(message = "{knowledge.validation.text.required}")
    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String treatmentEn;

    @Size(max = 1000, message = "{knowledge.validation.text.size}")
    private String treatmentBn;

    public Long getCropId() { return cropId; }
    public void setCropId(Long cropId) { this.cropId = cropId; }

    public String getDiseaseNameEn() { return diseaseNameEn; }
    public void setDiseaseNameEn(String diseaseNameEn) { this.diseaseNameEn = diseaseNameEn; }

    public String getDiseaseNameBn() { return diseaseNameBn; }
    public void setDiseaseNameBn(String diseaseNameBn) { this.diseaseNameBn = diseaseNameBn; }

    public String getSymptomsEn() { return symptomsEn; }
    public void setSymptomsEn(String symptomsEn) { this.symptomsEn = symptomsEn; }

    public String getSymptomsBn() { return symptomsBn; }
    public void setSymptomsBn(String symptomsBn) { this.symptomsBn = symptomsBn; }

    public String getCausesEn() { return causesEn; }
    public void setCausesEn(String causesEn) { this.causesEn = causesEn; }

    public String getCausesBn() { return causesBn; }
    public void setCausesBn(String causesBn) { this.causesBn = causesBn; }

    public String getPreventionEn() { return preventionEn; }
    public void setPreventionEn(String preventionEn) { this.preventionEn = preventionEn; }

    public String getPreventionBn() { return preventionBn; }
    public void setPreventionBn(String preventionBn) { this.preventionBn = preventionBn; }

    public String getTreatmentEn() { return treatmentEn; }
    public void setTreatmentEn(String treatmentEn) { this.treatmentEn = treatmentEn; }

    public String getTreatmentBn() { return treatmentBn; }
    public void setTreatmentBn(String treatmentBn) { this.treatmentBn = treatmentBn; }
}
