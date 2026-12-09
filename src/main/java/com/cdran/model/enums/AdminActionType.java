package com.cdran.model.enums;

/** Kind of moderation action an admin took; stored in admin_action_logs (Feature 20). */
public enum AdminActionType {
    EXPERT_APPROVED,
    EXPERT_REJECTED,
    FLAG_ACTION_TAKEN,
    FLAG_DISMISSED,
    CASE_REJECTED_DUPLICATE,
    CASE_REJECTED_FAKE,
    POST_HIDDEN,
    USER_SUSPENDED
}
