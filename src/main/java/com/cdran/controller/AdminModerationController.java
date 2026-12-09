package com.cdran.controller;

import com.cdran.dto.ModerationNoteForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.service.ModerationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * Feature 20, admin moderation pages. URL prefix /admin/** is restricted to ADMIN in SecurityConfig.
 * Four areas: pending experts, flagged content, duplicate reports, audit log.
 * Each POST calls one service method, then redirects back with a flash message (Post/Redirect/Get).
 */
@Controller
@RequestMapping("/admin/moderation")
public class AdminModerationController {

    private static final String EXPERTS = "redirect:/admin/moderation/experts";
    private static final String FLAGS = "redirect:/admin/moderation/flags";
    private static final String DUPLICATES = "redirect:/admin/moderation/duplicates";

    private final ModerationService moderationService;

    public AdminModerationController(ModerationService moderationService) {
        this.moderationService = moderationService;
    }

    // ---------------------------------------------------------------- experts

    @GetMapping("/experts")
    public String experts(Model model) {
        model.addAttribute("experts", moderationService.pendingExperts());
        return "admin/moderation/experts";
    }

    @PostMapping("/experts/{id}/approve")
    public String approveExpert(@PathVariable Long id, @Valid @ModelAttribute ModerationNoteForm form,
                                BindingResult binding, Principal principal, RedirectAttributes redirect) {
        return run(binding, redirect, EXPERTS, "moderation.expert.approved",
                () -> moderationService.approveExpert(id, form.getNote(), principal.getName()));
    }

    @PostMapping("/experts/{id}/reject")
    public String rejectExpert(@PathVariable Long id, @Valid @ModelAttribute ModerationNoteForm form,
                               BindingResult binding, Principal principal, RedirectAttributes redirect) {
        return run(binding, redirect, EXPERTS, "moderation.expert.rejected",
                () -> moderationService.rejectExpert(id, form.getNote(), principal.getName()));
    }

    // ---------------------------------------------------------------- flags

    @GetMapping("/flags")
    public String flags(Model model) {
        model.addAttribute("items", moderationService.reviewQueue());
        return "admin/moderation/flags";
    }

    @PostMapping("/flags/{id}/action")
    public String takeAction(@PathVariable Long id, @Valid @ModelAttribute ModerationNoteForm form,
                             BindingResult binding, Principal principal, RedirectAttributes redirect) {
        return run(binding, redirect, FLAGS, "moderation.flag.actionTaken",
                () -> moderationService.takeAction(id, form.getNote(), principal.getName()));
    }

    @PostMapping("/flags/{id}/dismiss")
    public String dismiss(@PathVariable Long id, @Valid @ModelAttribute ModerationNoteForm form,
                          BindingResult binding, Principal principal, RedirectAttributes redirect) {
        return run(binding, redirect, FLAGS, "moderation.flag.dismissed",
                () -> moderationService.dismissFlag(id, form.getNote(), principal.getName()));
    }

    // ---------------------------------------------------------------- duplicates

    @GetMapping("/duplicates")
    public String duplicates(Model model) {
        model.addAttribute("candidates", moderationService.duplicateCandidates());
        return "admin/moderation/duplicates";
    }

    @PostMapping("/duplicates/{duplicateId}/reject")
    public String rejectDuplicate(@PathVariable Long duplicateId, @RequestParam Long originalId,
                                  Principal principal, RedirectAttributes redirect) {
        try {
            moderationService.markDuplicate(duplicateId, originalId, principal.getName());
            redirect.addFlashAttribute("successMessage", "moderation.duplicate.rejected");
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessageKey());
        }
        return DUPLICATES;
    }

    // ---------------------------------------------------------------- audit log

    @GetMapping("/log")
    public String log(Model model) {
        model.addAttribute("actions", moderationService.recentActions());
        return "admin/moderation/log";
    }

    // ---------------------------------------------------------------- helper

    /** Validate the note, run the action, turn a broken business rule into a flash error. */
    private String run(BindingResult binding, RedirectAttributes redirect, String target,
                       String successKey, Runnable action) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", "moderation.validation.note.size");
            return target;
        }
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", successKey);
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessageKey());
        }
        return target;
    }
}
