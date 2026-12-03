package com.cdran.repository;

import com.cdran.model.entity.KnowledgeArticle;
import com.cdran.model.enums.ArticleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/** Data access for Feature 16. No business rules here - those are in KnowledgeBaseService. */
public interface KnowledgeArticleRepository extends JpaRepository<KnowledgeArticle, Long> {

    /**
     * Search used by the public library page.
     * cropId == null means "all crops"; pattern == null means "no keyword".
     * pattern must already be lower-case and wrapped in % (the service does that).
     */
    @Query("select a from KnowledgeArticle a join fetch a.crop "
            + "where a.status = :status "
            + "and (:cropId is null or a.crop.id = :cropId) "
            + "and (:pattern is null "
            + "     or lower(a.diseaseNameEn) like :pattern or lower(a.diseaseNameBn) like :pattern "
            + "     or lower(a.symptomsEn) like :pattern or lower(a.symptomsBn) like :pattern) "
            + "order by a.diseaseNameEn")
    List<KnowledgeArticle> search(@Param("status") ArticleStatus status,
                                  @Param("cropId") Long cropId,
                                  @Param("pattern") String pattern);

    /** Expert management list: every article, newest change first. */
    @Query("select a from KnowledgeArticle a join fetch a.crop join fetch a.author order by a.updatedAt desc")
    List<KnowledgeArticle> findAllForManagement();

    /** Used to link a confirmed diagnosis (free-text disease name) to an article, in either language. */
    @Query("select a from KnowledgeArticle a "
            + "where a.status = :status "
            + "and (lower(a.diseaseNameEn) = lower(:name) or lower(a.diseaseNameBn) = lower(:name))")
    List<KnowledgeArticle> findByDiseaseName(@Param("status") ArticleStatus status, @Param("name") String name);

    /** Duplicate check for the unique key (crop_id, disease_name_en). */
    boolean existsByCropIdAndDiseaseNameEnIgnoreCase(Long cropId, String diseaseNameEn);

    boolean existsByCropIdAndDiseaseNameEnIgnoreCaseAndIdNot(Long cropId, String diseaseNameEn, Long id);
}
