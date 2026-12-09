-- Apply once after the M6 DDL. Keep foreign key checks enabled.
-- Before deployment, inspect duplicate non-null (requester_user_id, chat_message_id) pairs
-- and open requests for the same requester and source. Resolve duplicates through M6.
ALTER TABLE exp_question
    ADD UNIQUE KEY uk_m6_question_chat_owner (requester_user_id, chat_message_id),
    ADD COLUMN public_title VARCHAR(240) NULL,
    ADD COLUMN public_question TEXT NULL,
    ADD COLUMN public_answer TEXT NULL;

ALTER TABLE exp_verification_request
    ADD COLUMN identify_task_id BIGINT UNSIGNED NULL COMMENT 'Verified logical M4 task reference',
    ADD COLUMN verification_kind VARCHAR(32) NULL COMMENT 'Verified identification task type at submission',
    ADD COLUMN open_identify_result_id BIGINT UNSIGNED GENERATED ALWAYS AS (
        CASE WHEN is_deleted = 0 AND status <> 'COMPLETED' THEN identify_result_id ELSE NULL END
    ) VIRTUAL,
    ADD COLUMN open_observation_id BIGINT UNSIGNED GENERATED ALWAYS AS (
        CASE WHEN is_deleted = 0 AND status <> 'COMPLETED' THEN observation_id ELSE NULL END
    ) VIRTUAL,
    ADD UNIQUE KEY uk_m6_open_identify_request (requester_user_id, open_identify_result_id),
    ADD UNIQUE KEY uk_m6_open_observation_request (requester_user_id, open_observation_id);
