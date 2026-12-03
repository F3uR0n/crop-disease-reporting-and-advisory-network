package com.cdran.model.entity;

import com.cdran.model.enums.ArticleStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Feature 16: domain rules of the KnowledgeArticle model (plain unit test, no Spring). */
class KnowledgeArticleTest {

    private KnowledgeArticle article(String nameBn, String symptomsBn) {
        KnowledgeArticle a = new KnowledgeArticle(new Crop("Rice", "ধান"), null);
        a.updateContent(new Crop("Rice", "ধান"), " Rice blast ", nameBn,
                "Spots", symptomsBn, "Fungus", null, "Resistant seed", null, "Fungicide", null);
        return a;
    }

    @Test
    void newArticleStartsAsDraft() {
        assertEquals(ArticleStatus.DRAFT, article(null, null).getStatus());
        assertFalse(article(null, null).isPublished());
    }

    @Test
    void textIsTrimmedAndBlankBanglaIsStoredAsNull() {
        KnowledgeArticle a = article("   ", null);
        assertEquals("Rice blast", a.getDiseaseNameEn());
        assertNull(a.getDiseaseNameBn());
    }

    @Test
    void banglaPageFallsBackToEnglishWhenNotTranslated() {
        KnowledgeArticle a = article("ব্লাস্ট", null);
        assertEquals("ব্লাস্ট", a.diseaseName("bn"));
        assertEquals("Spots", a.symptoms("bn"));      // no Bangla -> English
        assertEquals("Rice blast", a.diseaseName("en"));
        assertFalse(a.isFullyTranslated());
    }

    @Test
    void firstPublishStampsDateAndRepublishKeepsIt() {
        KnowledgeArticle a = article(null, null);
        a.changeStatus(ArticleStatus.PUBLISHED);
        var firstPublished = a.getPublishedAt();
        assertNotNull(firstPublished);
        a.changeStatus(ArticleStatus.ARCHIVED);
        a.changeStatus(ArticleStatus.PUBLISHED);
        assertEquals(firstPublished, a.getPublishedAt());
    }
}
