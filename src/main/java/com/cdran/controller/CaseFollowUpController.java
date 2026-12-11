package com.cdran.controller;

import com.cdran.dto.ExpertFollowUpReviewForm;
import com.cdran.dto.FarmerFollowUpForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.RecoveryOutcome;
import com.cdran.service.CaseFollowUpService;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class CaseFollowUpController {

    private final CaseFollowUpService followUpService;
    private final CaseService caseService;
    private final TreatmentPrescriptionService prescriptionService;

    public CaseFollowUpController(CaseFollowUpService followUpService,
                                  CaseService caseService,
                                  TreatmentPrescriptionService prescriptionService) {
        this.followUpService = followUpService;
        this.caseService = caseService;
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/farmer/cases/{caseId}/follow-ups")
    @PreAuthorize("hasRole('FARMER')")
    public String farmerPage(@PathVariable Long caseId, Principal principal, Model model) {
        return showFarmerPage(caseId, principal.getName(), new FarmerFollowUpForm(), model);
    }

    @PostMapping("/farmer/cases/{caseId}/follow-ups")
    @PreAuthorize("hasRole('FARMER')")
    public String submit(@PathVariable Long caseId,
                         @Valid @ModelAttribute("form") FarmerFollowUpForm form,
                         BindingResult bindingResult,
                         Principal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return showFarmerPage(caseId, principal.getName(), form, model);
        }
        try {
            followUpService.submit(caseId, form, principal.getName());
        } catch (BusinessRuleException ex) {
            if (ex.getField() != null) {
                bindingResult.rejectValue(ex.getField(), ex.getMessageKey());
                return showFarmerPage(caseId, principal.getName(), form, model);
            }
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessageKey());
            return "redirect:/farmer/cases/" + caseId + "/follow-ups";
        }
        redirectAttributes.addFlashAttribute("successMessage", "followup.saved");
        return "redirect:/farmer/cases/" + caseId + "/follow-ups";
    }

    @GetMapping("/expert/follow-ups")
    @PreAuthorize("hasRole('EXPERT')")
    public String expertQueue(Model model) {
        model.addAttribute("followUps", followUpService.listForExperts());
        model.addAttribute("reviewForm", new ExpertFollowUpReviewForm());
        return "followup/expert-queue";
    }

    @PostMapping("/expert/follow-ups/{followUpId}/review")
    @PreAuthorize("hasRole('EXPERT')")
    public String review(@PathVariable Long followUpId,
                         @Valid @ModelAttribute("reviewForm") ExpertFollowUpReviewForm form,
                         BindingResult bindingResult,
                         Principal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("followUps", followUpService.listForExperts());
            return "followup/expert-queue";
        }
        try {
            followUpService.review(followUpId, form, principal.getName());
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessageKey());
            return "redirect:/expert/follow-ups";
        }
        redirectAttributes.addFlashAttribute("successMessage", "followup.reviewed");
        return "redirect:/expert/follow-ups";
    }

    private String showFarmerPage(Long caseId, String farmerPhone, FarmerFollowUpForm form, Model model) {
        model.addAttribute("diseaseCase", caseService.getForFarmer(caseId, farmerPhone));
        model.addAttribute("followUps", followUpService.listForFarmer(caseId, farmerPhone));
        model.addAttribute("hasPrescription", prescriptionService.findForCase(caseId).isPresent());
        model.addAttribute("form", form);
        model.addAttribute("recoveryOutcomes", RecoveryOutcome.values());
        return "followup/farmer-form";
    }
}
