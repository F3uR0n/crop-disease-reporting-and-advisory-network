package com.cdran.repository;

import com.cdran.model.entity.User;
import java.time.LocalDateTime;
import com.cdran.model.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserPhoneOrderByCreatedAtDesc(String phone);

    List<Notification> findByUserPhoneAndReadAtIsNull(String phone);

    long countByUserPhoneAndReadAtIsNull(String phone);

    /** Was this user already told the same thing since the given time? */
    boolean existsByUserAndMessageKeyAndMessageArgAndCreatedAtGreaterThanEqual(
            User user, String messageKey, String messageArg, LocalDateTime since);

    /** Ownership check: a user may only open their own notifications. */
    Optional<Notification> findByIdAndUserPhone(Long id, String phone);
}
