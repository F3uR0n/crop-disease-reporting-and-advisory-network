package com.cdran.dto;

import com.cdran.model.entity.ContentFlag;

/**
 * A content flag prepared for the admin moderation page (Feature 20).
 * {@code targetLink} is where the admin can look at the flagged item (null if there is no page for it).
 */
public record FlagReviewItem(ContentFlag flag, String reporterName, String targetLink) {
}
