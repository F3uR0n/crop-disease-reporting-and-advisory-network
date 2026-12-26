package com.cdran.model.entity;

import com.cdran.model.enums.ArticleStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * MODEL - one knowledge-base article describes one disease of one crop.
 * English text is required; Bangla is optional and falls back to English.
 * Domain rules (status changes, language fallback) live here, not in the controller or the view.
 */
@Entity
@Table(name = "knowledge_articles")
public class KnowledgeArticle extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_id", nullable = false)
    private Crop crop;

    /** Expert who first wrote the article; null for the starter articles that come with the application. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Expert author;

    @Column(name = "disease_name_en", nullable = false, length = 160)
    private String diseaseNameEn;
    @Column(name = "disease_name_bn", length = 160)
    private String diseaseNameBn;

    @Column(name = "symptoms_en", nullable = false, length = 1000)
    private String symptomsEn;
    @Column(name = "symptoms_bn", length = 1000)
    private String symptomsBn;

    @Column(name = "causes_en", nullable = false, length = 1000)
    private String causesEn;
    @Column(name = "causes_bn", length = 1000)
    private String causesBn;

    @Column(name = "prevention_en", nullable = false, length = 1000)
    private String preventionEn;
    @Column(name = "prevention_bn", length = 1000)
    private String preventionBn;

    @Column(name = "treatment_en", nullable = false, length = 1000)
    private String treatmentEn;
    @Column(name = "treatment_bn", length = 1000)
    private String treatmentBn;

    // Project convention for enum columns: STRING stored in a VARCHAR column (see User.java).
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ArticleStatus status = ArticleStatus.DRAFT;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    protected KnowledgeArticle() {
        // for JPA
    }

    /** New articles always start as DRAFT so an expert can review them before farmers see them. */
    public KnowledgeArticle(Crop crop, Expert author) {
        this.crop = crop;
        this.author = author;
        this.status = ArticleStatus.DRAFT;
    }

    /** Replaces the text content. Blank Bangla fields are stored as null (= "not translated yet"). */
    public void updateContent(Crop crop,
                              String diseaseNameEn, String diseaseNameBn,
                              String symptomsEn, String symptomsBn,
                              String causesEn, String causesBn,
                              String preventionEn, String preventionBn,
                              String treatmentEn, String treatmentBn) {
        this.crop = crop;
        this.diseaseNameEn = diseaseNameEn.trim();
        this.diseaseNameBn = blankToNull(diseaseNameBn);
        this.symptomsEn = symptomsEn.trim();
        this.symptomsBn = blankToNull(symptomsBn);
        this.causesEn = causesEn.trim();
        this.causesBn = blankToNull(causesBn);
        this.preventionEn = preventionEn.trim();
        this.preventionBn = blankToNull(preventionBn);
        this.treatmentEn = treatmentEn.trim();
        this.treatmentBn = blankToNull(treatmentBn);
    }

    /** Status rule: the first publish stamps publishedAt; it is kept if the article is re-published later. */
    public void changeStatus(ArticleStatus newStatus) {
        if (newStatus == ArticleStatus.PUBLISHED && publishedAt == null) {
            publishedAt = LocalDateTime.now();
        }
        this.status = newStatus;
    }

    public boolean isPublished() {
        return status == ArticleStatus.PUBLISHED;
    }

    /** True when every Bangla field is filled in; shown as a badge on the expert's list. */
    public boolean isFullyTranslated() {
        return diseaseNameBn != null && symptomsBn != null && causesBn != null
                && preventionBn != null && treatmentBn != null;
    }

    // ---- Language-aware getters. Views call e.g. article.symptoms(#locale.language), like Crop.name(...)

    public String diseaseName(String language) { return pick(language, diseaseNameEn, diseaseNameBn); }
    public String symptoms(String language)    { return pick(language, symptomsEn, symptomsBn); }
    public String causes(String language)      { return pick(language, causesEn, causesBn); }
    public String prevention(String language)  { return pick(language, preventionEn, preventionBn); }
    public String treatment(String language)   { return pick(language, treatmentEn, treatmentBn); }

    private static String pick(String language, String en, String bn) {
        return "bn".equals(language) && bn != null ? bn : en;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public Crop getCrop() { return crop; }
    public Expert getAuthor() { return author; }
    public String getDiseaseNameEn() { return diseaseNameEn; }
    public String getDiseaseNameBn() { return diseaseNameBn; }
    public String getSymptomsEn() { return symptomsEn; }
    public String getSymptomsBn() { return symptomsBn; }
    public String getCausesEn() { return causesEn; }
    public String getCausesBn() { return causesBn; }
    public String getPreventionEn() { return preventionEn; }
    public String getPreventionBn() { return preventionBn; }
    public String getTreatmentEn() { return treatmentEn; }
    public String getTreatmentBn() { return treatmentBn; }
    public ArticleStatus getStatus() { return status; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
}
