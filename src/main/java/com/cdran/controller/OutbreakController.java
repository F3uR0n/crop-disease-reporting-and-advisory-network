package com.cdran.controller;

import com.cdran.service.TreatmentPrescriptionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("isAuthenticated()")
public class OutbreakController {

    private final TreatmentPrescriptionService prescriptionService;

    public OutbreakController(TreatmentPrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/outbreaks")
    public String activeOutbreaks(Model model) {
        model.addAttribute("outbreaks", prescriptionService.activeOutbreaks());
        model.addAttribute("radiusKm", prescriptionService.getRadiusKm());
        model.addAttribute("windowDays", prescriptionService.getWindowDays());
        return "outbreaks/list";
    }
}
