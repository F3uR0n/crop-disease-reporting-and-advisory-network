package com.cdran.service;

import com.cdran.dto.DuplicateCandidate;
import com.cdran.dto.FlagReviewItem;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.AdminActionLog;
import com.cdran.model.entity.ContentFlag;
import com.cdran.model.entity.DiseaseCase;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.User;
import com.cdran.model.enums.AccountStatus;
import com.cdran.model.enums.AdminActionType;
import com.cdran.model.enums.CaseStatus;
import com.cdran.model.enums.FlagStatus;
import com.cdran.model.enums.FlagTarget;
import com.cdran.model.enums.NotificationType;
import com.cdran.model.enums.Role;
import com.cdran.repository.AdminActionLogRepository;
import com.cdran.repository.ContentFlagRepository;
import com.cdran.repository.DiseaseCaseRepository;
import com.cdran.repository.ForumAnswerRepository;
import com.cdran.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Feature 20 (admin side): expert approval, flagged-content moderation, duplicate / fake report handling.
 * Every state-changing method writes one AdminActionLog row, so the audit trail is complete.
 * Re-uses existing services instead of duplicating rules:
 * CaseService.changeStatus (case state machine + farmer notification) and ForumService.hidePost.
 */
@Service
public class ModerationService {

    private static final int AUDIT_LOG_SIZE = 100;

    private final UserRepository userRepository;
    private final ContentFlagRepository flagRepository;
    private final DiseaseCaseRepository caseRepository;
    private final ForumAnswerRepository answerRepository;
    private final AdminActionLogRepository logRepository;
    private final CaseService caseService;
    private final ForumService forumService;
    private final NotificationService notificationService;
    private final long duplicateWindowHours;
    private final double duplicateRadiusKm;

    public ModerationService(UserRepository userRepository, ContentFlagRepository flagRepository,
                             DiseaseCaseRepository caseRepository, ForumAnswerRepository answerRepository,
                             AdminActionLogRepository logRepository, CaseService caseService,
                             ForumService forumService, NotificationService notificationService,
                             @Value("${app.moderation.duplicate-window-hours:48}") long duplicateWindowHours,
                             @Value("${app.moderation.duplicate-radius-km:1}") double duplicateRadiusKm) {
        this.userRepository = userRepository;
        this.flagRepository = flagRepository;
        this.caseRepository = caseRepository;
        this.answerRepository = answerRepository;
        this.logRepository = logRepository;
        this.caseService = caseService;
        this.forumService = forumService;
        this.notificationService = notificationService;
        this.duplicateWindowHours = duplicateWindowHours;
        this.duplicateRadiusKm = duplicateRadiusKm;
    }

    // ---------------------------------------------------------------- expert approval

    @Transactional(readOnly = true)
    public List<Expert> pendingExperts() {
        return userRepository.findByStatus(AccountStatus.PENDING_APPROVAL).stream()
                .filter(Expert.class::isInstance)
                .map(Expert.class::cast)
                .sorted(Comparator.comparing(Expert::getCreatedAt))
                .toList();
    }

    @Transactional
    public void approveExpert(Long expertId, String note, String adminPhone) {
        User admin = requireAdmin(adminPhone);
        Expert expert = requirePendingExpert(expertId);
        expert.approve(LocalDateTime.now());
        notificationService.notify(expert, NotificationType.SYSTEM, "notification.expert.approved", null, "/dashboard");
        log(admin, AdminActionType.EXPERT_APPROVED, FlagTarget.USER, expertId, note);
    }

    /** Rejected experts are SUSPENDED, so Spring Security keeps refusing their login. */
    @Transactional
    public void rejectExpert(Long expertId, String note, String adminPhone) {
        User admin = requireAdmin(adminPhone);
        Expert expert = requirePendingExpert(expertId);
        expert.setStatus(AccountStatus.SUSPENDED);
        log(admin, AdminActionType.EXPERT_REJECTED, FlagTarget.USER, expertId, note);
    }

    // ---------------------------------------------------------------- flagged content

