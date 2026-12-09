package com.cdran.service;

import com.cdran.dto.FieldVerificationForm;
import com.cdran.dto.HighRiskCase;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.Admin;
import com.cdran.model.entity.ContentFlag;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.FieldOfficer;
import com.cdran.model.entity.FieldVerification;
import com.cdran.model.entity.Outbreak;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.FlagStatus;
import com.cdran.model.enums.FlagTarget;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.OutbreakStatus;
import com.cdran.repository.AdminRepository;
import com.cdran.repository.ContentFlagRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.FieldVerificationRepository;
import com.cdran.repository.OutbreakRepository;
import com.cdran.repository.UserRepository;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Feature 20 (officer side): field officers verify on-ground reports in high-risk areas.
 *
 * A case is HIGH-RISK when it is still open (not CLOSED / REJECTED), has no verdict yet, and either
 *   (a) lies within app.outbreak.radius-km of an ACTIVE outbreak centre, or
 *   (b) someone has an open content flag on it.
 * Verdicts: VERIFIED tells the farmer; SUSPICIOUS / FAKE raise a content flag so an admin decides.
 */
@Service
public class FieldVerificationService {

    private final DiseaseCaseRepository caseRepository;
    private final OutbreakRepository outbreakRepository;
    private final ContentFlagRepository flagRepository;
    private final FieldVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final NotificationService notificationService;
    private final double outbreakRadiusKm;

    public FieldVerificationService(DiseaseCaseRepository caseRepository, OutbreakRepository outbreakRepository,
                                    ContentFlagRepository flagRepository,
                                    FieldVerificationRepository verificationRepository,
                                    UserRepository userRepository, AdminRepository adminRepository,
                                    NotificationService notificationService,
                                    @Value("${app.outbreak.radius-km:10}") double outbreakRadiusKm) {
        this.caseRepository = caseRepository;
        this.outbreakRepository = outbreakRepository;
        this.flagRepository = flagRepository;
        this.verificationRepository = verificationRepository;
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.notificationService = notificationService;
        this.outbreakRadiusKm = outbreakRadiusKm;
    }

    /** The officer's work queue: unverified high-risk cases, outbreak-zone cases first (closest first). */
    @Transactional(readOnly = true)
    public List<HighRiskCase> highRiskQueue() {
        List<Outbreak> outbreaks = outbreakRepository.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE);
        Set<Long> flaggedCaseIds = openCaseFlagIds();
        Set<Long> verifiedCaseIds = verificationRepository.findVerifiedCaseIds();

