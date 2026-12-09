package com.cdran;

import com.cdran.model.entity.Admin;
import com.cdran.model.entity.ContentFlag;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.FieldOfficer;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.AccountStatus;
import com.cdran.model.enums.AdminActionType;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.FlagStatus;
import com.cdran.model.enums.FlagTarget;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.repository.AdminActionLogRepository;
import com.cdran.repository.ContentFlagRepository;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.FieldVerificationRepository;
import com.cdran.repository.NotificationRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Feature 20 integration tests: officer verification of high-risk cases and admin moderation
 * (expert approval, flags, duplicate reports, audit log). Runs against H2 with the real Flyway schema.
 */
@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class FieldVerificationAndModerationTests {

    private static final String OFFICER = "01950000001";
    private static final String ADMIN = "01950000002";
    private static final String FARMER = "01950000003";

    // Outbreak centre in Rajshahi; a case 1 km away is high-risk, a case in Chattogram is not.
    private static final double OUTBREAK_LAT = 24.37;
    private static final double OUTBREAK_LON = 88.60;

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private CropRepository cropRepository;
    @Autowired private DiseaseCaseRepository caseRepository;
    @Autowired private OutbreakRepository outbreakRepository;
    @Autowired private FieldVerificationRepository verificationRepository;
    @Autowired private ContentFlagRepository flagRepository;
    @Autowired private AdminActionLogRepository logRepository;
    @Autowired private NotificationRepository notificationRepository;

    private MockMvc mvc;
    private Farmer farmer;
    private Crop crop;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        userRepository.save(new FieldOfficer("Officer", OFFICER, null, "x", Language.EN, "DAE-T-1"));
        userRepository.save(new Admin("Moderator", ADMIN, null, "x", Language.EN));
        farmer = userRepository.save(new Farmer("Rahim", FARMER, null, "x", Language.EN));
        crop = cropRepository.save(new Crop("Test Rice F20", "ধান"));
        outbreakRepository.save(new Outbreak("Rice Blast", OUTBREAK_LAT, OUTBREAK_LON, 3));
    }

    private DiseaseCase newCase(double lat, double lon) {
        return caseRepository.save(new DiseaseCase(farmer, crop, GrowthStage.VEGETATIVE, "spots", lat, lon, Set.of()));
    }

    // ---------------------------------------------------------------- security

    @Test
    void officerAndModerationPagesAreRoleRestricted() throws Exception {
        mvc.perform(get("/officer/verifications").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/moderation/flags").with(user(OFFICER).roles("FIELD_OFFICER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/admin/moderation/experts").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(view().name("admin/moderation/experts"));
        mvc.perform(get("/admin/moderation/duplicates").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(view().name("admin/moderation/duplicates"));
        mvc.perform(get("/admin/moderation/log").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(view().name("admin/moderation/log"));
    }

    // ---------------------------------------------------------------- officer verification

    @Test
    void queueShowsOnlyCasesInsideActiveOutbreakZones() throws Exception {
        DiseaseCase near = newCase(OUTBREAK_LAT + 0.01, OUTBREAK_LON);   // about 1.1 km away
        DiseaseCase far = newCase(22.70, 91.80);                         // Chattogram, far away

        mvc.perform(get("/officer/verifications/" + near.getId()).with(user(OFFICER).roles("FIELD_OFFICER")))
                .andExpect(status().isOk())
                .andExpect(view().name("officer/verify"));
        mvc.perform(get("/officer/verifications").with(user(OFFICER).roles("FIELD_OFFICER")))
                .andExpect(status().isOk())
                .andExpect(view().name("officer/verifications"))
                .andExpect(content().string(containsString("/officer/verifications/" + near.getId())))
                .andExpect(content().string(not(containsString("/officer/verifications/" + far.getId() + "\""))));
    }

    @Test
    void verifiedVerdictNotifiesFarmerAndLeavesQueue() throws Exception {
        DiseaseCase near = newCase(OUTBREAK_LAT, OUTBREAK_LON + 0.01);

        mvc.perform(post("/officer/verifications/" + near.getId()).with(user(OFFICER).roles("FIELD_OFFICER")).with(csrf())
                        .param("result", "VERIFIED"))
                .andExpect(redirectedUrl("/officer/verifications"))
                .andExpect(flash().attribute("successMessage", "verification.saved"));

        assertThat(verificationRepository.existsByDiseaseCaseId(near.getId())).isTrue();
        assertThat(notificationRepository.findByUserPhoneOrderByCreatedAtDesc(FARMER))
                .anyMatch(n -> n.getMessageKey().equals("notification.verification.VERIFIED"));

        // Second verdict for the same case is refused.
        mvc.perform(post("/officer/verifications/" + near.getId()).with(user(OFFICER).roles("FIELD_OFFICER")).with(csrf())
                        .param("result", "VERIFIED"))
                .andExpect(redirectedUrl("/officer/verifications"))
                .andExpect(flash().attribute("errorMessage", "verification.error.alreadyVerified"));
    }

    @Test
    void fakeVerdictNeedsNotesThenRaisesFlagThatAdminCanActOn() throws Exception {
        DiseaseCase near = newCase(OUTBREAK_LAT, OUTBREAK_LON);

        // Invalid: FAKE without notes -> form shown again with a field error, nothing saved.
        mvc.perform(post("/officer/verifications/" + near.getId()).with(user(OFFICER).roles("FIELD_OFFICER")).with(csrf())
                        .param("result", "FAKE").param("notes", "  "))
                .andExpect(status().isOk())
                .andExpect(view().name("officer/verify"))
                .andExpect(model().attributeHasFieldErrors("verificationForm", "notes"));
        assertThat(verificationRepository.existsByDiseaseCaseId(near.getId())).isFalse();

        // Valid FAKE verdict -> an OPEN case flag for admins.
        mvc.perform(post("/officer/verifications/" + near.getId()).with(user(OFFICER).roles("FIELD_OFFICER")).with(csrf())
                        .param("result", "FAKE").param("notes", "No crop planted at this location."))
                .andExpect(redirectedUrl("/officer/verifications"));
        ContentFlag flag = openCaseFlag(near.getId());
        assertThat(flag.getReason()).startsWith("[FAKE]");
        mvc.perform(get("/admin/moderation/flags").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No crop planted at this location.")));

        // Admin accepts the flag -> case REJECTED, flag closed, action logged.
        mvc.perform(post("/admin/moderation/flags/" + flag.getId() + "/action").with(user(ADMIN).roles("ADMIN")).with(csrf())
                        .param("note", "Confirmed by field visit"))
                .andExpect(redirectedUrl("/admin/moderation/flags"))
                .andExpect(flash().attribute("successMessage", "moderation.flag.actionTaken"));

        assertThat(caseRepository.findById(near.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.REJECTED);
        assertThat(flagRepository.findById(flag.getId()).orElseThrow().getStatus()).isEqualTo(FlagStatus.ACTION_TAKEN);
        assertThat(logRepository.findRecent(PageRequest.of(0, 10)))
                .extracting(l -> l.getAction())
                .contains(AdminActionType.CASE_REJECTED_FAKE, AdminActionType.FLAG_ACTION_TAKEN);
        mvc.perform(get("/admin/moderation/log").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Confirmed by field visit")));
        mvc.perform(get("/officer/verifications").with(user(OFFICER).roles("FIELD_OFFICER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No crop planted at this location.")));

        // Acting on the same flag twice is refused.
        mvc.perform(post("/admin/moderation/flags/" + flag.getId() + "/action").with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("errorMessage", "moderation.error.flagClosed"));
    }

    @Test
    void caseOutsideHighRiskAreasCannotBeVerified() throws Exception {
        DiseaseCase far = newCase(22.70, 91.80);

        mvc.perform(post("/officer/verifications/" + far.getId()).with(user(OFFICER).roles("FIELD_OFFICER")).with(csrf())
                        .param("result", "VERIFIED"))
                .andExpect(redirectedUrl("/officer/verifications"))
                .andExpect(flash().attribute("errorMessage", "verification.error.notHighRisk"));
        assertThat(verificationRepository.existsByDiseaseCaseId(far.getId())).isFalse();
    }

    // ---------------------------------------------------------------- admin moderation

    @Test
    void adminApprovesPendingExpertAndActionIsLogged() throws Exception {
        Expert expert = userRepository.save(new Expert("Dr. Pending", "01950000009", null, "x", Language.EN,
                "PhD Plant Pathology", "BARI"));
        assertThat(expert.getStatus()).isEqualTo(AccountStatus.PENDING_APPROVAL);

        mvc.perform(get("/admin/moderation/experts").with(user(ADMIN).roles("ADMIN")))
                .andExpect(content().string(containsString("Dr. Pending")));
        mvc.perform(post("/admin/moderation/experts/" + expert.getId() + "/approve").with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/admin/moderation/experts"))
                .andExpect(flash().attribute("successMessage", "moderation.expert.approved"));

        assertThat(userRepository.findById(expert.getId()).orElseThrow().getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(logRepository.findRecent(PageRequest.of(0, 10)))
                .anyMatch(l -> l.getAction() == AdminActionType.EXPERT_APPROVED && l.getTargetId().equals(expert.getId()));

        // Already approved -> cannot be rejected afterwards through the pending flow.
        mvc.perform(post("/admin/moderation/experts/" + expert.getId() + "/reject").with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("errorMessage", "moderation.error.notPending"));
    }

    @Test
    void duplicateReportIsDetectedAndRejected() throws Exception {
        DiseaseCase first = newCase(23.0000, 90.0000);
        DiseaseCase second = newCase(23.0010, 90.0010);   // ~150 m away, same farmer + crop, same day

        mvc.perform(get("/admin/moderation/duplicates").with(user(ADMIN).roles("ADMIN")))
                .andExpect(content().string(containsString("/admin/cases/" + second.getId())));

        mvc.perform(post("/admin/moderation/duplicates/" + second.getId() + "/reject").with(user(ADMIN).roles("ADMIN")).with(csrf())
                        .param("originalId", String.valueOf(first.getId())))
                .andExpect(redirectedUrl("/admin/moderation/duplicates"))
                .andExpect(flash().attribute("successMessage", "moderation.duplicate.rejected"));

        assertThat(caseRepository.findById(second.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.REJECTED);
        assertThat(caseRepository.findById(first.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.SUBMITTED);
    }

    @Test
    void casesFromDifferentPlacesAreNotDuplicates() throws Exception {
        DiseaseCase first = newCase(23.00, 90.00);
        DiseaseCase other = newCase(23.50, 90.50);   // ~75 km away

        mvc.perform(post("/admin/moderation/duplicates/" + other.getId() + "/reject").with(user(ADMIN).roles("ADMIN")).with(csrf())
                        .param("originalId", String.valueOf(first.getId())))
                .andExpect(flash().attribute("errorMessage", "moderation.error.notDuplicate"));
        assertThat(caseRepository.findById(other.getId()).orElseThrow().getStatus()).isEqualTo(CaseStatus.SUBMITTED);
    }

    private ContentFlag openCaseFlag(Long caseId) {
        List<ContentFlag> open = flagRepository.findByStatusOrderByCreatedAtDesc(FlagStatus.OPEN);
        return open.stream()
                .filter(f -> f.getTargetType() == FlagTarget.CASE && f.getTargetId().equals(caseId))
                .findFirst()
                .orElseThrow();
    }
}
