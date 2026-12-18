package com.cdran.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.enums.AccountStatus;
import com.cdran.model.enums.CaseStatus;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.UserRepository;

/**
 * Feature: Expert Workload Balancing.
 * Picks the least-loaded active expert whose open case count is below maxActiveCases.
 */
@Service
public class ExpertWorkloadService {

    /** Statuses that count as "open" for workload. */
    public static final List<CaseStatus> OPEN_STATUSES =
            List.of(CaseStatus.SUBMITTED, CaseStatus.AI_ANALYZED, CaseStatus.UNDER_REVIEW);

    private final DiseaseCaseRepository diseaseCaseRepository;
    private final UserRepository userRepository;

    public ExpertWorkloadService(DiseaseCaseRepository diseaseCaseRepository,
                                 UserRepository userRepository) {
        this.diseaseCaseRepository = diseaseCaseRepository;
        this.userRepository = userRepository;
    }

    /** All active experts, sorted by open case count ascending (least loaded first). */
    @Transactional(readOnly = true)
    public List<Expert> expertsByLeastLoaded() {
        return userRepository.findByStatus(AccountStatus.ACTIVE).stream()
                .filter(u -> u instanceof Expert)
                .map(u -> (Expert) u)
                .sorted(Comparator
                        .comparingLong(this::openCaseCount)
                        .thenComparing(Expert::getId))
                .toList();
    }

    /** Open case count for one expert. */
    @Transactional(readOnly = true)
    public long openCaseCount(Expert expert) {
        return diseaseCaseRepository.countByAssignedExpertAndStatusIn(expert, OPEN_STATUSES);
    }

    /** True if the expert is active and has spare capacity. */
    @Transactional(readOnly = true)
    public boolean isAvailable(Expert expert) {
        if (expert == null || expert.getStatus() != AccountStatus.ACTIVE) {
            return false;
        }
        return openCaseCount(expert) < expert.getMaxActiveCases();
    }

    /** Pick the least-loaded expert that is under the cap. Empty if nobody is available. */
    @Transactional(readOnly = true)
    public Optional<Expert> pickLeastLoadedExpert() {
        return expertsByLeastLoaded().stream()
                .filter(this::isAvailable)
                .findFirst();
    }

    /** Auto-assign an unassigned open case to the least-loaded available expert. */
    @Transactional
    public Optional<Expert> autoAssignIfUnassigned(Long caseId) {
        DiseaseCase diseaseCase = diseaseCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("DiseaseCase", caseId));

        if (diseaseCase.getAssignedExpert() != null) {
            return Optional.of(diseaseCase.getAssignedExpert());
        }
        if (!OPEN_STATUSES.contains(diseaseCase.getStatus())) {
            return Optional.empty();
        }

        Optional<Expert> picked = pickLeastLoadedExpert();
        picked.ifPresent(expert -> {
            diseaseCase.setAssignedExpert(expert);
            diseaseCaseRepository.save(diseaseCase);
        });
        return picked;
    }

    /** Admin manual assign (can override the current expert). */
    @Transactional
    public DiseaseCase assignCase(Long caseId, Expert expert) {
        DiseaseCase diseaseCase = diseaseCaseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("DiseaseCase", caseId));
        diseaseCase.setAssignedExpert(expert);
        return diseaseCaseRepository.save(diseaseCase);
    }

    /** Open cases with no assigned expert — shown on the admin workload page. */
    @Transactional(readOnly = true)
    public List<DiseaseCase> unassignedOpenCases() {
        return diseaseCaseRepository.findByAssignedExpertIsNullAndStatusIn(OPEN_STATUSES);
    }

    /** All open cases, for the workload table's reassign dropdowns. */
    @Transactional(readOnly = true)
    public List<DiseaseCase> allOpenCases() {
        return diseaseCaseRepository.findByStatusIn(OPEN_STATUSES);
    }
}