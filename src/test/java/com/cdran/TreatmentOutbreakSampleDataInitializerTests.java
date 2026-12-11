package com.cdran;

import com.cdran.config.TreatmentOutbreakSampleDataInitializer;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.OutbreakStatus;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.h2.demo-data.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:treatment_outbreak_sample_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("h2")
class TreatmentOutbreakSampleDataInitializerTests {

    private static final List<String> FARMER_PHONES = List.of(
            "01755550002", "01755550003", "01755550004");

    @Autowired
    private DiseaseCaseRepository diseaseCaseRepository;
    @Autowired
    private TreatmentPrescriptionRepository prescriptionRepository;
    @Autowired
    private OutbreakRepository outbreakRepository;
    @Autowired
    private TreatmentOutbreakSampleDataInitializer initializer;

    @Test
    void seedsNearbySamplePrescriptionsAndOutbreakOnce() {
        assertThat(prescriptionRepository.findConfirmedCasesForDiseaseSince(
                TreatmentOutbreakSampleDataInitializer.DISEASE_NAME, LocalDateTime.now().minusDays(30)))
                .hasSize(3);
        assertThat(outbreakRepository.findByDiseaseNameIgnoreCaseAndStatus(
                TreatmentOutbreakSampleDataInitializer.DISEASE_NAME, OutbreakStatus.ACTIVE))
                .singleElement()
                .extracting(Outbreak::getConfirmedCaseCount)
                .isEqualTo(3);
        FARMER_PHONES.forEach(phone ->
                assertThat(diseaseCaseRepository.findByFarmerPhoneOrderByCreatedAtDesc(phone)).hasSize(1));

        ApplicationArguments args = new DefaultApplicationArguments(new String[0]);
        initializer.run(args);

        assertThat(prescriptionRepository.findConfirmedCasesForDiseaseSince(
                TreatmentOutbreakSampleDataInitializer.DISEASE_NAME, LocalDateTime.now().minusDays(30)))
                .hasSize(3);
        assertThat(outbreakRepository.findByDiseaseNameIgnoreCaseAndStatus(
                TreatmentOutbreakSampleDataInitializer.DISEASE_NAME, OutbreakStatus.ACTIVE))
                .hasSize(1);
    }
}