    /** Open and under-review flags, newest first, with a link to the flagged item. */
    @Transactional(readOnly = true)
    public List<FlagReviewItem> reviewQueue() {
        List<ContentFlag> flags = new ArrayList<>(flagRepository.findByStatusOrderByCreatedAtDesc(FlagStatus.OPEN));
        flags.addAll(flagRepository.findByStatusOrderByCreatedAtDesc(FlagStatus.UNDER_REVIEW));
        flags.sort(Comparator.comparing(ContentFlag::getCreatedAt).reversed());
        return flags.stream()
                .map(f -> new FlagReviewItem(f, f.getReporter().getFullName(), linkFor(f)))
                .toList();
    }

    /**
     * Accept the flag and act on the target:
     * CASE -> reject the case as fake, FORUM_POST -> hide it, USER -> suspend the account,
     * FORUM_ANSWER -> recorded only (the forum has no hide-answer operation).
     */
    @Transactional
    public void takeAction(Long flagId, String note, String adminPhone) {
        User admin = requireAdmin(adminPhone);
        ContentFlag flag = requireOpenFlag(flagId);
        Long targetId = flag.getTargetId();
        String summary;
        switch (flag.getTargetType()) {
            case CASE -> {
                rejectCase(targetId, "Rejected by admin as fake report");
                log(admin, AdminActionType.CASE_REJECTED_FAKE, FlagTarget.CASE, targetId, note);
                summary = "Case rejected as fake";
            }
            case FORUM_POST -> {
                forumService.hidePost(targetId, adminPhone);
                log(admin, AdminActionType.POST_HIDDEN, FlagTarget.FORUM_POST, targetId, note);
                summary = "Post hidden";
            }
            case USER -> {
                suspendUser(targetId);
                log(admin, AdminActionType.USER_SUSPENDED, FlagTarget.USER, targetId, note);
                summary = "User suspended";
            }
            default -> summary = "Reviewed";
        }
        flag.resolve(admin, note == null || note.isBlank() ? summary : summary + ": " + note.trim());
        log(admin, AdminActionType.FLAG_ACTION_TAKEN, flag.getTargetType(), flagId, summary);
    }

    @Transactional
    public void dismissFlag(Long flagId, String note, String adminPhone) {
        User admin = requireAdmin(adminPhone);
        ContentFlag flag = requireOpenFlag(flagId);
        flag.dismiss(admin);
        log(admin, AdminActionType.FLAG_DISMISSED, flag.getTargetType(), flagId, note);
    }

    // ---------------------------------------------------------------- duplicate reports

    /**
     * Cases that look like the same report sent twice: same farmer AND same crop, submitted within
     * app.moderation.duplicate-window-hours (default 48 h) and within app.moderation.duplicate-radius-km
     * (default 1 km) of the previous report. Rejected cases are ignored.
     */
    @Transactional(readOnly = true)
    public List<DuplicateCandidate> duplicateCandidates() {
        Map<String, List<DiseaseCase>> groups = new LinkedHashMap<>();
        for (DiseaseCase c : caseRepository.findAllByOrderByCreatedAtDesc()) {
            if (c.getStatus() != CaseStatus.REJECTED) {
                groups.computeIfAbsent(c.getFarmer().getId() + ":" + c.getCrop().getId(), k -> new ArrayList<>()).add(c);
            }
        }
        List<DuplicateCandidate> result = new ArrayList<>();
        for (List<DiseaseCase> group : groups.values()) {
            group.sort(Comparator.comparing(DiseaseCase::getCreatedAt).thenComparing(DiseaseCase::getId));
            for (int i = 1; i < group.size(); i++) {
                DuplicateCandidate pair = pairIfDuplicate(group.get(i - 1), group.get(i));
                if (pair != null) {
                    result.add(pair);
                }
            }
        }
        result.sort(Comparator.comparing((DuplicateCandidate d) -> d.duplicate().getCreatedAt()).reversed());
        return result;
    }

