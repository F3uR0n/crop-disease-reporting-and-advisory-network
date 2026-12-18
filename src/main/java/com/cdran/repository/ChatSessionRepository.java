package com.cdran.repository;

import com.cdran.model.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Data access for chatbot conversations (Feature 21). Ownership rules live in ChatbotService. */
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    @Query("select s from ChatSession s join fetch s.user where s.id = :id")
    Optional<ChatSession> findByIdWithUser(@Param("id") Long id);

    @Query("select s from ChatSession s where s.user.phone = :phone order by s.lastMessageAt desc")
    List<ChatSession> findByUserPhone(@Param("phone") String phone);
}
