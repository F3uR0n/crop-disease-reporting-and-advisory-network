package com.cdran.controller;

import com.cdran.dto.KnowledgeArticleForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.ArticleStatus;
import com.cdran.service.KnowledgeBaseService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * CONTROLLER - Feature 16: Disease and Treatment Knowledge Base.
 * /knowledge/**         : any logged-in user reads published articles (SecurityConfig: anyRequest().authenticated()).
 * /expert/knowledge/**  : experts manage articles (SecurityConfig: /expert/** hasRole EXPERT).
 * Only coordinates request -> service -> view; the rules live in KnowledgeBaseService and KnowledgeArticle.
 */
@Controller
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    // ---------------------------------------------------------------- Library (all users)

    @GetMapping("/knowledge")
    public String library(@RequestParam(required = false) Long cropId,
                          @RequestParam(required = false) String q,
                          Model model) {
        model.addAttribute("articles", knowledgeBaseService.searchPublished(cropId, q));
        model.addAttribute("crops", knowledgeBaseService.allCrops());
        model.addAttribute("selectedCropId", cropId);
        model.addAttribute("query", q);
        return "knowledge/list";
    }

    @GetMapping("/knowledge/{id}")
    public String article(@PathVariable Long id, Model model) {
        model.addAttribute("article", knowledgeBaseService.getPublished(id));
        return "knowledge/detail";
    }

    // ---------------------------------------------------------------- Management (experts)

    @GetMapping("/expert/knowledge")
    public String manage(Model model) {
        model.addAttribute("articles", knowledgeBaseService.listForManagement());
        model.addAttribute("statuses", ArticleStatus.values());
        return "knowledge/manage";
    }

    @GetMapping("/expert/knowledge/new")
    public String newForm(Model model) {
        model.addAttribute("form", new KnowledgeArticleForm());
        return showForm(model, null);
    }

    @PostMapping("/expert/knowledge")
    public String create(@Valid @ModelAttribute("form") KnowledgeArticleForm form, BindingResult bindingResult,
                         Principal principal, Model model, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(model, null);
        }
        try {
            knowledgeBaseService.create(form, principal.getName());
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), ex.getMessageKey());
            return showForm(model, null);
        }
        redirect.addFlashAttribute("successKey", "knowledge.saved");
        return "redirect:/expert/knowledge";
    }

    @GetMapping("/expert/knowledge/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", knowledgeBaseService.formFor(id));
        return showForm(model, id);
    }

    @PostMapping("/expert/knowledge/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") KnowledgeArticleForm form,
                         BindingResult bindingResult, Principal principal, Model model, RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return showForm(model, id);
        }
        try {
            knowledgeBaseService.update(id, form, principal.getName());
        } catch (BusinessRuleException ex) {
            bindingResult.rejectValue(ex.getField(), ex.getMessageKey());
            return showForm(model, id);
        }
        redirect.addFlashAttribute("successKey", "knowledge.saved");
        return "redirect:/expert/knowledge";
    }

    /** Publish, archive or move back to draft. */
    @PostMapping("/expert/knowledge/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam ArticleStatus status,
                               Principal principal, RedirectAttributes redirect) {
        knowledgeBaseService.changeStatus(id, status, principal.getName());
        redirect.addFlashAttribute("successKey", "knowledge.statusChanged");
        return "redirect:/expert/knowledge";
    }

    /** articleId == null means "create", otherwise "edit". */
    private String showForm(Model model, Long articleId) {
        model.addAttribute("articleId", articleId);
        model.addAttribute("crops", knowledgeBaseService.allCrops());
        return "knowledge/form";
    }
}
