package com.cdran.controller;

import com.cdran.service.PlaceService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Locale;
import java.util.Map;

/** Small JSON lookups used by the location box on the case form. An empty label means "not found". */
@Controller
public class PlaceController {

    private final PlaceService placeService;

    public PlaceController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping("/farmer/places/find")
    @ResponseBody
    public Map<String, String> find(@RequestParam String text, Locale locale) {
        return Map.of("label", placeService.find(text).map(p -> p.label(locale.getLanguage())).orElse(""));
    }

    @GetMapping("/farmer/places/nearest")
    @ResponseBody
    public Map<String, String> nearest(@RequestParam double latitude, @RequestParam double longitude, Locale locale) {
        return Map.of("label", placeService.nearest(latitude, longitude).label(locale.getLanguage()));
    }
}
