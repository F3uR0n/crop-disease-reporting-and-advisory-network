package com.cdran.dto;

import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

/**
 * What the user sends to the chatbot (Feature 21): a question, a crop photo, or both.
 * "At least one of the two" is checked in ChatbotService because it depends on both fields.
 */
public class ChatMessageForm {

    @Size(max = 1000, message = "{chat.validation.message.size}")
    private String message;

    private MultipartFile image;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public MultipartFile getImage() {
        return image;
    }

    public void setImage(MultipartFile image) {
        this.image = image;
    }

    public boolean hasImage() {
        return image != null && !image.isEmpty();
    }
}
