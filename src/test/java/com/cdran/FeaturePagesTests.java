package com.cdran;

import com.cdran.dto.TreatmentPrescriptionForm;
import com.cdran.model.entity.Admin;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farm;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.ForumAnswer;
import com.cdran.model.entity.ForumPost;
import com.cdran.model.entity.Notification;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.TreatmentType;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.FarmRepository;
import com.cdran.repository.ForumPostRepository;
import com.cdran.repository.NotificationRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.UserRepository;
import com.cdran.service.AnalyticsService;
import com.cdran.service.KnowledgeBaseService;
import com.cdran.service.TreatmentPrescriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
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

/**
 * Renders pages with real stored data. Not @Transactional on purpose: a test transaction keeps the database
 * session open while the page is rendered and would hide lazy-loading errors that users do get.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:feature_pages_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class FeaturePagesTests {

    private static final String FARMER = "01711111111";
    private static final String EXPERT = "01833333333";
    private static final String ADMIN = "01999999999";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository users;
    @Autowired
    private CropRepository crops;
    @Autowired
    private DiseaseCaseRepository cases;
    @Autowired
    private FarmRepository farms;
    @Autowired
    private ForumPostRepository posts;
    @Autowired
    private OutbreakRepository outbreaks;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private TreatmentPrescriptionService prescriptions;
    @Autowired
    private AnalyticsService analytics;

    @Autowired
    private KnowledgeBaseService knowledge;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;
    private Farmer farmer;
    private Expert expert;
    private Crop rice;
    private Long caseId;

    @BeforeEach
    void setUp() {
        emptyTables();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        farmer = users.save(new Farmer("Test Farmer", FARMER, null, "x", Language.EN));
        expert = new Expert("Test Expert", EXPERT, null, "x", Language.EN, "Agronomy", null);
        expert.approve(LocalDateTime.now());
        expert = users.save(expert);
        users.save(new Admin("Test Admin", ADMIN, null, "x", Language.EN));
        rice = crops.findAll().stream().filter(c -> "Rice".equals(c.getNameEn())).findFirst().orElseThrow();
        caseId = newCase().getId();
    }

    /** Every test starts with only the crops and symptoms that Flyway created. */
    private void emptyTables() {
        jdbc.execute("SET REFERENTIAL_INTEGRITY FALSE");
        jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class)
                .stream()
                .filter(table -> !List.of("crops", "symptoms", "knowledge_articles", "flyway_schema_history").contains(table))
                .forEach(table -> jdbc.execute("TRUNCATE TABLE \"" + table + "\""));
        jdbc.execute("SET REFERENTIAL_INTEGRITY TRUE");
    }

    private DiseaseCase newCase() {
        return cases.save(new DiseaseCase(farmer, rice, GrowthStage.VEGETATIVE, "Spots", 23.8, 90.4, Set.of()));
    }

    private void prescribe(Long id) {
        TreatmentPrescriptionForm form = new TreatmentPrescriptionForm();
        form.setDiseaseName("Rice blast");
        form.setTreatmentType(TreatmentType.ORGANIC);
        form.setProductOrMethod("Method");
        form.setDosage("Dose");
        form.setSchedule("Weekly");
        form.setPrecautions("Gloves");
        prescriptions.prescribe(id, form, EXPERT);
    }

    private CaseStatus caseStatus() {
        return cases.findById(caseId).orElseThrow().getStatus();
    }

    @ParameterizedTest
    @CsvSource({FARMER + ",FARMER,/farmer/dashboard", EXPERT + ",EXPERT,/expert/dashboard",
            ADMIN + ",ADMIN,/admin/dashboard"})
    void dashboardsLinkToEveryPageAndShowNoInternalNumbering(String phone, String role, String url) throws Exception {
        String html = mvc.perform(get(url).with(user(phone).roles(role)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(html).doesNotContainPattern("\\bF\\d{1,2}\\b").doesNotContain("Sprint", "??")
                .contains("/outbreak-map", "/forum", "/knowledge");
    }

    @Test
    void farmWithCropsIsListedAndInvalidFarmIsSentBack() throws Exception {
        Farm farm = new Farm("North field", "Jashore", 2.5, farmer);
        farm.setCurrentCrops(Set.of(rice));
        farms.save(farm);

        mvc.perform(get("/farmer/farms").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("North field")))
                .andExpect(content().string(containsString("Rice")));
        mvc.perform(post("/farmer/farms/save").with(user(FARMER).roles("FARMER")).with(csrf())
                        .param("farmName", "").param("location", "x").param("totalAreaInAcres", "-1"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("farm", "farmName", "totalAreaInAcres"));
    }

    @Test
    void forumPagesRenderAndOnlyStaffAreOfferedVerification() throws Exception {
        ForumPost post = new ForumPost();
        post.setAuthor(farmer);
        post.setCropTag(rice);
        post.setTitle("Yellow leaves");
        post.setBody("Why?");
        ForumAnswer answer = new ForumAnswer();
        answer.setAuthor(expert);
        answer.setBody("Check nitrogen");
        post.addAnswer(answer);
        Long id = posts.save(post).getId();

        mvc.perform(get("/forum").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Yellow leaves")));
        mvc.perform(get("/forum/posts/" + id).with(user(FARMER).roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Check nitrogen")))
                .andExpect(content().string(containsString("/forum/posts/" + id + "/hide")))
                .andExpect(content().string(not(containsString("/verify"))));
        mvc.perform(get("/forum/posts/" + id).with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/verify")))
                .andExpect(content().string(not(containsString("/forum/posts/" + id + "/hide"))));
    }

    @Test
    void reviewIsRecordedInTheHistoryAndBothSidesCanOpenTheResult() throws Exception {
        mvc.perform(post("/expert/queue/" + caseId + "/claim").with(user(EXPERT).roles("EXPERT")).with(csrf()))
                .andExpect(redirectedUrl("/expert/queue"));
        mvc.perform(post("/expert/queue/" + caseId + "/review").with(user(EXPERT).roles("EXPERT")).with(csrf())
                        .param("decision", "CORRECTED").param("correctedLabel", ""))
                .andExpect(flash().attribute("errorMessage", "expert.queue.error.correctedLabelRequired"));
        mvc.perform(post("/expert/queue/" + caseId + "/review").with(user(EXPERT).roles("EXPERT")).with(csrf())
                        .param("decision", "CORRECTED").param("correctedLabel", "Tungro").param("notes", "y".repeat(400)))
                .andExpect(redirectedUrl("/expert/cases/" + caseId));

        mvc.perform(get("/expert/cases/" + caseId).with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Tungro")));
        for (Notification n : notifications.findByUserPhoneOrderByCreatedAtDesc(FARMER)) {
            mvc.perform(get(n.getLink()).with(user(FARMER).roles("FARMER"))).andExpect(status().isOk());
        }
        mvc.perform(get("/notifications").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString("??"))));
    }

    @Test
    void prescriptionResolvesTheCaseAndConfirmedRecoveryClosesIt() throws Exception {
        prescribe(caseId);
        assertThat(caseStatus()).isEqualTo(CaseStatus.RESOLVED);

        mvc.perform(post("/farmer/cases/" + caseId + "/follow-ups").with(user(FARMER).roles("FARMER")).with(csrf())
                .param("recoveryOutcome", "RECOVERED").param("farmerNotes", "Healthy again"));
        String page = mvc.perform(get("/expert/follow-ups").with(user(EXPERT).roles("EXPERT")))
                .andReturn().getResponse().getContentAsString();
        String id = page.replaceAll("(?s).*/expert/follow-ups/(\\d+)/review.*", "$1");
        mvc.perform(post("/expert/follow-ups/" + id + "/review").with(user(EXPERT).roles("EXPERT")).with(csrf())
                .param("recoveryConfirmed", "true").param("expertNotes", "Good"));
        assertThat(caseStatus()).isEqualTo(CaseStatus.CLOSED);

        prescribe(caseId); // correcting the text of a finished case must not fail or reopen it
        assertThat(caseStatus()).isEqualTo(CaseStatus.CLOSED);
    }

    @Test
    void alertsAreForAdminsAndWarnEachFarmerOnce() throws Exception {
        newCase();
        outbreaks.save(new Outbreak("Rice blast", 23.8, 90.4, 3));

        mvc.perform(post("/alerts/generate").with(user(FARMER).roles("FARMER")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/analytics").with(user(FARMER).roles("FARMER"))).andExpect(status().isForbidden());
        mvc.perform(post("/alerts/generate").with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("alertCount", 1));
        mvc.perform(post("/alerts/generate").with(user(ADMIN).roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("alertCount", 0));
    }

    @Test
    void analyticsCountStoredCases() throws Exception {
        assertThat(analytics.getDashboardData("en").getAiAccuracy()).isNull();
        newCase();
        prescribe(caseId);

        var data = analytics.getDashboardData("en");
        assertThat(data.getCropLabels()).isEqualTo(List.of("Rice"));
        assertThat(data.getCropCounts()).isEqualTo(List.of(2L));
        assertThat(data.getRegionLabels()).isEqualTo(List.of("Dhaka"));
        assertThat(data.getDiseaseLabels()).isEqualTo(List.of("Rice blast"));
        assertThat(data.getMonthCounts()).hasSize(6).last().isEqualTo(2L);
        assertThat(data.getAvgExpertResponseTimeHours()).isNotNull();
        mvc.perform(get("/analytics").with(user(ADMIN).roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void everyCropHasStarterArticlesThatEveryoneCanOpen() throws Exception {
        for (Crop crop : crops.findAll()) {
            var articles = knowledge.searchPublished(crop.getId(), null);
            assertThat(articles).as(crop.getNameEn()).hasSizeGreaterThanOrEqualTo(2);
            for (var article : articles) {
                assertThat(article.isFullyTranslated()).isTrue();
                mvc.perform(get("/knowledge/" + article.getId()).param("lang", "bn").with(user(FARMER).roles("FARMER")))
                        .andExpect(status().isOk()).andExpect(content().string(containsString("সাধারণ নির্দেশিকা")));
            }
        }
        mvc.perform(get("/expert/knowledge").with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Wheat blast")));
    }
}
