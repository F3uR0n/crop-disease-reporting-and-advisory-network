package com.cdran.config;

import com.cdran.config.DemoImageGenerator.Style;
import com.cdran.model.entity.CaseImage;
import com.cdran.model.entity.CaseStatusHistory;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.FieldOfficer;
import com.cdran.model.entity.Notification;
import com.cdran.model.entity.Season;
import com.cdran.model.entity.Symptom;
import com.cdran.model.entity.User;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.GrowthStage;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.NotificationType;
import com.cdran.repository.CropRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.NotificationRepository;
import com.cdran.repository.SeasonalRiskRepository;
import com.cdran.repository.SymptomRepository;
import com.cdran.repository.UserRepository;
import com.cdran.service.ImageStorageService;
import com.cdran.service.SeasonalRiskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Fills the database with realistic Bangladesh demo data (farmers, experts, a field officer, disease cases
 * with photos and history, notifications and seasonal forecasts) so the site does not look empty in a demo.
 *
 * <p>Only active when {@code app.demo-data.enabled=true} (env DEMO_DATA_ENABLED, or the "demo" profile).
 * Safe to run on every start:
 * <ul>
 *   <li>each demo user is created only if its phone number does not exist yet;</li>
 *   <li>demo cases are created only if no demo farmer has any case yet;</li>
 *   <li>forecasts are created only if the forecast table is empty;</li>
 *   <li>missing demo photo files are re-drawn (e.g. after the upload volume was replaced).</li>
 * </ul>
 * All demo accounts use the reserved phone range 019000000xx and emails ending in @demo.cdran.test,
 * so they are easy to tell apart from real users and to delete (scripts/remove-demo-data.sql).
 * Runs before SeasonalRiskSampleDataInitializer (which has no @Order), so forecasts are not doubled.
 */
