package com.cdran;

import com.cdran.ai.AiServiceException;
import com.cdran.ai.LlmChatClient;
import com.cdran.ai.LlmChatClient.ChatReply;
import com.cdran.ai.LlmChatClient.ChatTurn;
import com.cdran.model.entity.ChatMessage;
import com.cdran.model.entity.ChatSession;
import com.cdran.model.entity.Expert;
import com.cdran.model.entity.Farmer;
import com.cdran.model.entity.FieldOfficer;
import com.cdran.model.enums.Language;
import com.cdran.model.enums.SenderType;
import com.cdran.repository.ChatMessageRepository;
import com.cdran.repository.ChatSessionRepository;
import com.cdran.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Feature 21: language choice, asking with text / photo, ownership, roles, provider failure, daily limit.
 * The AI provider is replaced by a Mockito fake, so no real API key or network is needed.
 */
@SpringBootTest
@ActiveProfiles("h2")
@TestPropertySource(properties = {"app.chat.daily-limit=2", "app.upload.dir=target/test-uploads"})
class ChatbotFlowTests {

    private static final String FARMER = "01744440001";
    private static final String OTHER_FARMER = "01744440002";
    private static final String OFFICER = "01744440003";
    private static final String EXPERT = "01744440004";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChatSessionRepository sessionRepository;
    @Autowired
    private ChatMessageRepository messageRepository;

