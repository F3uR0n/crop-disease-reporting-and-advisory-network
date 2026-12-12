package com.cdran.service;

import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.ReviewDecision;
import com.cdran.repository.DiseaseCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class ExpertReviewQueueService {

    private final DiseaseCaseRepository diseaseCaseRepository;
    private final NotificationService notificationService;

    public ExpertReviewQueueService(DiseaseCaseRepository diseaseCaseRepository,
                                    NotificationService notificationService) {
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<DiseaseCase> getReviewQueue(Expert expert) {
        return diseaseCaseRepository.findAll().stream()
                .filter(c -> c.getStatus() != CaseStatus.RESOLVED)
                .sorted(Comparator
                        .comparingInt((DiseaseCase c) -> queuePriority(c.getStatus()))
                        .thenComparing(c -> c.getId() != null ? c.getId() : Long.MAX_VALUE))
                .toList();
    }

    @Transactional
    public DiseaseCase startOrClaimReview(Long caseId, Expert expert) {
        DiseaseCase diseaseCase = findCase(caseId);
        if (diseaseCase.getStatus() == CaseStatus.RESOLVED) {
            throw new BusinessRuleException("Resolved cases cannot be re-opened for review.");
        }
        if (diseaseCase.getStatus() != CaseStatus.UNDER_REVIEW
                && diseaseCase.getStatus().canMoveTo(CaseStatus.UNDER_REVIEW)) {
            diseaseCase.transitionTo(CaseStatus.UNDER_REVIEW,
                    "Assigned to expert " + expert.getFullName() + " for review");
        }
        DiseaseCase saved = diseaseCaseRepository.save(diseaseCase);
        notifyFarmer(saved, "Case #" + saved.getId() + " is under review by " + expert.getFullName());
        return saved;
    }

    @Transactional
    public DiseaseCase recordReviewDecision(Long caseId,
                                            Expert expert,
                                            ReviewDecision decision,
                                            String correctedLabel,
                                            String notes) {
        if (decision == null) {
            throw new BusinessRuleException("Review decision is required.");
        }
        if (decision == ReviewDecision.CORRECTED
                && (correctedLabel == null || correctedLabel.isBlank())) {
            throw new BusinessRuleException("Corrected diagnosis label is required when correcting a diagnosis.");
        }

        DiseaseCase diseaseCase = findCase(caseId);
        if (diseaseCase.getStatus() != CaseStatus.UNDER_REVIEW
                && diseaseCase.getStatus().canMoveTo(CaseStatus.UNDER_REVIEW)) {
            diseaseCase.transitionTo(CaseStatus.UNDER_REVIEW,
                    "Reviewed by expert " + expert.getFullName());
        }

        String summary = buildHistoryNote(expert, decision, correctedLabel, notes);
        if (diseaseCase.getStatus() == CaseStatus.UNDER_REVIEW) {
            diseaseCase.getHistory().add(
                    new com.cdran.model.entity.CaseStatusHistory(
                            diseaseCase, CaseStatus.UNDER_REVIEW, CaseStatus.UNDER_REVIEW, summary));
        }

        DiseaseCase saved = diseaseCaseRepository.save(diseaseCase);
        notifyFarmer(saved, summary);
        return saved;
    }

    private int queuePriority(CaseStatus status) {
        return status == CaseStatus.UNDER_REVIEW ? 1 : 0;
    }

    private String buildHistoryNote(Expert expert,
                                    ReviewDecision decision,
                                    String correctedLabel,
                                    String notes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Expert ").append(expert.getFullName())
          .append(" marked diagnosis as ").append(decision.name());
        if (decision == ReviewDecision.CORRECTED && correctedLabel != null && !correctedLabel.isBlank()) {
            sb.append(" (label: ").append(correctedLabel.trim()).append(")");
        }
        if (notes != null && !notes.isBlank()) {
            sb.append(" — ").append(notes.trim());
        }
        return sb.toString();
    }

    private void notifyFarmer(DiseaseCase diseaseCase, String detail) {
        if (diseaseCase.getFarmer() != null) {
            notificationService.notify(
                    diseaseCase.getFarmer(),
                    NotificationType.CASE_STATUS,
                    "notification.case.reviewed",
                    detail,
                    "/cases/" + diseaseCase.getId()
            );
        }
    }

    private DiseaseCase findCase(Long caseId) {
        return diseaseCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("DiseaseCase", caseId));
    }
}
