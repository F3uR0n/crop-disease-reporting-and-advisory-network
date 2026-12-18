package com.cdran.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link LlmChatClient} for OpenAI's Chat Completions API (POST {base-url}/chat/completions).
 * Settings come from {@link AiProperties}: AI_BASE_URL, AI_API_KEY, AI_CHAT_MODEL (see .env.example).
 * Photos are sent inline as base64 "data:" URLs, so the chat model must accept images (vision-capable).
 * The API key is only put in the Authorization header - it is never logged or shown to users.
 */
@Component
public class OpenAiChatClient implements LlmChatClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiChatClient.class);

    /** Upper limit for one answer; keeps replies short for phone screens and caps cost. */
    private static final int MAX_ANSWER_TOKENS = 900;

    private final AiProperties properties;
    private final RestClient restClient;

    public OpenAiChatClient(AiProperties properties) {
        this.properties = properties;
        int timeout = properties.timeoutSeconds() > 0 ? properties.timeoutSeconds() : 30;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(timeout));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public boolean isAvailable() {
        return properties.isConfigured() && properties.chatModel() != null && !properties.chatModel().isBlank();
    }

    @Override
    public ChatReply chat(String systemPrompt, List<ChatTurn> conversation) {
        if (!isAvailable()) {
            throw new AiServiceException("AI chat provider is not configured (AI_API_KEY / AI_CHAT_MODEL)");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.chatModel());
        body.put("messages", toMessages(systemPrompt, conversation));
        body.put("max_completion_tokens", MAX_ANSWER_TOKENS);

        CompletionResponse response;
        try {
            response = restClient.post()
                    .uri(endpoint())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(CompletionResponse.class);
        } catch (RestClientResponseException e) {
            // Status code only: the response body is not logged in case it echoes request data.
            log.warn("AI chat request failed with HTTP {}", e.getStatusCode().value());
            throw new AiServiceException("AI provider returned HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            log.warn("AI chat request failed: {}", e.getClass().getSimpleName());
            throw new AiServiceException("AI provider could not be reached", e);
        }
        return toReply(response);
    }

    private String endpoint() {
        String base = properties.baseUrl().strip();
        return (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/chat/completions";
    }

    private static List<Map<String, Object>> toMessages(String systemPrompt, List<ChatTurn> conversation) {
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        for (ChatTurn turn : conversation) {
            String role = turn.fromUser() ? "user" : "assistant";
            String text = turn.text() == null ? "" : turn.text();
            if (turn.hasImage()) {
                String dataUrl = "data:" + turn.imageMimeType() + ";base64,"
                        + Base64.getEncoder().encodeToString(turn.image());
                messages.add(Map.of("role", role, "content", List.of(
                        Map.of("type", "text", "text", text),
                        Map.of("type", "image_url", "image_url", Map.of("url", dataUrl)))));
            } else {
                messages.add(Map.of("role", role, "content", text));
            }
        }
        return messages;
    }

    private static ChatReply toReply(CompletionResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0).message() == null) {
            throw new AiServiceException("AI provider returned an empty response");
        }
        String text = response.choices().get(0).message().content();
        if (text == null || text.isBlank()) {
            throw new AiServiceException("AI provider returned an empty answer");
        }
        int tokens = response.usage() == null ? 0 : response.usage().totalTokens();
        return new ChatReply(text.strip(), tokens);
    }

    // ---- Only the parts of the provider's JSON response that we read.

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CompletionResponse(List<Choice> choices, Usage usage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usage(@JsonProperty("total_tokens") int totalTokens) {
    }
}
