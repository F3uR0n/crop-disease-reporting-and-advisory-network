package com.cdran.model.entity;

import com.cdran.model.enums.Language;
import com.cdran.model.enums.SenderType;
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
 * One conversation with the advisory chatbot (Feature 21).
 * The user picks the language once when the conversation starts; every bot answer uses that language.
 * Owner is a {@link User} (farmer or field officer), not only a Farmer, because officers use the chatbot too.
 */
@Entity
@Table(name = "chat_sessions")
public class ChatSession extends BaseEntity {

    /** Shown in the conversation list until the user asks the first question. */
    public static final int TITLE_MAX = 120;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 5)
    private Language language;

    @Column(length = TITLE_MAX)
    private String title;

    @Column(name = "last_message_at", nullable = false)
    private LocalDateTime lastMessageAt;

    protected ChatSession() {
        // for JPA
    }

    public ChatSession(User user, Language language) {
        this.user = user;
        this.language = language;
        this.lastMessageAt = LocalDateTime.now();
    }

    /**
     * Creates the next message of this conversation (the caller saves it).
     * The first question the user asks becomes the conversation title.
     */
    public ChatMessage addMessage(SenderType sender, String text, String imagePath, int tokensUsed) {
        if (sender == SenderType.USER && title == null) {
            String source = text == null || text.isBlank() ? "Photo" : text.strip();
            title = source.length() > TITLE_MAX ? source.substring(0, TITLE_MAX - 1) + "…" : source;
        }
        lastMessageAt = LocalDateTime.now();
        return new ChatMessage(this, sender, text, imagePath, tokensUsed);
    }

    public boolean isOwnedBy(String phone) {
        return user.getPhone().equals(phone);
    }

    public User getUser() {
        return user;
    }

    public Language getLanguage() {
        return language;
    }

    public String getTitle() {
        return title;
    }

    public LocalDateTime getLastMessageAt() {
        return lastMessageAt;
    }
}
