package com.cdran.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cdran.model.entity.Expert;
import com.cdran.model.entity.User;
import com.cdran.repository.UserRepository;
import com.cdran.service.ExpertWorkloadService;

/**
 * Expert workload balancing — admin dashboard.
 * URL prefix /admin/** is restricted to ADMIN in SecurityConfig.
 */
@Controller
@RequestMapping("/admin/workload")
public class AdminWorkloadController {

    private final ExpertWorkloadService workloadService;
    private final UserRepository userRepository;

    public AdminWorkloadController(ExpertWorkloadService workloadService,
                                   UserRepository userRepository) {
        this.workloadService = workloadService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String dashboard(Model model) {
        List<Expert> experts = workloadService.expertsByLeastLoaded();
        model.addAttribute("experts", experts);
        model.addAttribute("workloadCounts", experts.stream()
                .collect(Collectors.toMap(
                        Expert::getId,
                        e -> workloadService.openCaseCount(e))));
        model.addAttribute("available", experts.stream()
                .collect(Collectors.toMap(
                        Expert::getId,
                        e -> workloadService.isAvailable(e))));
        model.addAttribute("unassigned", workloadService.unassignedOpenCases());
        model.addAttribute("openCases", workloadService.allOpenCases());
        return "admin/workload/index";
    }

    @PostMapping("/assign/{caseId}")
    public String assignCase(@PathVariable Long caseId,
                             @RequestParam Long expertId,
                             RedirectAttributes redirect) {
        User user = userRepository.findById(expertId)
                .orElseThrow(() -> new IllegalStateException("Expert not found: " + expertId));
        if (!(user instanceof Expert expert)) {
            redirect.addFlashAttribute("errorMessage", "workload.error.notExpert");
            return "redirect:/admin/workload";
        }
        workloadService.assignCase(caseId, expert);
        redirect.addFlashAttribute("successMessage", "workload.assigned");
        redirect.addFlashAttribute("messageArgs", List.of(String.valueOf(caseId), expert.getFullName()));
        return "redirect:/admin/workload";
    }
}
