package com.cdran.controller;

import com.cdran.dto.ChatMessageForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.model.enums.Language;
import com.cdran.service.ChatbotService;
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
 * Feature 21: Advisory chatbot for farmers and field officers.
 * GET  /chat                         - language choice + past conversations
 * POST /chat/sessions                - start a conversation in the chosen language
 * GET  /chat/sessions/{id}           - the conversation
 * POST /chat/sessions/{id}/messages  - ask a question (text and/or photo)
 * Who may use it (farmer / field officer) and ownership are enforced in ChatbotService.
 */
@Controller
public class ChatController {

    private final ChatbotService chatbotService;

    public ChatController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @GetMapping("/chat")
    public String index(Principal principal, Model model) {
        model.addAttribute("sessions", chatbotService.listSessions(principal.getName()));
        model.addAttribute("languages", Language.values());
        model.addAttribute("assistantAvailable", chatbotService.isAssistantAvailable());
        return "chat/index";
    }

    @PostMapping("/chat/sessions")
    public String start(@RequestParam("language") Language language, Principal principal) {
        Long id = chatbotService.startSession(principal.getName(), language).getId();
        return "redirect:/chat/sessions/" + id;
    }

    @GetMapping("/chat/sessions/{id}")
    public String conversation(@PathVariable Long id, Principal principal, Model model) {
        ChatMessageForm form = new ChatMessageForm();
        form.setMessage((String) model.getAttribute("draft")); // keep the typed question after an error
        model.addAttribute("form", form);
        return showConversation(id, principal.getName(), model);
    }

    @PostMapping("/chat/sessions/{id}/messages")
    public String ask(@PathVariable Long id,
                      @Valid @ModelAttribute("form") ChatMessageForm form,
                      BindingResult bindingResult,
                      Principal principal,
                      Model model,
                      RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return showConversation(id, principal.getName(), model);
        }
        try {
            chatbotService.ask(id, principal.getName(), form);
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessageKey());
            redirectAttributes.addFlashAttribute("draft", form.getMessage());
        }
        return "redirect:/chat/sessions/" + id + "#latest";
    }

    private String showConversation(Long id, String phone, Model model) {
        model.addAttribute("chatSession", chatbotService.getSession(id, phone));
        model.addAttribute("messages", chatbotService.listMessages(id, phone));
        model.addAttribute("sessions", chatbotService.listSessions(phone));
        model.addAttribute("remainingToday", chatbotService.remainingToday(phone));
        model.addAttribute("assistantAvailable", chatbotService.isAssistantAvailable());
        return "chat/session";
    }
}
