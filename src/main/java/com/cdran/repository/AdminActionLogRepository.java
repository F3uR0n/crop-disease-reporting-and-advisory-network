package com.cdran.repository;

import com.cdran.model.entity.AdminActionLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Audit trail of admin moderation actions (Feature 20). */
public interface AdminActionLogRepository extends JpaRepository<AdminActionLog, Long> {

    /** Latest actions with the admin loaded, for the audit log page. Page size limits the count. */
    @Query("select l from AdminActionLog l join fetch l.admin order by l.createdAt desc, l.id desc")
    List<AdminActionLog> findRecent(Pageable pageable);
}
