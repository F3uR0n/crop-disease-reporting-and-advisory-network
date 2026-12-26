package com.cdran.service;

import com.cdran.dto.AnalyticsDTO;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.TreatmentPrescription;
import com.cdran.model.enums.CaseStatus;
import com.cdran.repository.DiagnosisFeedbackRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Figures for the admin analytics page, calculated from the stored cases, prescriptions and feedback.
 */
@Service
public class AnalyticsService {

    private static final int MONTHS_SHOWN = 6;

    private record City(String name, double latitude, double longitude) {
    }

    /** Cases only store GPS, so the region is the divisional city closest to the case. */
    private static final List<City> DIVISIONAL_CITIES = List.of(
            new City("Dhaka", 23.8103, 90.4125),
            new City("Chattogram", 22.3569, 91.7832),
            new City("Rajshahi", 24.3745, 88.6042),
            new City("Khulna", 22.8456, 89.5403),
            new City("Barishal", 22.7010, 90.3535),
            new City("Sylhet", 24.8949, 91.8687),
            new City("Rangpur", 25.7439, 89.2752),
            new City("Mymensingh", 24.7471, 90.4203));

    private final DiseaseCaseRepository caseRepository;
    private final TreatmentPrescriptionRepository prescriptionRepository;
    private final DiagnosisFeedbackRepository feedbackRepository;

    public AnalyticsService(DiseaseCaseRepository caseRepository,
                            TreatmentPrescriptionRepository prescriptionRepository,
                            DiagnosisFeedbackRepository feedbackRepository) {
        this.caseRepository = caseRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.feedbackRepository = feedbackRepository;
    }

    /** @param language "bn" or "en", for the crop names */
    @Transactional(readOnly = true)
    public AnalyticsDTO getDashboardData(String language) {
        // Rejected cases are fake, duplicate or unusable reports, so they would distort the trends.
        List<DiseaseCase> cases = caseRepository.findAll().stream()
                .filter(c -> c.getStatus() != CaseStatus.REJECTED)
                .toList();

        AnalyticsDTO dto = new AnalyticsDTO();
        dto.setTotalCases(cases.size());

        Map<String, Long> diseases = countDiseases(prescriptionRepository.findAll());
        dto.setDiseaseLabels(List.copyOf(diseases.keySet()));
        dto.setDiseaseCounts(List.copyOf(diseases.values()));

        Map<String, Long> regions = countBy(cases, c -> nearestCity(c.getLatitude(), c.getLongitude()));
        dto.setRegionLabels(List.copyOf(regions.keySet()));
        dto.setRegionCounts(List.copyOf(regions.values()));

        Map<String, Long> crops = countBy(cases, c -> c.getCrop().name(language));
        dto.setCropLabels(List.copyOf(crops.keySet()));
        dto.setCropCounts(List.copyOf(crops.values()));

        Map<String, Long> months = countMonths(cases);
        dto.setMonthLabels(List.copyOf(months.keySet()));
        dto.setMonthCounts(List.copyOf(months.values()));

        long reviewed = feedbackRepository.count();
        dto.setAiAccuracy(reviewed == 0 ? null
                : oneDecimal(feedbackRepository.countByAiWasCorrectTrue() * 100.0 / reviewed));

        OptionalDouble hours = cases.stream().filter(c -> c.hasReached(CaseStatus.RESOLVED))
                .mapToDouble(AnalyticsService::hoursToResolve).average();
        dto.setAvgExpertResponseTimeHours(hours.isPresent() ? oneDecimal(hours.getAsDouble()) : null);
        return dto;
    }

    static String nearestCity(double latitude, double longitude) {
        return DIVISIONAL_CITIES.stream()
                .min(Comparator.comparingDouble(
                        city -> GeoDistance.km(latitude, longitude, city.latitude(), city.longitude())))
                .orElseThrow().name();
    }

    /** Experts type disease names by hand, so "Rice blast" and "rice Blast" are counted together. */
    private static Map<String, Long> countDiseases(List<TreatmentPrescription> prescriptions) {
        Map<String, String> firstSpelling = new LinkedHashMap<>();
        for (TreatmentPrescription p : prescriptions) {
            firstSpelling.putIfAbsent(p.getDiseaseName().toLowerCase(Locale.ROOT), p.getDiseaseName());
        }
        return countBy(prescriptions, p -> firstSpelling.get(p.getDiseaseName().toLowerCase(Locale.ROOT)));
    }

    /** Counts per label, largest first. */
    private static <T> Map<String, Long> countBy(List<T> items, Function<T, String> label) {
        Map<String, Long> counts = items.stream().collect(Collectors.groupingBy(label, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** The last months in order, including months without any case. Labels look like "2026-12". */
    private static Map<String, Long> countMonths(List<DiseaseCase> cases) {
        Map<String, Long> counts = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = MONTHS_SHOWN - 1; i >= 0; i--) {
            counts.put(current.minusMonths(i).toString(), 0L);
        }
        for (DiseaseCase c : cases) {
            counts.computeIfPresent(YearMonth.from(c.getCreatedAt()).toString(), (month, count) -> count + 1);
        }
        return counts;
    }

    private static double hoursToResolve(DiseaseCase c) {
        return c.getHistory().stream()
                .filter(h -> h.getToStatus() == CaseStatus.RESOLVED)
                .findFirst()
                .map(h -> Duration.between(c.getCreatedAt(), h.getCreatedAt()).toMinutes() / 60.0)
                .orElseThrow();
    }

    private static double oneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
