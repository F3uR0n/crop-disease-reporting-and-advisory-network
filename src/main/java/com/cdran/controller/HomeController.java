package com.cdran.controller;

import com.cdran.model.entity.User;
import com.cdran.repository.UserRepository;
import com.cdran.service.CaseFollowUpService;
import com.cdran.service.ExpertWorkloadService;
import com.cdran.service.FieldVerificationService;
import com.cdran.service.ModerationService;
import com.cdran.model.enums.CaseStatus;
import com.cdran.service.CaseService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

/**
 * Landing page and role-based dashboard routing.
 * After login every user hits /dashboard and is redirected to their own area.
 */
@Controller
public class HomeController {

    private final CaseService caseService;
    private final UserRepository userRepository;
    private final ExpertWorkloadService workloadService;
    private final CaseFollowUpService followUpService;
    private final FieldVerificationService verificationService;
    private final ModerationService moderationService;

    public HomeController(CaseService caseService, UserRepository userRepository,
                          ExpertWorkloadService workloadService, CaseFollowUpService followUpService,
                          FieldVerificationService verificationService, ModerationService moderationService) {
        this.caseService = caseService;
        this.userRepository = userRepository;
        this.workloadService = workloadService;
        this.followUpService = followUpService;
        this.verificationService = verificationService;
        this.moderationService = moderationService;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth) {
        if (hasRole(auth, "ROLE_ADMIN")) {
            return "redirect:/admin/dashboard";
        }
        if (hasRole(auth, "ROLE_EXPERT")) {
            return "redirect:/expert/dashboard";
        }
        if (hasRole(auth, "ROLE_FIELD_OFFICER")) {
            return "redirect:/officer/dashboard";
        }
        return "redirect:/farmer/dashboard";
    }

    @GetMapping("/farmer/dashboard")
    public String farmerDashboard(Principal principal, Model model) {
        addUserName(principal, model);
        model.addAttribute("mainStages", CaseStatus.MAIN_STAGES);
        model.addAttribute("statusCounts", caseService.statusCounts(principal.getName()));
        model.addAttribute("recentCases", caseService.recentForFarmer(principal.getName()));
        return "farmer/dashboard";
    }

    @GetMapping("/expert/dashboard")
    public String expertDashboard(Principal principal, Model model) {
        addUserName(principal, model);
        model.addAttribute("openCaseCount", workloadService.allOpenCases().size());
        model.addAttribute("followUpCount", followUpService.countWaitingForReview());
        return "expert/dashboard";
    }

    @GetMapping("/officer/dashboard")
    public String officerDashboard(Principal principal, Model model) {
        addUserName(principal, model);
        model.addAttribute("verificationCount", verificationService.highRiskQueue().size());
        return "officer/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Principal principal, Model model) {
        addUserName(principal, model);
        model.addAttribute("pendingExpertCount", moderationService.pendingExperts().size());
        model.addAttribute("flagCount", moderationService.reviewQueue().size());
        model.addAttribute("duplicateCount", moderationService.duplicateCandidates().size());
        model.addAttribute("unassignedCount", workloadService.unassignedOpenCases().size());
        return "admin/dashboard";
    }

    private void addUserName(Principal principal, Model model) {
        model.addAttribute("userName", userRepository.findByPhone(principal.getName())
                .map(User::getFullName).orElse(principal.getName()));
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
    }
}
