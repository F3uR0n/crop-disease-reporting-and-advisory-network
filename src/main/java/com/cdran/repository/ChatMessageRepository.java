package com.cdran.repository;

import com.cdran.model.entity.ChatMessage;
import com.cdran.model.enums.SenderType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/** Data access for chatbot messages (Feature 21). */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** Whole conversation, oldest first, for the chat page. */
    @Query("select m from ChatMessage m where m.session.id = :sessionId order by m.createdAt asc, m.id asc")
    List<ChatMessage> findBySessionId(@Param("sessionId") Long sessionId);

    /** Newest messages first; the service reverses them. Only these are sent to the AI (keeps cost low). */
    @Query("select m from ChatMessage m where m.session.id = :sessionId order by m.createdAt desc, m.id desc")
    List<ChatMessage> findRecent(@Param("sessionId") Long sessionId, Pageable page);

    /** Daily limit check: how many questions this user asked since the given time. */
    @Query("select count(m) from ChatMessage m where m.session.user.phone = :phone "
            + "and m.sender = :sender and m.createdAt >= :since")
    long countSentSince(@Param("phone") String phone,
                        @Param("sender") SenderType sender,
                        @Param("since") LocalDateTime since);
}
