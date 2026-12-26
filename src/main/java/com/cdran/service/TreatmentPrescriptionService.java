package com.cdran.service;

import com.cdran.model.enums.CaseStatus;
import com.cdran.model.entity.CaseEscalation;
import com.cdran.repository.CaseEscalationRepository;
import com.cdran.dto.TreatmentPrescriptionForm;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.entity.TreatmentPrescription;
import com.cdran.model.entity.User;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.OutbreakStatus;
import com.cdran.model.enums.Role;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import com.cdran.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class TreatmentPrescriptionService {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final TreatmentPrescriptionRepository prescriptionRepository;
    private final DiseaseCaseRepository diseaseCaseRepository;
    private final OutbreakRepository outbreakRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final CaseEscalationRepository escalationRepository;
    private final int minimumCases;
    private final double radiusKm;
    private final int windowDays;

    public TreatmentPrescriptionService(
            TreatmentPrescriptionRepository prescriptionRepository,
            DiseaseCaseRepository diseaseCaseRepository,
            OutbreakRepository outbreakRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            CaseEscalationRepository escalationRepository,
            @Value("${app.outbreak.minimum-cases:3}") int minimumCases,
            @Value("${app.outbreak.radius-km:10}") double radiusKm,
            @Value("${app.outbreak.window-days:30}") int windowDays) {
        this.prescriptionRepository = prescriptionRepository;
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.outbreakRepository = outbreakRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.escalationRepository = escalationRepository;
        this.minimumCases = minimumCases;
        this.radiusKm = radiusKm;
        this.windowDays = windowDays;
    }

    @Transactional(readOnly = true)
    public List<DiseaseCase> listCasesForExperts() {
        return diseaseCaseRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<TreatmentPrescription> findForCase(Long caseId) {
        return prescriptionRepository.findByDiseaseCaseId(caseId);
    }

    @Transactional
    public TreatmentPrescription prescribe(Long caseId, TreatmentPrescriptionForm form, String expertPhone) {
        User actor = userRepository.findByPhone(expertPhone)
                .orElseThrow(() -> new ResourceNotFoundException("User", expertPhone));
        if (actor.getRole() != Role.EXPERT || !(actor instanceof Expert expert)) {
            throw new AccessDeniedException("Only experts may prescribe treatment.");
        }

        DiseaseCase diseaseCase = diseaseCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", caseId));
        TreatmentPrescription prescription = prescriptionRepository.findByDiseaseCaseId(caseId)
                .orElseGet(TreatmentPrescription::create);
        prescription.prescribe(diseaseCase, expert, form.getDiseaseName(), form.getTreatmentType(),
                form.getProductOrMethod(), form.getDosage(), form.getSchedule(), form.getPrecautions());
        TreatmentPrescription saved = prescriptionRepository.save(prescription);
        resolve(diseaseCase, saved);

        notificationService.notify(diseaseCase.getFarmer(), NotificationType.CASE_UPDATE,
                "notification.treatment.prescribed", String.valueOf(caseId), "/farmer/cases/" + caseId);
        detectOutbreak(saved);
        return saved;
    }

    /**
     * The prescription is the expert's final answer, so an open case becomes RESOLVED and its open
     * escalations are done. Updating the prescription of a finished case does not change its status.
     */
    private void resolve(DiseaseCase diseaseCase, TreatmentPrescription prescription) {
        if (diseaseCase.getStatus() == CaseStatus.SUBMITTED) {
            diseaseCase.transitionTo(CaseStatus.UNDER_REVIEW, null);
        }
        if (diseaseCase.getStatus().canMoveTo(CaseStatus.RESOLVED)) {
            diseaseCase.transitionTo(CaseStatus.RESOLVED, prescription.getPrescribedBy().getFullName()
                    + ": " + prescription.getDiseaseName());
        }
        escalationRepository.findByDiseaseCaseIdAndResolvedFalse(diseaseCase.getId())
                .forEach(CaseEscalation::markResolved);
    }

    @Transactional(readOnly = true)
    public List<Outbreak> activeOutbreaks() {
        return outbreakRepository.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE);
    }

    int detectOutbreak(TreatmentPrescription trigger) {
        LocalDateTime since = LocalDateTime.now().minusDays(windowDays);
        List<TreatmentPrescription> confirmed = prescriptionRepository
                .findConfirmedCasesForDiseaseSince(trigger.getDiseaseName(), since);
        DiseaseCase anchorCase = trigger.getDiseaseCase();
        List<TreatmentPrescription> nearby = new ArrayList<>();
        for (TreatmentPrescription candidate : confirmed) {
            DiseaseCase candidateCase = candidate.getDiseaseCase();
            if (distanceKm(anchorCase.getLatitude(), anchorCase.getLongitude(),
                    candidateCase.getLatitude(), candidateCase.getLongitude()) <= radiusKm) {
                nearby.add(candidate);
            }
        }
        if (nearby.size() < minimumCases) {
            return nearby.size();
        }

        List<Outbreak> activeOutbreaks = outbreakRepository
                .findByDiseaseNameIgnoreCaseAndStatus(trigger.getDiseaseName(), OutbreakStatus.ACTIVE);
        Outbreak outbreak = activeOutbreaks.stream()
                .filter(existing -> distanceKm(existing.getCenterLatitude(), existing.getCenterLongitude(),
                        anchorCase.getLatitude(), anchorCase.getLongitude()) <= radiusKm)
                .findFirst()
                .orElse(null);

        if (outbreak == null) {
            outbreak = outbreakRepository.save(new Outbreak(trigger.getDiseaseName(),
                    roundCoordinate(anchorCase.getLatitude()), roundCoordinate(anchorCase.getLongitude()),
                    nearby.size()));
            Set<String> notifiedFarmers = new HashSet<>();
            for (TreatmentPrescription confirmedCase : nearby) {
                var farmer = confirmedCase.getDiseaseCase().getFarmer();
                if (notifiedFarmers.add(farmer.getPhone())) {
                    notificationService.notify(farmer, NotificationType.OUTBREAK_ALERT,
                            "notification.outbreak.detected", trigger.getDiseaseName(), "/outbreaks");
                }
            }
        } else {
            outbreak.updateConfirmedCaseCount(nearby.size());
            outbreakRepository.save(outbreak);
        }
        return nearby.size();
    }

    private static double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
        double latitudeDistance = Math.toRadians(latitude2 - latitude1);
        double longitudeDistance = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(latitudeDistance / 2) * Math.sin(latitudeDistance / 2)
                + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
                * Math.sin(longitudeDistance / 2) * Math.sin(longitudeDistance / 2);
        double boundedA = Math.min(1, Math.max(0, a));
        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(boundedA), Math.sqrt(1 - boundedA));
    }

    private static double roundCoordinate(double coordinate) {
        return Math.round(coordinate * 100) / 100.0;
    }

    public double getRadiusKm() {
        return radiusKm;
    }

    public int getWindowDays() {
        return windowDays;
    }
}