        List<HighRiskCase> queue = new ArrayList<>();
        for (DiseaseCase c : caseRepository.findAllByOrderByCreatedAtDesc()) {
            if (isFinished(c) || verifiedCaseIds.contains(c.getId())) {
                continue;
            }
            HighRiskCase assessed = assess(c, outbreaks, flaggedCaseIds);
            if (assessed != null) {
                queue.add(assessed);
            }
        }
        queue.sort(Comparator.comparing(HighRiskCase::nearOutbreak).reversed()
                .thenComparing(h -> h.distanceKm() == null ? Double.MAX_VALUE : h.distanceKm()));
        return queue;
    }

    /** Case page for the officer. Only high-risk, unverified, open cases can be opened. */
    @Transactional(readOnly = true)
    public HighRiskCase getForVerification(Long caseId) {
        DiseaseCase diseaseCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", caseId));
        HighRiskCase assessed = requireVerifiable(diseaseCase);
        Hibernate.initialize(diseaseCase.getImages());
        Hibernate.initialize(diseaseCase.getSymptoms());
        return assessed;
    }

    @Transactional
    public FieldVerification verify(Long caseId, FieldVerificationForm form, String officerPhone) {
        if (!(userRepository.findByPhone(officerPhone).orElse(null) instanceof FieldOfficer officer)) {
            throw new AccessDeniedException("Only field officers may verify cases.");
        }
        DiseaseCase diseaseCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", caseId));
        requireVerifiable(diseaseCase);

        // The entity refuses a SUSPICIOUS / FAKE verdict without notes.
        FieldVerification verification = verificationRepository.save(new FieldVerification(
                diseaseCase, officer, form.getResult(), form.getNotes(), LocalDateTime.now()));

        String id = String.valueOf(caseId);
        if (verification.needsAdminReview()) {
            raiseFlagForAdmins(verification, officer);
        } else {
            notificationService.notify(diseaseCase.getFarmer(), NotificationType.CASE_UPDATE,
                    "notification.verification.VERIFIED", id, "/farmer/cases/" + id);
        }
        return verification;
    }

    @Transactional(readOnly = true)
    public List<FieldVerification> myVerifications(String officerPhone) {
        return verificationRepository.findByOfficerPhone(officerPhone);
    }

    public double getOutbreakRadiusKm() {
        return outbreakRadiusKm;
    }

    // ---------------------------------------------------------------- rules

    private HighRiskCase requireVerifiable(DiseaseCase diseaseCase) {
        if (isFinished(diseaseCase)) {
            throw new BusinessRuleException(null, "verification.error.caseClosed");
        }
        if (verificationRepository.existsByDiseaseCaseId(diseaseCase.getId())) {
            throw new BusinessRuleException(null, "verification.error.alreadyVerified");
        }
        HighRiskCase assessed = assess(diseaseCase,
                outbreakRepository.findByStatusOrderByCreatedAtDesc(OutbreakStatus.ACTIVE), openCaseFlagIds());
        if (assessed == null) {
            throw new BusinessRuleException(null, "verification.error.notHighRisk");
        }
        return assessed;
    }

    /** Returns the high-risk reason for a case, or null when the case is not high-risk. */
    HighRiskCase assess(DiseaseCase c, List<Outbreak> activeOutbreaks, Set<Long> flaggedCaseIds) {
        Outbreak nearest = null;
        double nearestKm = Double.MAX_VALUE;
        for (Outbreak o : activeOutbreaks) {
            double km = GeoDistance.km(c.getLatitude(), c.getLongitude(), o.getCenterLatitude(), o.getCenterLongitude());
            if (km <= outbreakRadiusKm && km < nearestKm) {
                nearest = o;
                nearestKm = km;
            }
        }
        boolean flagged = flaggedCaseIds.contains(c.getId());
        if (nearest == null && !flagged) {
            return null;
        }
        return new HighRiskCase(c, nearest == null ? null : nearest.getDiseaseName(),
                nearest == null ? null : Math.round(nearestKm * 10) / 10.0, flagged);
    }

    private static boolean isFinished(DiseaseCase c) {
        return c.getStatus() == CaseStatus.CLOSED || c.getStatus() == CaseStatus.REJECTED;
    }

    private Set<Long> openCaseFlagIds() {
        Set<Long> ids = new HashSet<>();
        for (FlagStatus s : List.of(FlagStatus.OPEN, FlagStatus.UNDER_REVIEW)) {
            flagRepository.findByStatusOrderByCreatedAtDesc(s).stream()
                    .filter(f -> f.getTargetType() == FlagTarget.CASE)
                    .forEach(f -> ids.add(f.getTargetId()));
        }
        return ids;
    }

    /** A negative verdict becomes a CASE flag in the admin moderation queue, and admins are notified. */
    private void raiseFlagForAdmins(FieldVerification verification, FieldOfficer officer) {
        Long caseId = verification.getDiseaseCase().getId();
        String reason = "[" + verification.getResult() + "] " + verification.getNotes();
        ContentFlag flag = new ContentFlag();
        flag.setReporter(officer);
        flag.setTargetType(FlagTarget.CASE);
        flag.setTargetId(caseId);
        flag.setReason(reason.length() > 600 ? reason.substring(0, 600) : reason);
        flag.setStatus(FlagStatus.OPEN);
        flagRepository.save(flag);

        for (Admin admin : adminRepository.findAll()) {
            notificationService.notify(admin, NotificationType.SYSTEM, "notification.verification.flagged",
                    String.valueOf(caseId), "/admin/moderation/flags");
        }
    }
}
