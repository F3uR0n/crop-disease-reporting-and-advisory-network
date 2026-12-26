package com.cdran.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.cdran.model.entity.AdvisoryRule;
import com.cdran.repository.AdvisoryRuleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class AdvisoryService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdvisoryService.class);

    private final AdvisoryRuleRepository ruleRepo;

    public AdvisoryService(AdvisoryRuleRepository ruleRepo) {
        this.ruleRepo = ruleRepo;
    }

    public List<AdvisoryRule> getAdvisories(String cropType, String growthStage, String season, String region) {
        // "All seasons" on the form arrives as an empty string.
        if (season != null && season.isBlank()) {
            season = null;
        }
        List<AdvisoryRule> rules = ruleRepo.findMatchingRules(cropType, growthStage, season, region);

        if (rules.isEmpty() && region != null && !region.isBlank()) {
            rules = ruleRepo.findMatchingRules(cropType, growthStage, season, null);
        }

        return rules;
    }

    @Override
    public void run(String... args) throws Exception {
        if (ruleRepo.count() == 0) {
            AdvisoryRule r1 = new AdvisoryRule(
                "Rice", "Seedling", "Kharif", null,
                "Ensure proper drainage to prevent damping-off disease.",
                "ড্যাম্পিং-অফ রোগ প্রতিরোধে সঠিক নিষ্কাশন ব্যবস্থা নিশ্চিত করুন।",
                AdvisoryRule.Severity.HIGH, 10
            );

            AdvisoryRule r2 = new AdvisoryRule(
                "Rice", "Flowering", null, null,
                "Monitor for blast disease; avoid applying excess nitrogen fertilizer.",
                "ব্লাস্ট রোগের জন্য নজর রাখুন; অতিরিক্ত নাইট্রোজেন সার প্রয়োগ এড়িয়ে চলুন।",
                AdvisoryRule.Severity.MEDIUM, 5
            );

            AdvisoryRule r3 = new AdvisoryRule(
                "Wheat", "Vegetative", null, null,
                "Watch for aphids; inspect undersides of leaves weekly.",
                "জাব পোকার জন্য সতর্ক থাকুন; সাপ্তাহিকভাবে পাতার নিচের অংশ পরীক্ষা করুন।",
                AdvisoryRule.Severity.LOW, 2
            );

            ruleRepo.saveAll(Arrays.asList(r1, r2, r3));
            log.info("Created {} default preventive advisory rules.", ruleRepo.count());
        }
    }
}