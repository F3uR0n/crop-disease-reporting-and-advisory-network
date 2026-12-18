package com.cdran.service;

import com.cdran.ai.AiServiceException;
import com.cdran.ai.LlmChatClient;
import com.cdran.ai.LlmChatClient.ChatReply;
import com.cdran.ai.LlmChatClient.ChatTurn;
import com.cdran.dto.ChatMessageForm;
import com.cdran.exception.BusinessRuleException;
import com.cdran.exception.ResourceNotFoundException;
import com.cdran.model.entity.ChatMessage;
import com.cdran.model.entity.ChatSession;
import com.cdran.model.entity.Farm;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.KnowledgeArticle;
import com.cdran.model.entity.User;
import com.cdran.model.enums.ArticleStatus;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.Role;
import com.cdran.model.enums.SenderType;
import com.cdran.repository.ChatMessageRepository;
import com.cdran.repository.ChatSessionRepository;
import com.cdran.repository.FarmRepository;
import com.cdran.repository.KnowledgeArticleRepository;
import com.cdran.repository.UserRepository;
import com.cdran.service.ChatImageService.ChatImage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Business logic for Feature 21 (Advisory Chatbot) for farmers and field officers.
 * <ol>
 *   <li>A conversation starts with the user choosing English or Bangla; the bot then answers only in that language.</li>
 *   <li>Each question (text and/or crop photo) is sent to the AI with a system prompt built from the user's
 *       crops and the best-matching published knowledge-base articles, so answers are grounded in our content.</li>
 *   <li>Guardrails: no invented pesticide doses, suggest reporting a case for new diseases, daily message limit.</li>
 * </ol>
 * The slow AI call runs OUTSIDE a database transaction, so a 30-second wait never holds a DB connection.
 */
@Service
public class ChatbotService {

    private static final int MAX_ARTICLES = 3;
    private static final int MAX_KEYWORDS = 8;
    private static final int ARTICLE_FIELD_CHARS = 400;

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final FarmRepository farmRepository;
    private final KnowledgeArticleRepository articleRepository;
    private final ImageStorageService imageStorageService;
    private final ChatImageService chatImageService;
    private final LlmChatClient chatClient;
    private final MessageSource messageSource;
    private final TransactionTemplate readTransaction;
    private final TransactionTemplate writeTransaction;
    private final int dailyLimit;
    private final int historySize;

