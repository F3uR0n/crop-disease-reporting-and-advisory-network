package com.cdran.config;

import java.time.LocalDateTime;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.cdran.model.entity.Expert;
import com.cdran.model.enums.Language;
import com.cdran.repository.UserRepository;

/**
 * Seeds two extra active experts for the workload dashboard.
 * The base initializer already creates one expert with phone 01755550001.
 */
@Component
@Profile("h2")
@ConditionalOnProperty(name = "app.h2.demo-data.enabled", havingValue = "true")
public class ExpertWorkloadSampleDataInitializer implements ApplicationRunner {

    private static final String EXPERT2_PHONE = "01755550011";
    private static final String EXPERT3_PHONE = "01755550012";
    private static final String PASSWORD = "TestOnly2026!";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ExpertWorkloadSampleDataInitializer(UserRepository userRepository,
                                               PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByPhone(EXPERT2_PHONE)) {
            return;
        }

        Expert expert2 = new Expert("Second Demo Expert", EXPERT2_PHONE, null,
                passwordEncoder.encode(PASSWORD), Language.EN, "Plant Pathology (demo)", "Demo");
        expert2.approve(LocalDateTime.now());
        expert2.setMaxActiveCases(10);
        userRepository.save(expert2);

        Expert expert3 = new Expert("Low-Capacity Expert", EXPERT3_PHONE, null,
                passwordEncoder.encode(PASSWORD), Language.EN, "Entomology (demo)", "Demo");
        expert3.approve(LocalDateTime.now());
        expert3.setMaxActiveCases(1); // small cap to demonstrate the cap check
        userRepository.save(expert3);
    }
}