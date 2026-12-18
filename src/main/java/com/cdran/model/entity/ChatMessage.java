package com.cdran.model.entity;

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

/**
 * One message in a {@link ChatSession} (Feature 21): a question from the user (optionally with a crop photo)
 * or an answer from the bot. Created only through {@link ChatSession#addMessage}.
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage extends BaseEntity {

    public static final int CONTENT_MAX = 4000;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ChatSession session;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private SenderType sender;

    @Column(length = CONTENT_MAX)
    private String content;

    /** Path inside the upload folder (e.g. "chat/uuid.jpg"); null when no photo was sent. */
    @Column(name = "image_path", length = 255)
    private String imagePath;

    /** Tokens the provider charged for this answer (0 for user messages); used to watch API cost. */
    @Column(name = "tokens_used", nullable = false)
    private int tokensUsed;

    protected ChatMessage() {
        // for JPA
    }

    ChatMessage(ChatSession session, SenderType sender, String content, String imagePath, int tokensUsed) {
        this.session = session;
        this.sender = sender;
        this.content = content == null || content.isBlank() ? null : truncate(content.strip());
        this.imagePath = imagePath;
        this.tokensUsed = Math.max(0, tokensUsed);
    }

    private static String truncate(String text) {
        return text.length() > CONTENT_MAX ? text.substring(0, CONTENT_MAX) : text;
    }

    public boolean isFromBot() {
        return sender == SenderType.BOT;
    }

    public ChatSession getSession() {
        return session;
    }

    public SenderType getSender() {
        return sender;
    }

    public String getContent() {
        return content;
    }

    public String getImagePath() {
        return imagePath;
    }

    public int getTokensUsed() {
        return tokensUsed;
    }
}