    public ChatbotService(ChatSessionRepository sessionRepository,
                          ChatMessageRepository messageRepository,
                          UserRepository userRepository,
                          FarmRepository farmRepository,
                          KnowledgeArticleRepository articleRepository,
                          ImageStorageService imageStorageService,
                          ChatImageService chatImageService,
                          LlmChatClient chatClient,
                          MessageSource messageSource,
                          PlatformTransactionManager transactionManager,
                          @Value("${app.chat.daily-limit:30}") int dailyLimit,
                          @Value("${app.chat.history-size:10}") int historySize) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
        this.articleRepository = articleRepository;
        this.imageStorageService = imageStorageService;
        this.chatImageService = chatImageService;
        this.chatClient = chatClient;
        this.messageSource = messageSource;
        this.readTransaction = new TransactionTemplate(transactionManager);
        this.readTransaction.setReadOnly(true);
        this.writeTransaction = new TransactionTemplate(transactionManager);
        this.dailyLimit = dailyLimit;
        this.historySize = historySize;
    }

    // ------------------------------------------------------------ Conversations

    @Transactional(readOnly = true)
    public List<ChatSession> listSessions(String phone) {
        requireChatUser(phone);
        return sessionRepository.findByUserPhone(phone);
    }

    /** Step 1 of every conversation: the user picks a language; the bot greets them in it. */
    @Transactional
    public ChatSession startSession(String phone, Language language) {
        if (language == null) {
            throw new BusinessRuleException("language", "chat.error.languageRequired");
        }
        User user = requireChatUser(phone);
        ChatSession session = sessionRepository.save(new ChatSession(user, language));
        String greeting = messageSource.getMessage("chat.greeting." + user.getRole().name(), null,
                localeOf(language));
        messageRepository.save(session.addMessage(SenderType.BOT, greeting, null, 0));
        return session;
    }

    /** Another user's conversation is reported as "not found", so ids cannot be probed. */
    @Transactional(readOnly = true)
    public ChatSession getSession(Long sessionId, String phone) {
        requireChatUser(phone);
        return findOwnedSession(sessionId, phone);
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> listMessages(Long sessionId, String phone) {
        getSession(sessionId, phone);
        return messageRepository.findBySessionId(sessionId);
    }

    public boolean isAssistantAvailable() {
        return chatClient.isAvailable();
    }

    @Transactional(readOnly = true)
    public long remainingToday(String phone) {
        return Math.max(0, dailyLimit - sentToday(phone));
    }

    // ------------------------------------------------------------ Asking a question

    /**
     * Sends the user's question (and optional photo) to the AI and stores both question and answer.
     * Nothing is stored when the AI fails, so the user can simply try again.
     */
    public ChatMessage ask(Long sessionId, String phone, ChatMessageForm form) {
        String text = form.getMessage() == null ? "" : form.getMessage().strip();
        if (text.isEmpty() && !form.hasImage()) {
            throw new BusinessRuleException("message", "chat.error.empty");
        }
        ChatImage image = form.hasImage() ? chatImageService.prepare(form.getImage()) : null;
        if (!chatClient.isAvailable()) {
            throw new BusinessRuleException(null, "chat.error.notConfigured");
        }

        PreparedRequest request = readTransaction.execute(status -> prepare(sessionId, phone, text, image));

        ChatReply reply;
        try {
            reply = chatClient.chat(request.systemPrompt(), request.conversation());
        } catch (AiServiceException e) {
            throw new BusinessRuleException(null, "chat.error.unavailable");
        }

        String imagePath = image == null ? null : imageStorageService.store(image.bytes(), image.extension(), "chat");
        try {
            return writeTransaction.execute(status -> {
                ChatSession session = findOwnedSession(sessionId, phone);
                messageRepository.save(session.addMessage(SenderType.USER, text, imagePath, 0));
                ChatMessage answer = messageRepository.save(
                        session.addMessage(SenderType.BOT, reply.text(), null, reply.tokensUsed()));
                sessionRepository.save(session);
                return answer;
            });
        } catch (RuntimeException e) {
            if (imagePath != null) {
                imageStorageService.delete(imagePath);
            }
            throw e;
        }
    }

    private PreparedRequest prepare(Long sessionId, String phone, String text, ChatImage image) {
        User user = requireChatUser(phone);
        ChatSession session = findOwnedSession(sessionId, phone);
        if (sentToday(phone) >= dailyLimit) {
            throw new BusinessRuleException(null, "chat.error.dailyLimit");
        }
        Language language = session.getLanguage();

        List<ChatTurn> conversation = new ArrayList<>();
        for (ChatMessage previous : recentMessages(sessionId)) {
            if (previous.isFromBot()) {
                conversation.add(ChatTurn.bot(previous.getContent()));
            } else {
                String earlier = previous.getContent() == null ? "" : previous.getContent();
                conversation.add(ChatTurn.user(previous.getImagePath() == null ? earlier : earlier + " [photo sent]"));
            }
        }
        String question = text.isEmpty()
                ? messageSource.getMessage("chat.photoOnlyQuestion", null, localeOf(language))
                : text;
        conversation.add(image == null
                ? ChatTurn.user(question)
                : ChatTurn.userWithImage(question, image.bytes(), image.mimeType()));

        String prompt = buildSystemPrompt(user, language, findArticles(text));
        return new PreparedRequest(prompt, conversation);
    }

    // ------------------------------------------------------------ Prompt building (grounding + guardrails)

    String buildSystemPrompt(User user, Language language, List<KnowledgeArticle> articles) {
        String lang = language == Language.BN ? "bn" : "en";
        StringBuilder p = new StringBuilder();
        p.append("You are \"Krishi Sahayak\", the crop advisory assistant of the Crop Disease Reporting & Advisory ")
         .append("Network in Bangladesh.\n");
        if (user.getRole() == Role.FIELD_OFFICER) {
            p.append("You are talking with a government field officer who verifies crop disease reports and ")
             .append("advises farmers. You may use technical terms.\n");
        } else {
            p.append("You are talking with a farmer. Use simple, friendly words a farmer understands.\n");
        }
        p.append("\nLANGUAGE: Always reply in ")
         .append(language == Language.BN ? "Bangla (Bengali script, বাংলা)" : "English")
         .append(", even if the user writes in another language.\n");
        p.append("""

                SCOPE: crops, plant diseases, pests, soil, fertiliser, irrigation, weather risk, harvest and storage.
                Politely decline unrelated topics.

                PHOTOS: when a photo is attached, describe the visible symptoms, name the most likely problem(s)
                and say how sure you are. If the photo is unclear or not a plant, ask for a clear close-up of the
                affected leaf or stem in daylight.

                SAFETY RULES:
                - Never invent pesticide, fungicide or fertiliser doses. Give a dose only if it is written in the
                  knowledge-base articles below; otherwise tell the user to follow the product label or ask the
                  local Upazila Agriculture Office (DAE).
                - If it may be a new or serious disease, advise submitting a case in this app ("Report a problem")
                  so an expert can review it.
                - If you are not sure, say so. Do not guess with confidence.

                STYLE: plain text only (no markdown headings, tables or bold), short paragraphs or numbered steps,
                at most about 200 words.
                """);

        if (user instanceof Farmer farmer) {
            String crops = farmerCrops(farmer, lang);
            if (!crops.isEmpty()) {
                p.append("\nTHE FARMER'S FARMS AND CROPS:\n").append(crops);
            }
        }

        if (!articles.isEmpty()) {
            p.append("\nKNOWLEDGE BASE ARTICLES (verified by our experts; prefer these and mention the title you use):\n");
            for (KnowledgeArticle a : articles) {
                p.append("- Title: ").append(a.diseaseName(lang))
                 .append(" (crop: ").append(a.getCrop().name(lang)).append(")\n")
                 .append("  Symptoms: ").append(shorten(a.symptoms(lang))).append('\n')
                 .append("  Prevention: ").append(shorten(a.prevention(lang))).append('\n')
                 .append("  Treatment: ").append(shorten(a.treatment(lang))).append('\n');
            }
        }
        return p.toString();
    }

    private String farmerCrops(Farmer farmer, String lang) {
        StringBuilder out = new StringBuilder();
        for (Farm farm : farmRepository.findByFarmer(farmer)) {
            String crops = farm.getCurrentCrops().stream()
                    .map(c -> c.name(lang))
                    .sorted()
                    .collect(Collectors.joining(", "));
            out.append("- ").append(farm.getFarmName());
            if (farm.getLocation() != null && !farm.getLocation().isBlank()) {
                out.append(" (").append(farm.getLocation()).append(')');
            }
            out.append(": ").append(crops.isEmpty() ? "no crops listed" : crops).append('\n');
        }
        return out.toString();
    }

    /** Keyword search over published articles (EN and BN fields): the top matches ground the answer. */
    List<KnowledgeArticle> findArticles(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        Set<String> keywords = new LinkedHashSet<>();
        for (String word : question.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{M}\\p{N}]+")) {
            if (word.codePointCount(0, word.length()) >= 3) {
                keywords.add(word);
            }
            if (keywords.size() == MAX_KEYWORDS) {
                break;
            }
        }
        Map<Long, KnowledgeArticle> found = new LinkedHashMap<>();
        for (String word : keywords) {
            for (KnowledgeArticle a : articleRepository.search(ArticleStatus.PUBLISHED, null, "%" + word + "%")) {
                found.putIfAbsent(a.getId(), a);
                if (found.size() == MAX_ARTICLES) {
                    return new ArrayList<>(found.values());
                }
            }
        }
        return new ArrayList<>(found.values());
    }

    // ------------------------------------------------------------ Helpers

    private List<ChatMessage> recentMessages(Long sessionId) {
        List<ChatMessage> newestFirst = new ArrayList<>(
                messageRepository.findRecent(sessionId, PageRequest.of(0, historySize)));
        Collections.reverse(newestFirst);
        return newestFirst;
    }

    private long sentToday(String phone) {
        return messageRepository.countSentSince(phone, SenderType.USER, LocalDate.now().atStartOfDay());
    }

    private ChatSession findOwnedSession(Long sessionId, String phone) {
        return sessionRepository.findByIdWithUser(sessionId)
                .filter(s -> s.isOwnedBy(phone))
                .orElseThrow(() -> new ResourceNotFoundException("Chat", sessionId));
    }

    /** Only farmers and field officers use the assistant (Feature 21 scope). */
    private User requireChatUser(String phone) {
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("User", phone));
        if (user.getRole() != Role.FARMER && user.getRole() != Role.FIELD_OFFICER) {
            throw new AccessDeniedException("Only farmers and field officers may use the chatbot.");
        }
        return user;
    }

    private static Locale localeOf(Language language) {
        return language == Language.BN ? Locale.forLanguageTag("bn") : Locale.ENGLISH;
    }

    private static String shorten(String text) {
        if (text == null) {
            return "-";
        }
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() > ARTICLE_FIELD_CHARS ? flat.substring(0, ARTICLE_FIELD_CHARS) + "…" : flat;
    }

    private record PreparedRequest(String systemPrompt, List<ChatTurn> conversation) {
    }
}
