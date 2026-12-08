package com.cdran.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.cdran.model.entity.Outbreak;
import com.cdran.repository.OutbreakRepository;

@Controller
public class OutbreakMapController {

    private final OutbreakRepository outbreakRepository;

    public OutbreakMapController(OutbreakRepository outbreakRepository) {
        this.outbreakRepository = outbreakRepository;
    }

    @GetMapping("/outbreak-map")
    public String showOutbreakMap(Model model) {
        // Fetch all outbreaks from the database
        List<Outbreak> outbreaks = outbreakRepository.findAll();
        
        // Pass the list to the view
        model.addAttribute("outbreaks", outbreaks);
        
        return "outbreaks/map";
    }
}