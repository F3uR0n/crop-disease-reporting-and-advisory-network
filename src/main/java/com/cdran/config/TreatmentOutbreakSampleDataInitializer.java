package com.cdran.config;

import com.cdran.dto.TreatmentPrescriptionForm;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.TreatmentType;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.UserRepository;
import com.cdran.service.TreatmentPrescriptionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
@Profile("h2")
@ConditionalOnProperty(name = "app.h2.demo-data.enabled", havingValue = "true")
public class TreatmentOutbreakSampleDataInitializer implements ApplicationRunner {

    static final String EXPERT_PHONE = "01755550001";
    static final String FARMER_PASSWORD = "FarmerTest2026!";
    static final String EXPERT_PASSWORD = "TestOnly2026!";
    public static final String DISEASE_NAME = "H2 demo disease (test data only)";
    private static final List<String> FARMER_PHONES = List.of(
            "01755550002", "01755550003", "01755550004");
    private static final double DEMO_LATITUDE = 23.8103;
    private static final double DEMO_LONGITUDE = 90.4125;

    private final UserRepository userRepository;
    private final CropRepository cropRepository;
    private final DiseaseCaseRepository diseaseCaseRepository;
    private final TreatmentPrescriptionService prescriptionService;
    private final PasswordEncoder passwordEncoder;

    public TreatmentOutbreakSampleDataInitializer(
            UserRepository userRepository,
            CropRepository cropRepository,
            DiseaseCaseRepository diseaseCaseRepository,
            TreatmentPrescriptionService prescriptionService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.cropRepository = cropRepository;
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.prescriptionService = prescriptionService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByPhone(EXPERT_PHONE)) {
            return;
        }

        Crop rice = cropRepository.findAll().stream()
                .filter(crop -> "Rice".equalsIgnoreCase(crop.getNameEn()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Rice crop is required for H2 demo data."));

        Expert expert = new Expert("Demo Crop Expert", EXPERT_PHONE, null,
                passwordEncoder.encode(EXPERT_PASSWORD), Language.EN, "Agronomy (demo)", "Demo");
        expert.approve(LocalDateTime.now());
        userRepository.save(expert);

        String farmerPasswordHash = passwordEncoder.encode(FARMER_PASSWORD);
        TreatmentPrescriptionForm prescription = samplePrescription();
        for (int i = 0; i < FARMER_PHONES.size(); i++) {
            Farmer farmer = userRepository.save(new Farmer("Demo Farmer " + (i + 1),
                    FARMER_PHONES.get(i), null, farmerPasswordHash, Language.EN));
            DiseaseCase diseaseCase = diseaseCaseRepository.save(new DiseaseCase(farmer, rice,
                    GrowthStage.VEGETATIVE, "H2 demonstration case; sample data only.",
                    DEMO_LATITUDE, DEMO_LONGITUDE, Set.of()));
            prescriptionService.prescribe(diseaseCase.getId(), prescription, EXPERT_PHONE);
        }
    }

    private static TreatmentPrescriptionForm samplePrescription() {
        TreatmentPrescriptionForm form = new TreatmentPrescriptionForm();
        form.setDiseaseName(DISEASE_NAME);
        form.setTreatmentType(TreatmentType.ORGANIC);
        form.setProductOrMethod("Demo placeholder - not a real treatment");
        form.setDosage("Test data only; no application.");
        form.setSchedule("Test data only.");
        form.setPrecautions("Test data only. Do not apply to crops.");
        return form;
    }
}