    @MockitoBean
    private LlmChatClient chatClient;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        messageRepository.deleteAll();
        sessionRepository.deleteAll();
        saveIfMissing(new Farmer("Chat Farmer", FARMER, null, "x", Language.EN));
        saveIfMissing(new Farmer("Other Farmer", OTHER_FARMER, null, "x", Language.EN));
        saveIfMissing(new FieldOfficer("Chat Officer", OFFICER, null, "x", Language.EN, "FO-77"));
        saveIfMissing(new Expert("Chat Expert", EXPERT, null, "x", Language.EN, "Agronomy", null));
        when(chatClient.isAvailable()).thenReturn(true);
        when(chatClient.chat(anyString(), anyList())).thenReturn(new ChatReply("Remove infected leaves.", 42));
    }

    @Test
    void chatPageAsksForLanguageFirst() throws Exception {
        mvc.perform(get("/chat").with(user(FARMER).roles("FARMER")))
                .andExpect(status().isOk())
                .andExpect(view().name("chat/index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"language\"")));
    }

    @Test
    void choosingBanglaStartsConversationWithBanglaGreeting() throws Exception {
        mvc.perform(post("/chat/sessions").param("language", "BN").with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(status().is3xxRedirection());

        ChatSession session = sessionRepository.findByUserPhone(FARMER).get(0);
        assertThat(session.getLanguage()).isEqualTo(Language.BN);
        List<ChatMessage> messages = messageRepository.findBySessionId(session.getId());
        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).getSender()).isEqualTo(SenderType.BOT);
        assertThat(messages.get(0).getContent()).contains("আসসালামু আলাইকুম");
    }

    @Test
    void questionIsAnsweredInTheChosenLanguageAndStored() throws Exception {
        Long id = startSession(FARMER, "FARMER", "BN");

        mvc.perform(multipart("/chat/sessions/{id}/messages", id).param("message", "My rice leaves have brown spots")
                        .with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(chatClient).chat(prompt.capture(), anyList());
        assertThat(prompt.getValue()).contains("Always reply in Bangla");
        List<ChatMessage> messages = messageRepository.findBySessionId(id);
        assertThat(messages).extracting(ChatMessage::getSender)
                .containsExactly(SenderType.BOT, SenderType.USER, SenderType.BOT);
        assertThat(messages.get(2).getContent()).isEqualTo("Remove infected leaves.");
        assertThat(messages.get(2).getTokensUsed()).isEqualTo(42);
        assertThat(sessionRepository.findById(id).orElseThrow().getTitle()).isEqualTo("My rice leaves have brown spots");
    }

    @SuppressWarnings("unchecked")
    @Test
    void photoIsSentToTheModelAndSaved() throws Exception {
        Long id = startSession(FARMER, "FARMER", "EN");
        MockMultipartFile photo = new MockMultipartFile("image", "leaf.png", "image/png", TestImages.png(TestImages.sharp(500, 400)));

        mvc.perform(multipart("/chat/sessions/{id}/messages", id).file(photo)
                        .with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(status().is3xxRedirection());

        ArgumentCaptor<List<ChatTurn>> turns = ArgumentCaptor.forClass(List.class);
        verify(chatClient).chat(anyString(), turns.capture());
        ChatTurn last = turns.getValue().get(turns.getValue().size() - 1);
        assertThat(last.hasImage()).isTrue();
        assertThat(last.imageMimeType()).isEqualTo("image/jpeg"); // PNG is converted to a small JPEG
        ChatMessage question = messageRepository.findBySessionId(id).get(1);
        assertThat(question.getImagePath()).startsWith("chat/");
        assertThat(Files.exists(Path.of("target/test-uploads").resolve(question.getImagePath()))).isTrue();
    }

    @Test
    void fieldOfficerCanUseTheChatbot() throws Exception {
        Long id = startSession(OFFICER, "FIELD_OFFICER", "EN");

        mvc.perform(get("/chat/sessions/{id}", id).with(user(OFFICER).roles("FIELD_OFFICER")))
                .andExpect(status().isOk())
                .andExpect(view().name("chat/session"));
    }

    @Test
    void expertCannotUseTheChatbot() throws Exception {
        mvc.perform(get("/chat").with(user(EXPERT).roles("EXPERT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void otherFarmerCannotOpenSomeoneElsesConversation() throws Exception {
        Long id = startSession(FARMER, "FARMER", "EN");

        mvc.perform(get("/chat/sessions/{id}", id).with(user(OTHER_FARMER).roles("FARMER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void providerFailureShowsFriendlyErrorAndStoresNothing() throws Exception {
        Long id = startSession(FARMER, "FARMER", "EN");
        when(chatClient.chat(anyString(), anyList())).thenThrow(new AiServiceException("down"));

        mvc.perform(multipart("/chat/sessions/{id}/messages", id).param("message", "Help")
                        .with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("errorMessage", "chat.error.unavailable"));

        assertThat(messageRepository.findBySessionId(id)).hasSize(1); // only the greeting
    }

    @Test
    void emptyQuestionIsRejectedWithoutCallingTheModel() throws Exception {
        Long id = startSession(FARMER, "FARMER", "EN");

        mvc.perform(multipart("/chat/sessions/{id}/messages", id).param("message", "   ")
                        .with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(flash().attribute("errorMessage", "chat.error.empty"));

        verify(chatClient, never()).chat(anyString(), any());
    }

    @Test
    void dailyLimitIsEnforced() throws Exception {
        Long id = startSession(FARMER, "FARMER", "EN");
        for (int i = 0; i < 2; i++) {
            mvc.perform(multipart("/chat/sessions/{id}/messages", id).param("message", "Question " + i)
                    .with(csrf()).with(user(FARMER).roles("FARMER")));
        }

        mvc.perform(multipart("/chat/sessions/{id}/messages", id).param("message", "One more")
                        .with(csrf()).with(user(FARMER).roles("FARMER")))
                .andExpect(flash().attribute("errorMessage", "chat.error.dailyLimit"));
    }

    private Long startSession(String phone, String role, String language) throws Exception {
        mvc.perform(post("/chat/sessions").param("language", language).with(csrf()).with(user(phone).roles(role)));
        return sessionRepository.findByUserPhone(phone).get(0).getId();
    }

    private void saveIfMissing(com.cdran.model.entity.User user) {
        if (!userRepository.existsByPhone(user.getPhone())) {
            userRepository.save(user);
        }
    }
}
