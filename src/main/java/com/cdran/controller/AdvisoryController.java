package com.cdran.controller;

import com.cdran.dto.AdvisoryQueryForm;
import com.cdran.model.entity.AdvisoryRule;
import com.cdran.service.AdvisoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/advisory")
public class AdvisoryController {

    private final AdvisoryService advisoryService;

    public AdvisoryController(AdvisoryService advisoryService) {
        this.advisoryService = advisoryService;
    }

    @GetMapping
    public String showQueryForm(Model model) {
        model.addAttribute("form", new AdvisoryQueryForm());
        return "advisory/form";
    }

    @PostMapping
    public String processQuery(@Valid @ModelAttribute("form") AdvisoryQueryForm form,
                               BindingResult bindingResult,
                               Model model) {
        if (bindingResult.hasErrors()) {
            return "advisory/form";
        }

        List<AdvisoryRule> rules = advisoryService.getAdvisories(
                form.getCropType(),
                form.getGrowthStage(),
                form.getSeason(),
                form.getRegion()
        );

        model.addAttribute("rules", rules);
        model.addAttribute("searchCrop", form.getCropType());
        model.addAttribute("searchStage", form.getGrowthStage());

        return "advisory/result";
    }
}