package com.cdran.dto;

import com.cdran.model.enums.TreatmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TreatmentPrescriptionForm {

    @NotBlank(message = "{treatment.validation.disease.required}")
    @Size(max = 160, message = "{treatment.validation.disease.size}")
    private String diseaseName;

    @NotNull(message = "{treatment.validation.type.required}")
    private TreatmentType treatmentType;

    @NotBlank(message = "{treatment.validation.product.required}")
    @Size(max = 200, message = "{treatment.validation.product.size}")
    private String productOrMethod;

    @NotBlank(message = "{treatment.validation.dosage.required}")
    @Size(max = 300, message = "{treatment.validation.dosage.size}")
    private String dosage;

    @NotBlank(message = "{treatment.validation.schedule.required}")
    @Size(max = 300, message = "{treatment.validation.schedule.size}")
    private String schedule;

    @NotBlank(message = "{treatment.validation.precautions.required}")
    @Size(max = 1000, message = "{treatment.validation.precautions.size}")
    private String precautions;

    public String getDiseaseName() { return diseaseName; }
    public void setDiseaseName(String diseaseName) { this.diseaseName = diseaseName; }

    public TreatmentType getTreatmentType() { return treatmentType; }
    public void setTreatmentType(TreatmentType treatmentType) { this.treatmentType = treatmentType; }

    public String getProductOrMethod() { return productOrMethod; }
    public void setProductOrMethod(String productOrMethod) { this.productOrMethod = productOrMethod; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }

    public String getPrecautions() { return precautions; }
    public void setPrecautions(String precautions) { this.precautions = precautions; }
}
