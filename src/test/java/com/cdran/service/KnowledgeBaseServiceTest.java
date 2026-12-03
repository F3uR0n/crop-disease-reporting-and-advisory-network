package com.cdran.service;

import com.cdran.dto.KnowledgeArticleForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.Crop;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.KnowledgeArticle;
import com.cdran.model.enums.ArticleStatus;
import com.cdran.model.enums.Language;
import com.cdran.repository.CropRepository;
import com.cdran.repository.KnowledgeArticleRepository;
import com.cdran.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Feature 16: service rules, with repositories mocked (no database). */
class KnowledgeBaseServiceTest {

    private KnowledgeArticleRepository articles;
    private CropRepository crops;
    private UserRepository users;
    private KnowledgeBaseService service;
    private final Expert expert = new Expert("Dr. Expert", "01900000021", null, "hash", Language.EN, "PhD", "BARI");

    @BeforeEach
    void setUp() {
        articles = mock(KnowledgeArticleRepository.class);
        crops = mock(CropRepository.class);
        users = mock(UserRepository.class);
        service = new KnowledgeBaseService(articles, crops, users);
        when(crops.findById(1L)).thenReturn(Optional.of(new Crop("Rice", "ধান")));
        when(users.findByPhone("01900000021")).thenReturn(Optional.of(expert));
        when(articles.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private KnowledgeArticleForm validForm() {
        KnowledgeArticleForm f = new KnowledgeArticleForm();
        f.setCropId(1L);
        f.setDiseaseNameEn("Rice blast");
        f.setSymptomsEn("Spots");
        f.setCausesEn("Fungus");
        f.setPreventionEn("Resistant seed");
        f.setTreatmentEn("Fungicide");
        return f;
    }

    @Test
    void expertCreatesDraftArticle() {
        KnowledgeArticle saved = service.create(validForm(), "01900000021");
        assertEquals(ArticleStatus.DRAFT, saved.getStatus());
        assertSame(expert, saved.getAuthor());
    }

    @Test
    void duplicateDiseaseForSameCropIsRejected() {
        when(articles.existsByCropIdAndDiseaseNameEnIgnoreCase(1L, "Rice blast")).thenReturn(true);
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.create(validForm(), "01900000021"));
        assertEquals("knowledge.error.duplicate", ex.getMessageKey());
        verify(articles, never()).save(any());
    }

    @Test
    void nonExpertCannotCreate() {
        when(users.findByPhone("01900000011"))
                .thenReturn(Optional.of(new Farmer("Farmer", "01900000011", null, "hash", Language.BN)));
        assertThrows(AccessDeniedException.class, () -> service.create(validForm(), "01900000011"));
    }

    @Test
    void draftIsHiddenFromReaders() {
        KnowledgeArticle draft = new KnowledgeArticle(new Crop("Rice", "ধান"), expert);
        when(articles.findById(5L)).thenReturn(Optional.of(draft));
        assertThrows(ResourceNotFoundException.class, () -> service.getPublished(5L));
    }

    @Test
    void searchLowercasesKeywordAndTreatsBlankAsNoFilter() {
        service.searchPublished(null, "  Blast ");
        verify(articles).search(ArticleStatus.PUBLISHED, null, "%blast%");
        service.searchPublished(1L, "   ");
        verify(articles).search(ArticleStatus.PUBLISHED, 1L, null);
    }

    @Test
    void diagnosisLinkIgnoresBlankDiseaseName() {
        assertTrue(service.findPublishedForDisease(" ").isEmpty());
        verify(articles, never()).findByDiseaseName(any(), anyString());
    }
}
