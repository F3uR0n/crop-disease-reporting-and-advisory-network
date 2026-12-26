package com.cdran.service;

import com.cdran.dto.KnowledgeArticleForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.KnowledgeArticle;
import com.cdran.model.entity.User;
import com.cdran.model.enums.ArticleStatus;
import com.cdran.repository.CropRepository;
import com.cdran.repository.KnowledgeArticleRepository;
import com.cdran.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Business logic for the Disease and Treatment Knowledge Base.
 * - Everyone logged in can search and read PUBLISHED articles.
 * - Experts create, edit, publish and archive articles.
 * - Confirmed diagnoses link to an article by disease name (used by CaseController).
 */
@Service
public class KnowledgeBaseService {

    private final KnowledgeArticleRepository articleRepository;
    private final CropRepository cropRepository;
    private final UserRepository userRepository;

    public KnowledgeBaseService(KnowledgeArticleRepository articleRepository,
                                CropRepository cropRepository,
                                UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.cropRepository = cropRepository;
        this.userRepository = userRepository;
    }

    // ------------------------------------------------------------ Reading (all users)

    @Transactional(readOnly = true)
    public List<KnowledgeArticle> searchPublished(Long cropId, String keyword) {
        String pattern = (keyword == null || keyword.isBlank())
                ? null
                : "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
        return articleRepository.search(ArticleStatus.PUBLISHED, cropId, pattern);
    }

    /** Farmers must never see drafts, so a non-published article is reported as "not found". */
    @Transactional(readOnly = true)
    public KnowledgeArticle getPublished(Long id) {
        KnowledgeArticle article = getAny(id);
        if (!article.isPublished()) {
            throw new ResourceNotFoundException("Article", id);
        }
        initialize(article);
        return article;
    }

    /** Link from a confirmed diagnosis to the library. Empty if no published article matches. */
    @Transactional(readOnly = true)
    public Optional<KnowledgeArticle> findPublishedForDisease(String diseaseName) {
        if (diseaseName == null || diseaseName.isBlank()) {
            return Optional.empty();
        }
        return articleRepository.findByDiseaseName(ArticleStatus.PUBLISHED, diseaseName.trim())
                .stream().findFirst();
    }

    @Transactional(readOnly = true)
    public List<Crop> allCrops() {
        return cropRepository.findAll();
    }

    // ------------------------------------------------------------ Managing (experts)

    @Transactional(readOnly = true)
    public List<KnowledgeArticle> listForManagement() {
        return articleRepository.findAllForManagement();
    }

    @Transactional(readOnly = true)
    public KnowledgeArticleForm formFor(Long id) {
        KnowledgeArticle a = getAny(id);
        KnowledgeArticleForm form = new KnowledgeArticleForm();
        form.setCropId(a.getCrop().getId());
        form.setDiseaseNameEn(a.getDiseaseNameEn());
        form.setDiseaseNameBn(a.getDiseaseNameBn());
        form.setSymptomsEn(a.getSymptomsEn());
        form.setSymptomsBn(a.getSymptomsBn());
        form.setCausesEn(a.getCausesEn());
        form.setCausesBn(a.getCausesBn());
        form.setPreventionEn(a.getPreventionEn());
        form.setPreventionBn(a.getPreventionBn());
        form.setTreatmentEn(a.getTreatmentEn());
        form.setTreatmentBn(a.getTreatmentBn());
        return form;
    }

    @Transactional
    public KnowledgeArticle create(KnowledgeArticleForm form, String expertPhone) {
        Expert author = requireExpert(expertPhone);
        if (articleRepository.existsByCropIdAndDiseaseNameEnIgnoreCase(form.getCropId(), form.getDiseaseNameEn().trim())) {
            throw new BusinessRuleException("diseaseNameEn", "knowledge.error.duplicate");
        }
        KnowledgeArticle article = new KnowledgeArticle(getCrop(form.getCropId()), author);
        applyForm(article, form);
        return articleRepository.save(article);
    }

    @Transactional
    public KnowledgeArticle update(Long id, KnowledgeArticleForm form, String expertPhone) {
        requireExpert(expertPhone);
        KnowledgeArticle article = getAny(id);
        if (articleRepository.existsByCropIdAndDiseaseNameEnIgnoreCaseAndIdNot(
                form.getCropId(), form.getDiseaseNameEn().trim(), id)) {
            throw new BusinessRuleException("diseaseNameEn", "knowledge.error.duplicate");
        }
        applyForm(article, form);
        return article; // managed entity: changes are saved when the transaction commits
    }

    @Transactional
    public void changeStatus(Long id, ArticleStatus status, String expertPhone) {
        requireExpert(expertPhone);
        getAny(id).changeStatus(status);
    }

    // ------------------------------------------------------------ Helpers

    private void applyForm(KnowledgeArticle article, KnowledgeArticleForm form) {
        article.updateContent(getCrop(form.getCropId()),
                form.getDiseaseNameEn(), form.getDiseaseNameBn(),
                form.getSymptomsEn(), form.getSymptomsBn(),
                form.getCausesEn(), form.getCausesBn(),
                form.getPreventionEn(), form.getPreventionBn(),
                form.getTreatmentEn(), form.getTreatmentBn());
    }

    private KnowledgeArticle getAny(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article", id));
    }

    private Crop getCrop(Long cropId) {
        return cropRepository.findById(cropId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop", cropId));
    }

    /** Same check as TreatmentPrescriptionService: the URL rule is backed up in the service layer. */
    private Expert requireExpert(String phone) {
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("User", phone));
        if (!(user instanceof Expert expert)) {
            throw new AccessDeniedException("Only experts may manage the knowledge base.");
        }
        return expert;
    }

    /** open-in-view is off, so lazy relations the view needs are loaded inside the transaction. */
    private static void initialize(KnowledgeArticle article) {
        article.getCrop().getNameEn();
        if (article.getAuthor() != null) {
            article.getAuthor().getFullName();
        }
    }
}