@Component
@Order(100)
@ConditionalOnBooleanProperty(name = "app.demo-data.enabled")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    /** Fallback demo password for local runs. Set DEMO_PASSWORD on any public deployment. */
    static final String DEFAULT_DEMO_PASSWORD = "Demo@2026";

    // ------------------------------------------------------------------ demo people

    record DemoFarmer(String phone, String name, String village, Language language) {
    }

    record DemoExpert(String phone, String name, String qualification, String institution, boolean approved) {
    }

    static final List<DemoFarmer> FARMERS = List.of(
            new DemoFarmer("01900000011", "Abdul Karim", "Trishal, Mymensingh", Language.BN),
            new DemoFarmer("01900000012", "Rahima Begum", "Shibganj, Bogura", Language.BN),
            new DemoFarmer("01900000013", "Mohammad Hasan", "Jhikargachha, Jashore", Language.EN),
            new DemoFarmer("01900000014", "Shefali Khatun", "Pirgachha, Rangpur", Language.BN),
            new DemoFarmer("01900000015", "Jamal Uddin", "Chauddagram, Cumilla", Language.EN),
            new DemoFarmer("01900000016", "Nasima Akter", "Boalmari, Faridpur", Language.BN));

    static final List<DemoExpert> EXPERTS = List.of(
            new DemoExpert("01900000021", "Dr. Nusrat Jahan", "PhD in Plant Pathology",
                    "Bangladesh Agricultural Research Institute (BARI), Gazipur", true),
            new DemoExpert("01900000022", "Dr. Md. Rafiqul Islam", "MS in Entomology",
                    "Bangladesh Rice Research Institute (BRRI), Gazipur", true),
            new DemoExpert("01900000023", "Tanvir Ahmed", "MS in Agronomy",
                    "Bangladesh Agricultural University, Mymensingh", false));

    static final String OFFICER_PHONE = "01900000031";

    // ------------------------------------------------------------------ demo cases

    /** One status move: target status, note, hours after the case was submitted. */
    record Step(CaseStatus to, String note, int hoursAfter) {
    }

    record DemoCase(String key, String farmerPhone, String crop, GrowthStage stage, String description,
                    double lat, double lng, List<String> symptoms, int hoursAgo, Style style, int photos,
                    List<Step> steps) {
    }

    static final List<DemoCase> CASES = List.of(
            new DemoCase("rice-blast", "01900000011", "Rice", GrowthStage.FLOWERING,
                    "Spindle-shaped grey spots with brown edges on the leaves. Spreading quickly after the rain last week.",
                    24.5838, 90.3919, List.of("Brown or black spots on leaves"), 24 * 9, Style.SPOTS, 2,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Rice blast (Magnaporthe oryzae), confidence 92%.", 1),
                            new Step(CaseStatus.RESOLVED,
                                    "Dr. Md. Rafiqul Islam confirmed rice blast. Spray Tricyclazole 75 WP at 0.6 g/L "
                                            + "twice, 7 days apart. Do not apply extra urea now.", 20))),
            new DemoCase("potato-late-blight", "01900000012", "Potato", GrowthStage.VEGETATIVE,
                    "Dark water-soaked patches on leaves, white growth underneath after foggy mornings. Some stems are rotting.",
                    24.9617, 89.3497, List.of("Brown or black spots on leaves", "Rotting stem or roots"),
                    24 * 14, Style.BLIGHT, 2,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Late blight (Phytophthora infestans), confidence 64%. Below threshold, sent to an expert.", 1),
                            new Step(CaseStatus.UNDER_REVIEW, "Assigned to Dr. Nusrat Jahan.", 3),
                            new Step(CaseStatus.RESOLVED,
                                    "Late blight confirmed. Spray Mancozeb + Metalaxyl (Ridomil Gold) at 2 g/L every 7 days. "
                                            + "Remove and bury infected plants.", 18),
                            new Step(CaseStatus.CLOSED, "Farmer reported the field recovered after 10 days.", 24 * 11))),
            new DemoCase("tomato-leaf-curl", "01900000013", "Tomato", GrowthStage.FRUITING,
                    "Young leaves are curling upward and turning yellow. Plants look small. Many tiny white flies under the leaves.",
                    23.1050, 89.1053, List.of("Leaf curling", "Yellowing leaves", "Stunted growth"),
                    52, Style.CURL, 2,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Tomato yellow leaf curl virus, confidence 58%. Below threshold, sent to an expert.", 1),
                            new Step(CaseStatus.UNDER_REVIEW, "Assigned to Dr. Nusrat Jahan.", 4))),
            new DemoCase("wheat-blast", "01900000014", "Wheat", GrowthStage.FLOWERING,
                    "Some wheat heads turned white and empty while the rest of the plant is still green.",
                    25.6917, 89.3961, List.of("Yellowing leaves"), 30, Style.YELLOWING, 1,
                    List.of(new Step(CaseStatus.UNDER_REVIEW,
                            "Possible wheat blast in a high-risk district. Sent straight to an expert.", 2))),
            new DemoCase("rice-bacterial-blight", "01900000011", "Rice", GrowthStage.VEGETATIVE,
                    "Leaves are drying from the tip with wavy yellow edges.",
                    24.5790, 90.4005, List.of("Yellowing leaves"), 3, Style.YELLOWING, 1, List.of()),
            new DemoCase("brinjal-borer", "01900000015", "Brinjal", GrowthStage.FRUITING,
                    "Shoot tips are wilting and there are small holes in the fruits with frass coming out.",
                    23.2160, 91.3080, List.of("Holes in leaves", "Wilting"), 20, Style.HOLES, 2,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                            "AI: Brinjal shoot and fruit borer (Leucinodes orbonalis), confidence 88%. "
                                    + "Cut and destroy affected shoots; use pheromone traps.", 1))),
            new DemoCase("potato-soil-photo", "01900000012", "Potato", GrowthStage.SEEDLING,
                    "Plants are not growing well.",
                    24.9590, 89.3520, List.of("Stunted growth"), 24 * 6, Style.SOIL, 1,
                    List.of(new Step(CaseStatus.REJECTED,
                            "The photo shows only soil. Please submit a new case with clear photos of the leaves.", 5))),
            new DemoCase("jute-stem-rot", "01900000016", "Jute", GrowthStage.VEGETATIVE,
                    "Black lesions on the stem near the soil. A few plants have fallen over.",
                    23.3950, 89.6800, List.of("Rotting stem or roots", "Wilting"), 24 * 5, Style.WILT, 1,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Jute stem rot (Macrophomina phaseolina), confidence 81%.", 1),
                            new Step(CaseStatus.RESOLVED,
                                    "Confirmed stem rot. Remove affected plants, improve drainage and spray "
                                            + "Carbendazim 50 WP at 2 g/L.", 26))),
            new DemoCase("brinjal-bacterial-wilt", "01900000013", "Brinjal", GrowthStage.FLOWERING,
                    "Whole plants wilt suddenly in the afternoon although the soil is wet.",
                    23.1100, 89.1000, List.of("Wilting"), 26, Style.WILT, 1,
                    List.of(new Step(CaseStatus.UNDER_REVIEW,
                            "Sudden wilt is hard to judge from photos. Sent straight to an expert.", 2))),
            new DemoCase("rice-sheath-blight", "01900000014", "Rice", GrowthStage.MATURE,
                    "Oval greenish-grey patches on the leaf sheath near the water line.",
                    25.6950, 89.3900, List.of("Brown or black spots on leaves"), 24 * 20, Style.SPOTS, 1,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Rice sheath blight (Rhizoctonia solani), confidence 90%.", 1),
                            new Step(CaseStatus.RESOLVED,
                                    "Spray Hexaconazole 5 EC at 1 ml/L. Keep 20-25 cm between hills next season.", 6),
                            new Step(CaseStatus.CLOSED, "Treatment worked; harvest completed.", 24 * 12))),
            new DemoCase("tomato-powdery-mildew", "01900000015", "Tomato", GrowthStage.VEGETATIVE,
                    "White powder on the upper side of older leaves.",
                    23.2200, 91.3100, List.of("White powdery coating"), 6, Style.POWDER, 2, List.of()),
            new DemoCase("rice-tungro", "01900000016", "Rice", GrowthStage.SEEDLING,
                    "Seedlings are yellow-orange and much shorter than the neighbour's field.",
                    23.3900, 89.6850, List.of("Yellowing leaves", "Stunted growth"), 48, Style.YELLOWING, 1,
                    List.of(new Step(CaseStatus.AI_ANALYZED,
                                    "AI: Rice tungro virus, confidence 55%. Below threshold, sent to an expert.", 1),
                            new Step(CaseStatus.UNDER_REVIEW, "Assigned to Dr. Md. Rafiqul Islam.", 5))));

    // ------------------------------------------------------------------ wiring

    private final UserRepository userRepository;
    private final CropRepository cropRepository;
    private final SymptomRepository symptomRepository;
    private final DiseaseCaseRepository caseRepository;
    private final NotificationRepository notificationRepository;
    private final SeasonalRiskRepository forecastRepository;
    private final SeasonalRiskService forecastService;
    private final ImageStorageService imageStorage;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final String demoPassword;

    public DemoDataSeeder(UserRepository userRepository, CropRepository cropRepository,
                          SymptomRepository symptomRepository, DiseaseCaseRepository caseRepository,
                          NotificationRepository notificationRepository, SeasonalRiskRepository forecastRepository,
                          SeasonalRiskService forecastService, ImageStorageService imageStorage,
                          PasswordEncoder passwordEncoder, JdbcTemplate jdbc, TransactionTemplate tx,
                          @Value("${app.demo-data.password:}") String demoPassword) {
        this.userRepository = userRepository;
        this.cropRepository = cropRepository;
        this.symptomRepository = symptomRepository;
        this.caseRepository = caseRepository;
        this.notificationRepository = notificationRepository;
        this.forecastRepository = forecastRepository;
        this.forecastService = forecastService;
        this.imageStorage = imageStorage;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.tx = tx;
        this.demoPassword = demoPassword == null || demoPassword.isBlank() ? DEFAULT_DEMO_PASSWORD : demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (DEFAULT_DEMO_PASSWORD.equals(demoPassword)) {
            log.warn("Demo data uses the default password. Set DEMO_PASSWORD on any public deployment.");
        }
        tx.executeWithoutResult(status -> {
            int users = seedUsers();
            int cases = seedCases();
            int forecasts = seedForecasts();
            log.info("Demo data: {} users, {} cases, {} forecasts created (0 = already present).",
                    users, cases, forecasts);
        });
        ensurePhotos();
    }

    // ------------------------------------------------------------------ users

    private int seedUsers() {
        String hash = passwordEncoder.encode(demoPassword);
        int created = 0;
        for (DemoFarmer f : FARMERS) {
            if (!userRepository.existsByPhone(f.phone())) {
                Farmer farmer = new Farmer(f.name(), f.phone(), email(f.phone()), hash, f.language());
                farmer.setVillage(f.village());
                userRepository.save(farmer);
                created++;
            }
        }
        for (DemoExpert e : EXPERTS) {
            if (!userRepository.existsByPhone(e.phone())) {
                Expert expert = new Expert(e.name(), e.phone(), email(e.phone()), hash, Language.EN,
                        e.qualification(), e.institution());
                if (e.approved()) {
                    expert.approve(LocalDateTime.now().minusDays(30));
                }
                userRepository.save(expert);
                created++;
            }
        }
        if (!userRepository.existsByPhone(OFFICER_PHONE)) {
            userRepository.save(new FieldOfficer("Sumon Chandra Das", OFFICER_PHONE, email(OFFICER_PHONE), hash,
                    Language.BN, "DAE-RNG-0142"));
            created++;
        }
        return created;
    }

    private static String email(String phone) {
        return "demo" + phone.substring(phone.length() - 2) + "@demo.cdran.test";
    }

    // ------------------------------------------------------------------ cases, history, notifications

    private int seedCases() {
        boolean anyDemoCase = FARMERS.stream()
                .anyMatch(f -> !caseRepository.findTop5ByFarmerPhoneOrderByCreatedAtDesc(f.phone()).isEmpty());
        if (anyDemoCase) {
            return 0;
        }
        Map<String, Crop> crops = cropRepository.findAll().stream()
                .collect(Collectors.toMap(Crop::getNameEn, Function.identity()));
        Map<String, Symptom> symptoms = symptomRepository.findAll().stream()
                .collect(Collectors.toMap(Symptom::getNameEn, Function.identity()));
        LocalDateTime now = LocalDateTime.now();

        for (DemoCase d : CASES) {
            Farmer farmer = (Farmer) userRepository.findByPhone(d.farmerPhone()).orElseThrow();
            Crop crop = required(crops, d.crop());
            Set<Symptom> caseSymptoms = new HashSet<>();
            d.symptoms().forEach(s -> caseSymptoms.add(required(symptoms, s)));

            DiseaseCase c = new DiseaseCase(farmer, crop, d.stage(), d.description(), d.lat(), d.lng(), caseSymptoms);
            for (int i = 1; i <= d.photos(); i++) {
                c.addImage(new CaseImage(photoPath(d, i), DemoImageGenerator.WIDTH, DemoImageGenerator.HEIGHT, 250.0));
            }
            for (Step step : d.steps()) {
                c.transitionTo(step.to(), step.note());
            }
            caseRepository.saveAndFlush(c);

            // Back-date the case and its timeline so the demo shows a realistic history.
            LocalDateTime submitted = now.minusHours(d.hoursAgo());
            LocalDateTime lastChange = d.steps().isEmpty() ? submitted
                    : submitted.plusHours(d.steps().getLast().hoursAfter());
            update("UPDATE disease_cases SET created_at = ?, updated_at = ? WHERE id = ?",
                    submitted, lastChange, c.getId());
            update("UPDATE case_images SET created_at = ?, updated_at = ? WHERE case_id = ?",
                    submitted, submitted, c.getId());

            List<CaseStatusHistory> history = c.getHistory();
            for (int i = 0; i < history.size(); i++) {
                LocalDateTime at = i == 0 ? submitted : submitted.plusHours(d.steps().get(i - 1).hoursAfter());
                update("UPDATE case_status_history SET created_at = ?, updated_at = ? WHERE id = ?",
                        at, at, history.get(i).getId());
                notifyFarmer(farmer, c.getId(), history.get(i).getToStatus(), at, now);
            }
        }
        return CASES.size();
    }

    /** Same message the real CaseService sends on each status change. Older ones are already read. */
    private void notifyFarmer(User farmer, Long caseId, CaseStatus status, LocalDateTime at, LocalDateTime now) {
        String id = String.valueOf(caseId);
        Notification n = notificationRepository.saveAndFlush(new Notification(farmer, NotificationType.CASE_UPDATE,
                "notification.case." + status, id, "/farmer/cases/" + id));
        LocalDateTime readAt = at.isBefore(now.minusDays(2)) ? at.plusHours(2) : null;
        update("UPDATE notifications SET created_at = ?, updated_at = ?, read_at = ? WHERE id = ?",
                at, at, readAt, n.getId());
    }

    private void update(String sql, LocalDateTime a, LocalDateTime b, Object id) {
        jdbc.update(sql, Timestamp.valueOf(a), Timestamp.valueOf(b), id);
    }

    private void update(String sql, LocalDateTime a, LocalDateTime b, LocalDateTime c, Object id) {
        jdbc.update(sql, Timestamp.valueOf(a), Timestamp.valueOf(b), c == null ? null : Timestamp.valueOf(c), id);
    }

    private static <T> T required(Map<String, T> byName, String name) {
        T value = byName.get(name);
        if (value == null) {
            throw new IllegalStateException("Demo data needs master data '" + name + "' (seeded by Flyway)");
        }
        return value;
    }

    // ------------------------------------------------------------------ forecasts

    private int seedForecasts() {
        if (forecastRepository.count() > 0) {
            return 0;
        }
        forecastService.generateForecast("Dhaka", "Rice", Season.KHARIF_2, 0);
        forecastService.generateForecast("Rajshahi", "Potato", Season.RABI, 2);
        forecastService.generateForecast("Rangpur", "Wheat", Season.RABI, 0);
        forecastService.generateForecast("Khulna", "Rice", Season.KHARIF_1, 0);
        forecastService.generateForecast("Mymensingh", "Rice", Season.KHARIF_2, 3);
        forecastService.generateForecast("Bogura", "Potato", Season.RABI, 4);
        forecastService.generateForecast("Jashore", "Tomato", Season.RABI, 1);
        forecastService.generateForecast("Faridpur", "Jute", Season.KHARIF_1, 1);
        return 8;
    }

    // ------------------------------------------------------------------ photos

    /** Fixed file names, so a missing file can be re-drawn without touching the database. */
    static String photoPath(DemoCase d, int index) {
        return "cases/demo/" + d.key() + "-" + index + ".jpg";
    }

    private void ensurePhotos() {
        int drawn = 0;
        for (DemoCase d : CASES) {
            for (int i = 1; i <= d.photos(); i++) {
                Path file = imageStorage.resolve(photoPath(d, i));
                if (Files.exists(file)) {
                    continue;
                }
                try {
                    DemoImageGenerator.writeJpeg(file, d.style(), d.key().hashCode() * 31L + i);
                    drawn++;
                } catch (Exception | LinkageError ex) {
                    // Photos are cosmetic; never block startup because of them.
                    log.warn("Could not draw demo photo {}: {}", file, ex.toString());
                }
            }
        }
        if (drawn > 0) {
            log.info("Drew {} demo photos in {}", drawn, imageStorage.getUploadRoot());
        }
    }
}
