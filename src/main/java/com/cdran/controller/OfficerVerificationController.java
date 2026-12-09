package com.cdran.controller;

import com.cdran.dto.FieldVerificationForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.VerificationResult;
import com.cdran.service.FieldVerificationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Feature 20, field officer pages. URL prefix /officer/** is restricted to FIELD_OFFICER in SecurityConfig.
 * Flow: queue of high-risk cases -> open one -> submit VERIFIED / SUSPICIOUS / FAKE (Post/Redirect/Get).
 */
@Controller
@RequestMapping("/officer/verifications")
public class OfficerVerificationController {

    private final FieldVerificationService verificationService;

    public OfficerVerificationController(FieldVerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping
    public String queue(Principal principal, Model model) {
        model.addAttribute("queue", verificationService.highRiskQueue());
        model.addAttribute("history", verificationService.myVerifications(principal.getName()));
        model.addAttribute("radiusKm", verificationService.getOutbreakRadiusKm());
        return "officer/verifications";
    }

    @GetMapping("/{caseId}")
    public String form(@PathVariable Long caseId, Model model, RedirectAttributes redirect) {
        try {
            return showForm(caseId, new FieldVerificationForm(), model);
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessageKey());
            return "redirect:/officer/verifications";
        }
    }

    @PostMapping("/{caseId}")
    public String submit(@PathVariable Long caseId,
                         @Valid @ModelAttribute("verificationForm") FieldVerificationForm form,
                         BindingResult bindingResult, Principal principal, Model model,
                         RedirectAttributes redirect) {
        try {
            if (bindingResult.hasErrors()) {
                return showForm(caseId, form, model);
            }
            verificationService.verify(caseId, form, principal.getName());
        } catch (BusinessRuleException ex) {
            if (ex.getField() != null) {
                bindingResult.rejectValue(ex.getField(), ex.getMessageKey());
                return showForm(caseId, form, model);
            }
            redirect.addFlashAttribute("errorMessage", ex.getMessageKey());
            return "redirect:/officer/verifications";
        }
        redirect.addFlashAttribute("successMessage", "verification.saved");
        return "redirect:/officer/verifications";
    }

    private String showForm(Long caseId, FieldVerificationForm form, Model model) {
        model.addAttribute("item", verificationService.getForVerification(caseId));
        model.addAttribute("verificationForm", form);
        model.addAttribute("results", VerificationResult.values());
        return "officer/verify";
    }
}
