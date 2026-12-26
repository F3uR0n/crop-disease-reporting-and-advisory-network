package com.cdran.service;

import com.cdran.model.enums.CaseStatus;
import com.cdran.dto.ExpertFollowUpReviewForm;
import com.cdran.dto.FarmerFollowUpForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.CaseFollowUp;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.TreatmentPrescription;
import com.cdran.model.entity.User;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.Role;
import com.cdran.repository.CaseFollowUpRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.TreatmentPrescriptionRepository;
import com.cdran.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CaseFollowUpService {

    private final CaseFollowUpRepository followUpRepository;
    private final DiseaseCaseRepository diseaseCaseRepository;
    private final TreatmentPrescriptionRepository prescriptionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public CaseFollowUpService(CaseFollowUpRepository followUpRepository,
                               DiseaseCaseRepository diseaseCaseRepository,
                               TreatmentPrescriptionRepository prescriptionRepository,
                               UserRepository userRepository,
                               NotificationService notificationService) {
        this.followUpRepository = followUpRepository;
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<CaseFollowUp> listForFarmer(Long caseId, String farmerPhone) {
        requireFarmerOwnedCase(caseId, farmerPhone);
        return followUpRepository.findByCaseIdWithDetails(caseId);
    }

    /** For experts, who may see the follow-ups of any case. */
    @Transactional(readOnly = true)
    public List<CaseFollowUp> listForCase(Long caseId) {
        return followUpRepository.findByCaseIdWithDetails(caseId);
    }

    @Transactional
    public CaseFollowUp submit(Long caseId, FarmerFollowUpForm form, String farmerPhone) {
        DiseaseCase diseaseCase = requireFarmerOwnedCase(caseId, farmerPhone);
        TreatmentPrescription prescription = prescriptionRepository.findByDiseaseCaseId(caseId)
                .orElseThrow(() -> new BusinessRuleException(null, "followup.error.treatmentRequired"));
        CaseFollowUp followUp = followUpRepository.save(new CaseFollowUp(
                diseaseCase, form.getRecoveryOutcome(), form.getFarmerNotes()));

        notificationService.notify(prescription.getPrescribedBy(), NotificationType.FOLLOW_UP,
                "notification.followup.submitted", String.valueOf(caseId), "/expert/follow-ups");
        return followUp;
    }

    @Transactional(readOnly = true)
    public long countWaitingForReview() {
        return followUpRepository.countByReviewedAtIsNull();
    }

    @Transactional(readOnly = true)
    public List<CaseFollowUp> listForExperts() {
        return followUpRepository.findAllWithDetails();
    }

    @Transactional
    public CaseFollowUp review(Long followUpId, ExpertFollowUpReviewForm form, String expertPhone) {
        User actor = userRepository.findByPhone(expertPhone)
                .orElseThrow(() -> new ResourceNotFoundException("User", expertPhone));
        if (actor.getRole() != Role.EXPERT || !(actor instanceof Expert expert)) {
            throw new AccessDeniedException("Only experts may review follow-ups.");
        }

        CaseFollowUp followUp = followUpRepository.findById(followUpId)
                .orElseThrow(() -> new ResourceNotFoundException("Follow-up", followUpId));
        followUp.review(expert, form.isRecoveryConfirmed(), form.getExpertNotes(), LocalDateTime.now());
        CaseFollowUp saved = followUpRepository.save(followUp);

        DiseaseCase diseaseCase = followUp.getDiseaseCase();
        if (saved.isRecoveryConfirmed() && diseaseCase.getStatus().canMoveTo(CaseStatus.CLOSED)) {
            diseaseCase.transitionTo(CaseStatus.CLOSED, saved.getExpertNotes());
        }
        notificationService.notify(diseaseCase.getFarmer(), NotificationType.FOLLOW_UP,
                "notification.followup.reviewed", String.valueOf(diseaseCase.getId()),
                "/farmer/cases/" + diseaseCase.getId());
        return saved;
    }

    private DiseaseCase requireFarmerOwnedCase(Long caseId, String farmerPhone) {
        User actor = userRepository.findByPhone(farmerPhone)
                .orElseThrow(() -> new ResourceNotFoundException("User", farmerPhone));
        if (actor.getRole() != Role.FARMER || !(actor instanceof Farmer)) {
            throw new AccessDeniedException("Only farmers may submit follow-ups.");
        }
        return diseaseCaseRepository.findByIdAndFarmerPhone(caseId, farmerPhone)
                .orElseThrow(() -> new ResourceNotFoundException("Case", caseId));
    }
}
