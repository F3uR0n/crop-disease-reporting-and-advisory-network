/**
 * <b>"Scheduler" system actor.</b> {@code @Scheduled} jobs that call services: EscalationTimeoutJob, FollowUpReminderJob, OutbreakDetectionJob, RiskScoreJob. Jobs contain no logic themselves - they only trigger service methods.
 */
package com.cdran.scheduler;