    @Transactional
    public void markDuplicate(Long duplicateId, Long originalId, String adminPhone) {
        User admin = requireAdmin(adminPhone);
        DiseaseCase original = caseRepository.findById(originalId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", originalId));
        DiseaseCase duplicate = caseRepository.findById(duplicateId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", duplicateId));
        if (duplicateId.equals(originalId) || original.getStatus() == CaseStatus.REJECTED
                || pairIfDuplicate(original, duplicate) == null) {
            throw new BusinessRuleException(null, "moderation.error.notDuplicate");
        }
        rejectCase(duplicateId, "Duplicate of case #" + originalId);
        log(admin, AdminActionType.CASE_REJECTED_DUPLICATE, FlagTarget.CASE, duplicateId,
                "Duplicate of case #" + originalId);
    }

    // ---------------------------------------------------------------- audit log

    @Transactional(readOnly = true)
    public List<AdminActionLog> recentActions() {
        return logRepository.findRecent(PageRequest.of(0, AUDIT_LOG_SIZE));
    }

    // ---------------------------------------------------------------- helpers

    /** Returns the pair if {@code later} repeats {@code earlier}, else null. Order is by submission time. */
    DuplicateCandidate pairIfDuplicate(DiseaseCase earlier, DiseaseCase later) {
        if (!earlier.getFarmer().getId().equals(later.getFarmer().getId())
                || !earlier.getCrop().getId().equals(later.getCrop().getId())) {
            return null;
        }
        long hours = Math.abs(Duration.between(earlier.getCreatedAt(), later.getCreatedAt()).toHours());
        double km = GeoDistance.km(earlier.getLatitude(), earlier.getLongitude(),
                later.getLatitude(), later.getLongitude());
        if (hours > duplicateWindowHours || km > duplicateRadiusKm) {
            return null;
        }
        return new DuplicateCandidate(earlier, later, hours, Math.round(km * 100) / 100.0);
    }

    /** Uses the case state machine: only SUBMITTED and UNDER_REVIEW cases may become REJECTED. */
    private void rejectCase(Long caseId, String reason) {
        DiseaseCase diseaseCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case", caseId));
        if (!diseaseCase.getStatus().canMoveTo(CaseStatus.REJECTED)) {
            throw new BusinessRuleException(null, "moderation.error.cannotReject");
        }
        caseService.changeStatus(caseId, CaseStatus.REJECTED, reason);
    }

    private void suspendUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (user.getRole() == Role.ADMIN) {
            throw new BusinessRuleException(null, "moderation.error.cannotSuspendAdmin");
        }
        user.setStatus(AccountStatus.SUSPENDED);
    }

    private String linkFor(ContentFlag flag) {
        Long id = flag.getTargetId();
        return switch (flag.getTargetType()) {
            case CASE -> "/admin/cases/" + id;
            case FORUM_POST -> "/forum/posts/" + id;
            case FORUM_ANSWER -> answerRepository.findById(id)
                    .map(a -> "/forum/posts/" + a.getPost().getId())
                    .orElse(null);
            case USER -> null;
        };
    }

    private Expert requirePendingExpert(Long expertId) {
        if (!(userRepository.findById(expertId).orElse(null) instanceof Expert expert)) {
            throw new ResourceNotFoundException("Expert", expertId);
        }
        if (expert.getStatus() != AccountStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException(null, "moderation.error.notPending");
        }
        return expert;
    }

    private ContentFlag requireOpenFlag(Long flagId) {
        ContentFlag flag = flagRepository.findById(flagId)
                .orElseThrow(() -> new ResourceNotFoundException("Flag", flagId));
        if (flag.getStatus() != FlagStatus.OPEN && flag.getStatus() != FlagStatus.UNDER_REVIEW) {
            throw new BusinessRuleException(null, "moderation.error.flagClosed");
        }
        return flag;
    }

    /** Defence in depth: SecurityConfig already guards /admin/**, the service checks the role again. */
    private User requireAdmin(String phone) {
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("User", phone));
        if (user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only admins may moderate.");
        }
        return user;
    }

    private void log(User admin, AdminActionType action, FlagTarget targetType, Long targetId, String details) {
        String clean = details == null || details.isBlank() ? null : details.trim();
        logRepository.save(new AdminActionLog(admin, action, targetType, targetId, clean));
    }
}
