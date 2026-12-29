-- AI photo diagnosis was dropped: experts diagnose every case, so the AI_ANALYZED status no longer exists.
-- Hibernate cannot read a status that is missing from the CaseStatus enum, so old rows are converted first.

-- Cases that went AI_ANALYZED -> RESOLVED: the AI step becomes the expert's UNDER_REVIEW step.
UPDATE case_status_history SET to_status = 'UNDER_REVIEW', note = NULL
WHERE to_status = 'AI_ANALYZED' AND case_id IN (
    SELECT case_id FROM (
        SELECT DISTINCT case_id FROM case_status_history
        WHERE from_status = 'AI_ANALYZED' AND to_status = 'RESOLVED') AS resolved_cases);
UPDATE case_status_history SET from_status = 'UNDER_REVIEW'
WHERE from_status = 'AI_ANALYZED' AND to_status = 'RESOLVED';

-- All other cases: drop the AI step, so the case goes straight from SUBMITTED to what came next.
DELETE FROM case_status_history WHERE to_status = 'AI_ANALYZED';
UPDATE case_status_history SET from_status = 'SUBMITTED' WHERE from_status = 'AI_ANALYZED';

-- Cases still waiting in AI_ANALYZED go back to SUBMITTED, where an expert can claim them.
UPDATE disease_cases SET status = 'SUBMITTED' WHERE status = 'AI_ANALYZED';

DELETE FROM notifications WHERE message_key = 'notification.case.AI_ANALYZED';
