package com.cdran.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cdran.service.LocationAlertService;

@Controller
@RequestMapping("/alerts")
public class AlertController {

    private final LocationAlertService alertService;

    public AlertController(LocationAlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/generate")
    public String showAlertPage() {
        return "alerts/generate";
    }

    @PostMapping("/generate")
    public String triggerAlerts(RedirectAttributes redirectAttributes) {
        int count = alertService.generateAlertsForOutbreaks();
        
        redirectAttributes.addFlashAttribute("successMessage", 
            "Successfully generated " + count + " location-based alerts!");
        
        return "redirect:/alerts/generate";
    }
}