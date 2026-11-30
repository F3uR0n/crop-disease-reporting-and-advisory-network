package com.cdran.controller;

import com.cdran.dto.TreatmentPrescriptionForm;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.enums.TreatmentType;
import com.cdran.service.CaseService;
import com.cdran.service.TreatmentPrescriptionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;

@Controller
@PreAuthorize("hasRole('EXPERT')")
public class TreatmentPrescriptionController {

    private final TreatmentPrescriptionService prescriptionService;
    private final CaseService caseService;

    public TreatmentPrescriptionController(TreatmentPrescriptionService prescriptionService, CaseService caseService) {
        this.prescriptionService = prescriptionService;
        this.caseService = caseService;
    }

    @GetMapping("/expert/treatments")
    public String cases(Model model) {
        model.addAttribute("cases", prescriptionService.listCasesForExperts());
        return "treatment/cases";
    }

    @GetMapping("/expert/cases/{caseId}/treatment")
    public String form(@PathVariable Long caseId, Model model) {
        DiseaseCase diseaseCase = caseService.getAny(caseId);
        model.addAttribute("diseaseCase", diseaseCase);
        model.addAttribute("form", prescriptionService.findForCase(caseId)
                .map(prescription -> {
                    TreatmentPrescriptionForm form = new TreatmentPrescriptionForm();
                    form.setDiseaseName(prescription.getDiseaseName());
                    form.setTreatmentType(prescription.getTreatmentType());
                    form.setProductOrMethod(prescription.getProductOrMethod());
                    form.setDosage(prescription.getDosage());
                    form.setSchedule(prescription.getSchedule());
                    form.setPrecautions(prescription.getPrecautions());
                    return form;
                }).orElseGet(TreatmentPrescriptionForm::new));
        model.addAttribute("treatmentTypes", TreatmentType.values());
        return "treatment/form";
    }

    @PostMapping("/expert/cases/{caseId}/treatment")
    public String prescribe(@PathVariable Long caseId, @Valid @ModelAttribute("form") TreatmentPrescriptionForm form,
                            BindingResult bindingResult, Principal principal, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("diseaseCase", caseService.getAny(caseId));
            model.addAttribute("treatmentTypes", TreatmentType.values());
            return "treatment/form";
        }
        prescriptionService.prescribe(caseId, form, principal.getName());
        return "redirect:/expert/treatments";
    }
}
