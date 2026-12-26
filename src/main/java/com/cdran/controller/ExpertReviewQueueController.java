package com.cdran.controller;

import java.util.List;
import com.cdran.exception.BusinessRuleException;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.User;
import com.cdran.model.enums.ReviewDecision;
import com.cdran.repository.UserRepository;
import com.cdran.service.ExpertReviewQueueService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/expert")
public class ExpertReviewQueueController {

    private final ExpertReviewQueueService expertReviewQueueService;
    private final UserRepository userRepository;

    public ExpertReviewQueueController(ExpertReviewQueueService expertReviewQueueService,
                                       UserRepository userRepository) {
        this.expertReviewQueueService = expertReviewQueueService;
        this.userRepository = userRepository;
    }

    @GetMapping("/queue")
    public String showQueue(Principal principal, Model model) {
        Expert expert = requireExpert(principal);
        model.addAttribute("queueCases", expertReviewQueueService.getReviewQueue(expert));
        model.addAttribute("decisions", ReviewDecision.values());
        return "expert/queue";
    }

    @PostMapping("/queue/{caseId}/claim")
    public String claimCase(@PathVariable Long caseId,
                            Principal principal,
                            RedirectAttributes redirectAttributes) {
        Expert expert = requireExpert(principal);
        try {
            DiseaseCase claimed = expertReviewQueueService.startOrClaimReview(caseId, expert);
            redirectAttributes.addFlashAttribute("successMessage", "expert.queue.claimed");
            redirectAttributes.addFlashAttribute("messageArgs",
                    List.of(String.valueOf(caseId), claimed.getAssignedExpert().getFullName()));
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessageKey());
        }
        return "redirect:/expert/queue";
    }

    @PostMapping("/queue/{caseId}/review")
    public String submitReview(@PathVariable Long caseId,
                               @RequestParam ReviewDecision decision,
                               @RequestParam(required = false) String correctedLabel,
                               @RequestParam(required = false) String notes,
                               Principal principal,
                               RedirectAttributes redirectAttributes) {
        Expert expert = requireExpert(principal);
        try {
            expertReviewQueueService.recordReviewDecision(caseId, expert, decision, correctedLabel, notes);
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessageKey());
            return "redirect:/expert/queue";
        }
        redirectAttributes.addFlashAttribute("successMessage", "expert.queue.reviewSaved");
        return "redirect:/expert/cases/" + caseId;
    }

    private Expert requireExpert(Principal principal) {
        if (principal == null) {
            throw new IllegalStateException("Authentication is required.");
        }
        User user = userRepository.findByPhone(principal.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found."));
        if (user instanceof Expert expert) {
            return expert;
        }
        throw new IllegalStateException("Expert role is required.");
    }
}