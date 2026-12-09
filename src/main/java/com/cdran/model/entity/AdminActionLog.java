package com.cdran.model.entity;

import com.cdran.model.enums.AdminActionType;
import com.cdran.model.enums.FlagTarget;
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
 * Audit trail row: which admin did what to which object (Feature 20, "every admin action is logged").
 * Rows are only ever inserted, never changed. The time of the action is createdAt.
 */
@Entity
@Table(name = "admin_action_logs")
public class AdminActionLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private User admin;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private AdminActionType action;

    /** Reuses the moderation target kinds: CASE, FORUM_POST, FORUM_ANSWER, USER. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "target_type", nullable = false, length = 30)
    private FlagTarget targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(length = 500)
    private String details;

    protected AdminActionLog() {
    }

    public AdminActionLog(User admin, AdminActionType action, FlagTarget targetType, Long targetId, String details) {
        this.admin = admin;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.details = details != null && details.length() > 500 ? details.substring(0, 500) : details;
    }

    public User getAdmin() {
        return admin;
    }

    public AdminActionType getAction() {
        return action;
    }

    public FlagTarget getTargetType() {
        return targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public String getDetails() {
        return details;
    }
}
