package com.cdran;

import com.cdran.dto.TreatmentPrescriptionForm;
import com.cdran.model.entity.CaseFollowUp;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.RecoveryOutcome;
import com.cdran.model.enums.TreatmentType;
import com.cdran.repository.CaseFollowUpRepository;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.UserRepository;
import com.cdran.service.TreatmentPrescriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class CaseFollowUpWorkflowTests {

    private static final String FARMER_PHONE = "01711111111";
    private static final String OTHER_FARMER_PHONE = "01722222222";
    private static final String EXPERT_PHONE = "01833333333";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CropRepository cropRepository;
    @Autowired
    private DiseaseCaseRepository diseaseCaseRepository;
    @Autowired
    private CaseFollowUpRepository followUpRepository;
    @Autowired
    private TreatmentPrescriptionService prescriptionService;

    private MockMvc mvc;
    private DiseaseCase diseaseCase;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Farmer farmer = userRepository.save(new Farmer("Test Farmer", FARMER_PHONE, null, "x", Language.EN));
        userRepository.save(new Farmer("Other Farmer", OTHER_FARMER_PHONE, null, "x", Language.EN));
        Expert expert = new Expert("Test Expert", EXPERT_PHONE, null, "x", Language.EN, "Agronomy", null);
        expert.approve(LocalDateTime.now());
        userRepository.save(expert);

        Crop crop = cropRepository.save(new Crop("Rice", "ধান"));
        diseaseCase = diseaseCaseRepository.save(new DiseaseCase(farmer, crop, GrowthStage.VEGETATIVE,
                "Test case", 23.8, 90.4, Set.of()));

        TreatmentPrescriptionForm prescription = new TreatmentPrescriptionForm();
        prescription.setDiseaseName("Rice Blast");
        prescription.setTreatmentType(TreatmentType.ORGANIC);
        prescription.setProductOrMethod("Expert-selected method");
        prescription.setDosage("As directed");
        prescription.setSchedule("Weekly");
        prescription.setPrecautions("Follow expert guidance");
        prescriptionService.prescribe(diseaseCase.getId(), prescription, EXPERT_PHONE);
    }

    @Test
    void farmerCanSubmitMultipleUpdatesAndCannotAccessAnotherFarmersCase() throws Exception {
        Long caseId = diseaseCase.getId();

        mvc.perform(get("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(FARMER_PHONE).roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(view().name("followup/farmer-form"));

        mvc.perform(post("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(FARMER_PHONE).roles("FARMER"))
                        .with(csrf())
                        .param("recoveryOutcome", "IMPROVING")
                        .param("farmerNotes", "New leaves are growing."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/farmer/cases/" + caseId + "/follow-ups"));

        mvc.perform(post("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(FARMER_PHONE).roles("FARMER"))
                        .with(csrf())
                        .param("recoveryOutcome", "NO_CHANGE")
                        .param("farmerNotes", "The affected leaves look unchanged."))
                .andExpect(status().is3xxRedirection());

        assertThat(followUpRepository.findByCaseIdWithDetails(caseId))
                .extracting(CaseFollowUp::getRecoveryOutcome)
                .containsExactly(RecoveryOutcome.NO_CHANGE, RecoveryOutcome.IMPROVING);

        mvc.perform(get("/farmer/cases/" + caseId).with(user(FARMER_PHONE).roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Follow-up and recovery checks")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("New leaves are growing.")));

        mvc.perform(get("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(OTHER_FARMER_PHONE).roles("FARMER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void farmerMustHaveAnExpertPrescriptionBeforeSubmittingAFollowUp() throws Exception {
        Farmer otherFarmer = (Farmer) userRepository.findByPhone(OTHER_FARMER_PHONE).orElseThrow();
        DiseaseCase untreatedCase = diseaseCaseRepository.save(new DiseaseCase(otherFarmer,
                diseaseCase.getCrop(), GrowthStage.VEGETATIVE, "No treatment yet.", 23.8, 90.4, Set.of()));

        mvc.perform(post("/farmer/cases/" + untreatedCase.getId() + "/follow-ups")
                        .with(user(OTHER_FARMER_PHONE).roles("FARMER"))
                        .with(csrf())
                        .param("recoveryOutcome", "IMPROVING")
                        .param("farmerNotes", "Checking the plant."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/farmer/cases/" + untreatedCase.getId() + "/follow-ups"));

        assertThat(followUpRepository.findByCaseIdWithDetails(untreatedCase.getId())).isEmpty();
    }

    @Test
    void expertCanReviewAndConfirmReportedRecovery() throws Exception {
        Long caseId = diseaseCase.getId();
        mvc.perform(post("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(FARMER_PHONE).roles("FARMER"))
                        .with(csrf())
                        .param("recoveryOutcome", "RECOVERED")
                        .param("farmerNotes", "New growth looks healthy."))
                .andExpect(status().is3xxRedirection());

        CaseFollowUp followUp = followUpRepository.findByCaseIdWithDetails(caseId).get(0);
        mvc.perform(get("/expert/follow-ups").with(user(EXPERT_PHONE).roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(view().name("followup/expert-queue"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Test Farmer")));

        mvc.perform(post("/expert/follow-ups/" + followUp.getId() + "/review")
                        .with(user(EXPERT_PHONE).roles("EXPERT"))
                        .with(csrf())
                        .param("recoveryConfirmed", "true")
                        .param("expertNotes", "Recovery confirmed based on the submitted update."))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expert/follow-ups"));

        CaseFollowUp reviewed = followUpRepository.findByCaseIdWithDetails(caseId).get(0);
        assertThat(reviewed.isReviewed()).isTrue();
        assertThat(reviewed.isRecoveryConfirmed()).isTrue();
        assertThat(reviewed.getExpertNotes()).isEqualTo("Recovery confirmed based on the submitted update.");

        mvc.perform(get("/expert/follow-ups").with(user(FARMER_PHONE).roles("FARMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void expertCannotConfirmRecoveryWhenFarmerReportsOtherwise() throws Exception {
        Long caseId = diseaseCase.getId();
        mvc.perform(post("/farmer/cases/" + caseId + "/follow-ups")
                        .with(user(FARMER_PHONE).roles("FARMER"))
                        .with(csrf())
                        .param("recoveryOutcome", "WORSE")
                        .param("farmerNotes", "The spots are spreading."))
                .andExpect(status().is3xxRedirection());

        Long followUpId = followUpRepository.findByCaseIdWithDetails(caseId).get(0).getId();
        mvc.perform(post("/expert/follow-ups/" + followUpId + "/review")
                        .with(user(EXPERT_PHONE).roles("EXPERT"))
                        .with(csrf())
                        .param("recoveryConfirmed", "true"))
                .andExpect(status().is3xxRedirection());

        CaseFollowUp unchanged = followUpRepository.findByCaseIdWithDetails(caseId).get(0);
        assertThat(unchanged.isReviewed()).isFalse();
        assertThat(unchanged.isRecoveryConfirmed()).isFalse();
    }
}
