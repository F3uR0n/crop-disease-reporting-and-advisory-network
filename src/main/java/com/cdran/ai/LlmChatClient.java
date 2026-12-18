package com.cdran.ai;

import java.util.List;

/**
 * Contract for the advisory chatbot's language model (Feature 21).
 * ChatbotService depends on this interface only (Strategy pattern): the provider (OpenAI today)
 * can be swapped, and tests use a fake, without touching the service or controller.
 */
public interface LlmChatClient {

    /**
     * @param systemPrompt rules + context (language, user's crops, knowledge-base articles)
     * @param conversation previous turns and the new question, oldest first; the last one is the user's question
     * @return the model's answer; never null - throw {@link AiServiceException} on any provider failure
     */
    ChatReply chat(String systemPrompt, List<ChatTurn> conversation);

    /** False when no API key is set, so the page can show "assistant not available" instead of failing. */
    boolean isAvailable();

    /** One message sent to the model. Only the newest user turn carries a photo (keeps requests small). */
    record ChatTurn(boolean fromUser, String text, byte[] image, String imageMimeType) {

        public static ChatTurn user(String text) {
            return new ChatTurn(true, text, null, null);
        }

        public static ChatTurn bot(String text) {
            return new ChatTurn(false, text, null, null);
        }

        public static ChatTurn userWithImage(String text, byte[] image, String mimeType) {
            return new ChatTurn(true, text, image, mimeType);
        }

        public boolean hasImage() {
            return image != null && image.length > 0;
        }
    }

    /** The model's answer and how many tokens it cost. */
    record ChatReply(String text, int tokensUsed) {
    }
}
