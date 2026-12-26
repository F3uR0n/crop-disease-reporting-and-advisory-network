package com.cdran.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.ReviewDecision;
import com.cdran.repository.DiseaseCaseRepository;

@Service
public class ExpertReviewQueueService {

    private final DiseaseCaseRepository diseaseCaseRepository;
    private final NotificationService notificationService;
    private final ExpertWorkloadService expertWorkloadService;

    public ExpertReviewQueueService(DiseaseCaseRepository diseaseCaseRepository,
                                    NotificationService notificationService,
                                    ExpertWorkloadService expertWorkloadService) {
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.notificationService = notificationService;
        this.expertWorkloadService = expertWorkloadService;
    }

    @Transactional(readOnly = true)
    public List<DiseaseCase> getReviewQueue(Expert expert) {
        return diseaseCaseRepository.findAll().stream()
                .filter(c -> c.getStatus() != CaseStatus.RESOLVED
                        && c.getStatus() != CaseStatus.CLOSED
                        && c.getStatus() != CaseStatus.REJECTED)
                .sorted(Comparator
                        .comparingInt((DiseaseCase c) -> c.getStatus() == CaseStatus.UNDER_REVIEW ? 1 : 0)
                        .thenComparing(c -> c.getId() != null ? c.getId() : Long.MAX_VALUE))
                .toList();
    }

    @Transactional
    public DiseaseCase startOrClaimReview(Long caseId, Expert expert) {
        DiseaseCase diseaseCase = findCase(caseId);

        // Workload balancing: pick the least-loaded expert if none is assigned.
        if (diseaseCase.getAssignedExpert() == null) {
            Expert assigned = expertWorkloadService.pickLeastLoadedExpert()
                    .orElse(expert);
            diseaseCase.setAssignedExpert(assigned);
        }

        Expert assignedExpert = diseaseCase.getAssignedExpert();
        if (diseaseCase.getStatus() != CaseStatus.UNDER_REVIEW) {
            diseaseCase.transitionTo(CaseStatus.UNDER_REVIEW,
                    "Assigned to expert " + assignedExpert.getFullName() + " for review");
        }
        DiseaseCase saved = diseaseCaseRepository.save(diseaseCase);
        notifyFarmer(saved, "notification.case.UNDER_REVIEW");
        return saved;
    }

    @Transactional
    public DiseaseCase recordReviewDecision(Long caseId,
                                            Expert expert,
                                            ReviewDecision decision,
                                            String correctedLabel,
                                            String notes) {
        if (decision == null) {
            throw new BusinessRuleException(null, "expert.queue.error.decisionRequired");
        }
        if (decision == ReviewDecision.CORRECTED
                && (correctedLabel == null || correctedLabel.isBlank())) {
            throw new BusinessRuleException(null, "expert.queue.error.correctedLabelRequired");
        }

        DiseaseCase diseaseCase = findCase(caseId);
        String summary = buildHistoryNote(expert, decision, correctedLabel, notes);

        if (diseaseCase.getStatus() != CaseStatus.UNDER_REVIEW) {
            diseaseCase.transitionTo(CaseStatus.UNDER_REVIEW, summary);
        } else {
            diseaseCase.addHistoryNote(summary);
        }

        DiseaseCase saved = diseaseCaseRepository.save(diseaseCase);
        notifyFarmer(saved, "notification.case.reviewNote");
        return saved;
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
            sb.append(" - ").append(notes.trim());
        }
        return sb.toString();
    }

    private void notifyFarmer(DiseaseCase diseaseCase, String messageKey) {
        if (diseaseCase.getFarmer() != null) {
            notificationService.notify(
                    diseaseCase.getFarmer(),
                    NotificationType.CASE_UPDATE,
                    messageKey,
                    String.valueOf(diseaseCase.getId()),
                    "/farmer/cases/" + diseaseCase.getId()
            );
        }
    }

    private DiseaseCase findCase(Long caseId) {
        return diseaseCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("DiseaseCase", caseId));
    }
}