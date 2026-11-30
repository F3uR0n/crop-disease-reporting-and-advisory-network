package com.cdran;

import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.OutbreakStatus;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import com.cdran.repository.UserRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class TreatmentAndOutbreakViewTests {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CropRepository cropRepository;
    @Autowired
    private DiseaseCaseRepository diseaseCaseRepository;
    @Autowired
    private TreatmentPrescriptionRepository prescriptionRepository;
    @Autowired
    private OutbreakRepository outbreakRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void expertTreatmentQueueRendersAndIsRestrictedToExperts() throws Exception {
        mvc.perform(get("/expert/treatments").with(user("expert").roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(view().name("treatment/cases"));

        mvc.perform(get("/expert/treatments").with(user("farmer").roles("FARMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void activeOutbreakPageRendersForAuthenticatedFarmers() throws Exception {
        mvc.perform(get("/outbreaks").with(user("farmer").roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(view().name("outbreaks/list"));
    }

    @Test
    void expertPrescriptionsCreateAnOutbreakAfterThreeNearbyDiseaseConfirmations() throws Exception {
        Expert expert = new Expert("Agronomist", "01800000000", null, "not-used", Language.EN,
                "Plant pathology", null);
        expert.approve(LocalDateTime.now());
        userRepository.save(expert);

        Crop crop = cropRepository.save(new Crop("Rice", "ধান"));
        double[] latitudes = {23.80, 23.81, 23.82};
        for (int i = 0; i < latitudes.length; i++) {
            String phone = "0170000000" + (i + 1);
            Farmer farmer = userRepository.save(new Farmer("Farmer " + i, phone, null, "not-used", Language.EN));
            DiseaseCase diseaseCase = diseaseCaseRepository.save(new DiseaseCase(farmer, crop,
                    GrowthStage.VEGETATIVE, null, latitudes[i], 90.40, Set.of()));

            if (i == 0) {
                String treatmentForm = mvc.perform(get("/expert/cases/" + diseaseCase.getId() + "/treatment")
                                .with(user(expert.getPhone()).roles("EXPERT")))
                        .andExpect(status().isOk())
                        .andExpect(view().name("treatment/form"))
                        .andReturn().getResponse().getContentAsString();
                int inputPosition = treatmentForm.indexOf("id=\"diseaseName\"");
                int formStart = treatmentForm.lastIndexOf("<form", inputPosition);
                int formEnd = treatmentForm.indexOf("</form>", formStart);
                assertThat(treatmentForm.substring(formStart, formEnd))
                        .contains("action=\"/expert/cases/" + diseaseCase.getId() + "/treatment\"")
                        .contains("name=\"_csrf\"");
            }
            mvc.perform(post("/expert/cases/" + diseaseCase.getId() + "/treatment")
                            .with(user(expert.getPhone()).roles("EXPERT"))
                            .with(csrf())
                            .param("diseaseName", "Rice Blast")
                            .param("treatmentType", "ORGANIC")
                            .param("productOrMethod", "Expert-selected organic treatment")
                            .param("dosage", "As specified by the expert")
                            .param("schedule", "As specified by the expert")
                            .param("precautions", "Follow the product label and expert advice"))
                    .andExpect(status().is3xxRedirection());

            assertThat(prescriptionRepository.findByDiseaseCaseId(diseaseCase.getId())).isPresent();
            assertThat(outbreakRepository.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE))
                    .hasSize(i < 2 ? 0 : 1);
        }

        assertThat(outbreakRepository.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE)
                .get(0).getConfirmedCaseCount()).isEqualTo(3);
        mvc.perform(get("/outbreaks").with(user("farmer").roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(view().name("outbreaks/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Rice Blast")));
        mvc.perform(get("/farmer/cases/" + diseaseCaseRepository
                        .findByFarmerPhoneOrderByCreatedAtDesc("01700000003").get(0).getId())
                        .with(user("01700000003").roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Expert-selected organic treatment")));
    }
}
