package com.cdran;

import com.cdran.config.DemoDataSeeder;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.enums.AccountStatus;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.NotificationRepository;
import com.cdran.repository.SeasonalRiskRepository;
import com.cdran.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Demo data (DemoDataSeeder) and the read-only expert case view.
 * Uses its own in-memory database (demo_test) so demo rows never leak into the other test classes.
 */
@SpringBootTest(properties = {
        "app.demo-data.enabled=true",
        "app.upload.dir=target/test-uploads-demo",
        "spring.datasource.url=jdbc:h2:mem:demo_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("h2")
class DemoDataSeederTests {

    private static final String FARMER = "01900000011";
    private static final String EXPERT = "01900000021";
    private static final String PENDING_EXPERT = "01900000023";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private DemoDataSeeder seeder;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DiseaseCaseRepository caseRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private SeasonalRiskRepository forecastRepository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void seedsRealisticDataOnceAndNeverDuplicates() {
        long users = userRepository.count();
        long cases = caseRepository.count();
        long notifications = notificationRepository.count();
        long forecasts = forecastRepository.count();

        assertThat(cases).isEqualTo(12);
        assertThat(notifications).isGreaterThan(cases);
        assertThat(forecasts).isEqualTo(8);
        assertThat(userRepository.findByPhone(PENDING_EXPERT)).get()
                .extracting(u -> u.getStatus()).isEqualTo(AccountStatus.PENDING_APPROVAL);
        assertThat(Files.exists(Path.of("target/test-uploads-demo/cases/demo/rice-blast-1.jpg"))).isTrue();

        // A restart runs the seeder again: nothing may be added twice.
        seeder.run(new DefaultApplicationArguments());

        assertThat(userRepository.count()).isEqualTo(users);
        assertThat(caseRepository.count()).isEqualTo(cases);
        assertThat(notificationRepository.count()).isEqualTo(notifications);
        assertThat(forecastRepository.count()).isEqualTo(forecasts);
    }

    @Test
    void demoFarmerCanLogInWithTheDemoPassword() throws Exception {
        mvc.perform(formLogin("/login").userParameter("phone").user(FARMER).password("Demo@2026"))
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void pendingDemoExpertCannotLogIn() throws Exception {
        mvc.perform(formLogin("/login").userParameter("phone").user(PENDING_EXPERT).password("Demo@2026"))
                .andExpect(redirectedUrl("/login?pending"));
    }

    @Test
    void expertSeesCaseListAndCasePhotos() throws Exception {
        DiseaseCase any = caseRepository.findByFarmerPhoneOrderByCreatedAtDesc(FARMER).getFirst();

        mvc.perform(get("/expert/cases").with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Abdul Karim")));
        mvc.perform(get("/expert/cases/" + any.getId()).with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/uploads/cases/demo/")));
    }

    @Test
    void farmerCannotOpenTheExpertCaseView() throws Exception {
        mvc.perform(get("/expert/cases").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void photosAreServedToLoggedInUsersWithPrivateCaching() throws Exception {
        mvc.perform(get("/uploads/cases/demo/rice-blast-1.jpg").with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("private")));
    }
}
