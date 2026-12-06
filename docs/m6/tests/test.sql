-- Run against an isolated team-schema bootstrap with the M6 demo seed loaded.
-- Run this file in one session with stop-on-error. The final row must be all PASS.
-- The optional source checks can report SKIP. Every write is rolled back.
SET NAMES utf8mb4;

SELECT COUNT(*), COUNT(DISTINCT status) INTO @m6_test_questions, @m6_test_states
FROM exp_question
WHERE title LIKE 'M6 demo %' AND is_deleted = 0;

SELECT status, COUNT(*) AS question_count
FROM exp_question
WHERE title LIKE 'M6 demo %' AND is_deleted = 0
GROUP BY status
ORDER BY status;

SELECT MAX(CASE WHEN username = 'sysadmin' THEN id END),
       MAX(CASE WHEN username = 'superadmin' THEN id END),
       MAX(CASE WHEN username = 'user_demo' THEN id END),
       MAX(CASE WHEN username = 'expert_botany' THEN id END),
       MAX(CASE WHEN username = 'expert_zoology' THEN id END)
INTO @m6_test_admin, @m6_test_super, @m6_test_demo, @m6_test_botany, @m6_test_zoology
FROM sys_user
WHERE status = 1 AND is_deleted = 0;

SELECT MAX(CASE WHEN user_id = @m6_test_botany THEN id END),
       MAX(CASE WHEN user_id = @m6_test_zoology THEN id END),
       MAX(CASE WHEN user_id = @m6_test_demo THEN id END)
INTO @m6_test_botany_profile, @m6_test_zoology_profile, @m6_test_demo_profile
FROM exp_profile
WHERE is_deleted = 0 AND user_id IN (@m6_test_botany, @m6_test_zoology, @m6_test_demo);

SELECT MAX(CASE WHEN title LIKE 'M6 demo 02 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 03 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 04 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 05 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 07 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 08 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 09 - %' THEN id END)
INTO @m6_test_q02, @m6_test_q03, @m6_test_q04, @m6_test_q05, @m6_test_q07, @m6_test_q08, @m6_test_q09
FROM exp_question
WHERE title LIKE 'M6 demo %' AND is_deleted = 0;

SELECT MAX(CASE WHEN question_id = @m6_test_q05 THEN id END),
       MAX(CASE WHEN question_id = @m6_test_q08 THEN id END)
INTO @m6_test_a05, @m6_test_a08
FROM exp_assignment
WHERE active_question_id IN (@m6_test_q05, @m6_test_q08);

SELECT COUNT(*) INTO @m6_test_assignment_consistency
FROM exp_question AS q
LEFT JOIN exp_assignment AS a ON a.active_question_id = q.id
WHERE q.title LIKE 'M6 demo %' AND q.is_deleted = 0 AND (
    (q.status = 'PENDING_ASSIGNMENT' AND a.id IS NULL) OR
    (q.status = 'PENDING_ACCEPTANCE' AND a.status = 'OFFERED') OR
    (q.status IN ('PROCESSING', 'PENDING_SUPPLEMENT', 'ANSWERED') AND a.status = 'ACCEPTED') OR
    (q.status = 'CLOSED' AND a.id IS NULL AND EXISTS (
        SELECT 1 FROM exp_assignment AS done WHERE done.question_id = q.id AND done.status = 'COMPLETED'
    ))
);

SELECT COUNT(*) INTO @m6_test_filtered
FROM exp_question
WHERE requester_user_id = @m6_test_demo AND is_deleted = 0 AND status = 'PROCESSING'
  AND title LIKE 'M6 demo %' AND (title LIKE '%leaf%' OR body LIKE '%leaf%');

SELECT id, title, status
FROM exp_question
WHERE requester_user_id = @m6_test_demo AND is_deleted = 0 AND status = 'PROCESSING'
  AND title LIKE 'M6 demo %' AND (title LIKE '%leaf%' OR body LIKE '%leaf%')
ORDER BY created_at DESC, id DESC
LIMIT 1 OFFSET 0;

SELECT COUNT(*), MAX(new_application.id) INTO @m6_test_retry, @m6_test_application
FROM exp_application AS old_application
JOIN exp_application AS new_application
  ON new_application.expert_id = old_application.expert_id
 AND new_application.submitted_at > old_application.reviewed_at
WHERE old_application.expert_id = @m6_test_demo_profile
  AND old_application.status = 'REJECTED' AND new_application.status = 'PENDING_REVIEW';

SELECT COUNT(*) INTO @m6_test_role_approved
FROM exp_application AS a
JOIN exp_profile AS p ON p.id = a.expert_id AND p.is_deleted = 0
JOIN sys_user AS u ON u.id = p.user_id AND u.is_deleted = 0 AND u.status = 1
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'EXPERT' AND r.status = 1
WHERE a.status = 'APPROVED' AND p.id IN (@m6_test_botany_profile, @m6_test_zoology_profile);

-- This projection returns only public answer turns. Evidence uses the file service.
SELECT COUNT(*) INTO @m6_test_public_answers
FROM exp_question AS q
JOIN exp_reply AS r ON r.question_id = q.id AND r.reply_type = 'ANSWER'
WHERE q.title LIKE 'M6 demo %' AND q.is_deleted = 0
  AND q.visibility = 'PUBLIC' AND q.status IN ('ANSWERED', 'CLOSED');

-- An offered or previously declined expert receives no private answer content.
SELECT COUNT(*) INTO @m6_test_preaccept_private
FROM exp_question AS q
JOIN exp_assignment AS a ON a.question_id = q.id
JOIN exp_profile AS p ON p.id = a.expert_id AND p.is_deleted = 0
JOIN sys_user AS u ON u.id = p.user_id AND u.is_deleted = 0 AND u.status = 1
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'EXPERT' AND r.status = 1
WHERE p.user_id = @m6_test_botany AND q.id IN (@m6_test_q02, @m6_test_q03)
  AND q.is_deleted = 0 AND q.visibility = 'PRIVATE' AND a.status IN ('ACCEPTED', 'COMPLETED');

-- Real shared rows, resolved by owner, existing file fingerprint and ranked candidate.
SELECT COUNT(DISTINCT ir.id),
       MAX(CASE WHEN vr.request_note LIKE 'M6 demo review 01 - %' THEN vr.id END),
       MAX(CASE WHEN vr.request_note LIKE 'M6 demo review 02 - %' THEN vr.id END)
INTO @m6_test_real_sources, @m6_test_v01, @m6_test_v02
FROM exp_verification_request AS vr
JOIN ai_identify_result AS ir ON ir.id = vr.identify_result_id AND ir.rank_no = 1 AND ir.is_deleted = 0
JOIN ai_identify_task AS it ON it.id = ir.task_id AND it.user_id = vr.requester_user_id
JOIN sys_user AS u ON u.id = it.user_id AND u.status = 1 AND u.is_deleted = 0
JOIN sys_file AS f ON f.id = it.file_id AND f.uploader_id = u.id AND f.is_deleted = 0
WHERE vr.request_note LIKE 'M6 demo review %' AND vr.is_deleted = 0
  AND u.username = 'superadmin' AND it.status = 'SUCCESS' AND it.mock_flag = 1 AND it.is_deleted = 0
  AND ((it.identify_type = 'PLANT' AND f.stored_name = 'm4-demo-ginkgo.jpg' AND f.media_category = 'IMAGE')
    OR (it.identify_type = 'AUDIO' AND f.stored_name = 'm4-demo-tit.wav' AND f.media_category = 'AUDIO'));

SELECT vr.id AS review_request_id, u.username AS source_owner, f.stored_name,
       ir.latin_name AS machine_candidate, s.scientific_name AS confirmed_species
FROM exp_verification_request AS vr
JOIN ai_identify_result AS ir ON ir.id = vr.identify_result_id
JOIN ai_identify_task AS it ON it.id = ir.task_id
JOIN sys_user AS u ON u.id = it.user_id
JOIN sys_file AS f ON f.id = it.file_id
LEFT JOIN biz_verification AS v ON v.request_id = vr.id AND v.conclusion = 'CONFIRMED'
LEFT JOIN bio_species AS s ON s.id = v.confirmed_species_id
WHERE vr.id IN (@m6_test_v01, @m6_test_v02)
ORDER BY vr.id;

SELECT COUNT(*), MAX(s.id) INTO @m6_test_verification_history, @m6_test_species
FROM biz_verification AS first_review
JOIN biz_verification AS second_review ON second_review.request_id = first_review.request_id
JOIN bio_species AS s ON s.id = second_review.confirmed_species_id
WHERE first_review.request_id = @m6_test_v01 AND first_review.round_no = 1
  AND first_review.conclusion = 'NEEDS_SUPPLEMENT' AND first_review.supplemented_by_user_id = @m6_test_super
  AND second_review.round_no = 2 AND second_review.conclusion = 'CONFIRMED'
  AND s.scientific_name = 'Ginkgo biloba' AND s.status = 1 AND s.is_deleted = 0
  AND first_review.reviewed_at < first_review.supplemented_at
  AND first_review.supplemented_at < second_review.reviewed_at;

-- The main branch has no observation demo rows. This detects whether M8 can
-- supply an existing source. Confirm its task scope in M8 before an end-to-end test.
SET @m6_test_obs_check = IF(
    EXISTS (SELECT 1 FROM information_schema.tables
            WHERE table_schema = DATABASE() AND table_name = 'field_observation'),
    CONCAT('SELECT IF(COUNT(*) > 0, ',
           '''READY - existing observation rows require M8 scope validation'', ',
           '''SKIP - no submitted or approved observation for the demo accounts'') AS observation_source ',
           'FROM field_observation WHERE executor_id IN (@m6_test_demo,@m6_test_super) ',
           'AND is_deleted = 0 AND status IN (''SUBMITTED'',''APPROVED'')'),
    'SELECT ''SKIP - field_observation is absent'' AS observation_source'
);
PREPARE m6_test_obs FROM @m6_test_obs_check;
EXECUTE m6_test_obs;
DEALLOCATE PREPARE m6_test_obs;

SELECT COUNT(*) INTO @m6_test_optional_null
FROM exp_question
WHERE title LIKE 'M6 demo %' AND observation_id IS NULL AND chat_message_id IS NULL;

SELECT COUNT(*) INTO @m6_test_fks
FROM information_schema.referential_constraints
WHERE constraint_schema = DATABASE() AND constraint_name IN (
    'fk_m6_profile_user', 'fk_m6_assignment_admin', 'fk_m6_reply_assignment',
    'fk_m6_vrequest_identify', 'fk_m6_verification_species'
);

SELECT identify_result_id INTO @m6_test_audio_result
FROM exp_verification_request WHERE id = @m6_test_v02;

SELECT SHA2(CAST(JSON_ARRAY(task_id, rank_no, species_id, species_name, latin_name, score,
           bbox_json, individual_code, extra_json, is_deleted, created_at, updated_at) AS CHAR), 256)
INTO @m6_test_machine_before FROM ai_identify_result WHERE id = @m6_test_audio_result;

START TRANSACTION;

-- Review the pending dossier without writing M1 role records.
SELECT id FROM exp_profile WHERE id = @m6_test_demo_profile AND is_deleted = 0 FOR UPDATE;

UPDATE exp_application
SET status = 'REJECTED', reviewed_by_user_id = @m6_test_admin,
    reviewed_at = CURRENT_TIMESTAMP, review_note = 'Please supply the issuer details.'
WHERE id = @m6_test_application AND expert_id = @m6_test_demo_profile AND status = 'PENDING_REVIEW';
SET @m6_test_application_decision = ROW_COUNT();

-- Reoffer the declined question to the other active expert.
SELECT id FROM exp_question WHERE id = @m6_test_q02 AND is_deleted = 0 FOR UPDATE;

INSERT INTO exp_assignment (question_id, expert_id, assigned_by_user_id)
SELECT id, @m6_test_zoology_profile, @m6_test_admin
FROM exp_question
WHERE id = @m6_test_q02 AND version = 2 AND status = 'PENDING_ASSIGNMENT' AND is_deleted = 0;
SET @m6_test_offer = ROW_COUNT();
SET @m6_test_new_assignment = IF(@m6_test_offer = 1, LAST_INSERT_ID(), NULL);

UPDATE exp_question
SET status = 'PENDING_ACCEPTANCE', version = version + 1
WHERE id = @m6_test_q02 AND version = 2 AND status = 'PENDING_ASSIGNMENT'
  AND is_deleted = 0 AND @m6_test_new_assignment IS NOT NULL;
SET @m6_test_reoffer = ROW_COUNT();

UPDATE exp_question
SET status = 'PENDING_ACCEPTANCE', version = version + 1
WHERE id = @m6_test_q02 AND version = 2 AND status = 'PENDING_ASSIGNMENT' AND is_deleted = 0;
SET @m6_test_stale = ROW_COUNT();

UPDATE exp_assignment
SET status = 'ACCEPTED', responded_at = CURRENT_TIMESTAMP
WHERE id = @m6_test_new_assignment AND expert_id = @m6_test_zoology_profile AND status = 'OFFERED';
SET @m6_test_accept_offer = ROW_COUNT();

UPDATE exp_question
SET status = 'PROCESSING', version = version + 1
WHERE id = @m6_test_q02 AND status = 'PENDING_ACCEPTANCE' AND version = 3
  AND is_deleted = 0 AND @m6_test_accept_offer = 1;
SET @m6_test_accept_question = ROW_COUNT();

SELECT COUNT(*) INTO @m6_test_decline_retained
FROM exp_assignment WHERE question_id = @m6_test_q02 AND status = 'DECLINED' AND decline_reason IS NOT NULL;

-- Append the question evidence turn and return the same assignment to processing.
SELECT id FROM exp_question WHERE id = @m6_test_q05 AND is_deleted = 0 FOR UPDATE;

INSERT INTO exp_reply (question_id, assignment_id, author_user_id, reply_type, body)
SELECT q.id, a.id, q.requester_user_id, 'SUPPLEMENT', 'The full clip contains four call sequences.'
FROM exp_question AS q
JOIN exp_assignment AS a ON a.active_question_id = q.id AND a.status = 'ACCEPTED'
WHERE q.id = @m6_test_q05 AND q.requester_user_id = @m6_test_super
  AND q.version = 3 AND q.status = 'PENDING_SUPPLEMENT' AND q.is_deleted = 0;
SET @m6_test_added_reply = ROW_COUNT();

UPDATE exp_question
SET status = 'PROCESSING', version = version + 1
WHERE id = @m6_test_q05 AND requester_user_id = @m6_test_super AND version = 3
  AND status = 'PENDING_SUPPLEMENT' AND is_deleted = 0 AND @m6_test_added_reply = 1;
SET @m6_test_q_supplement = ROW_COUNT();

SELECT COUNT(*) INTO @m6_test_dialogue
FROM exp_reply WHERE question_id = @m6_test_q05 AND assignment_id = @m6_test_a05
  AND reply_type IN ('SUPPLEMENT_REQUEST', 'SUPPLEMENT');

-- Simulate allowed, wrong-state and wrong-owner rows from a selected archive batch.
UPDATE exp_question
SET is_deleted = 1, deleted_at = CURRENT_TIMESTAMP, deleted_by_user_id = @m6_test_super, version = version + 1
WHERE id = @m6_test_q07 AND requester_user_id = @m6_test_super AND status = 'CLOSED'
  AND is_deleted = 0 AND version = 4;
SET @m6_test_archive_success = ROW_COUNT();

UPDATE exp_question
SET is_deleted = 1, deleted_at = CURRENT_TIMESTAMP, deleted_by_user_id = @m6_test_super, version = version + 1
WHERE id IN (@m6_test_q08, @m6_test_q09) AND requester_user_id = @m6_test_super AND status = 'CLOSED'
  AND is_deleted = 0 AND version IN (3, 5);
SET @m6_test_archive_denied = ROW_COUNT();

SELECT COUNT(*) INTO @m6_test_archive_history
FROM exp_reply AS r JOIN exp_question AS q ON q.id = r.question_id
WHERE q.id = @m6_test_q07 AND q.is_deleted = 1 AND r.reply_type = 'ANSWER';

-- Set closure time and complete the active assignment for a different question.
SELECT id FROM exp_question WHERE id = @m6_test_q08 AND is_deleted = 0 FOR UPDATE;

UPDATE exp_question
SET status = 'CLOSED', closed_at = CURRENT_TIMESTAMP, version = version + 1
WHERE id = @m6_test_q08 AND requester_user_id = @m6_test_super AND status = 'ANSWERED'
  AND is_deleted = 0 AND version = 3;
SET @m6_test_question_closed = ROW_COUNT();

UPDATE exp_assignment
SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP
WHERE id = @m6_test_a08 AND question_id = @m6_test_q08 AND status = 'ACCEPTED'
  AND @m6_test_question_closed = 1;
SET @m6_test_assignment_completed = ROW_COUNT();

-- Supply the requested review material exactly once, then append another round.
SELECT id FROM exp_verification_request WHERE id = @m6_test_v02 AND is_deleted = 0 FOR UPDATE;

UPDATE biz_verification AS v
JOIN exp_verification_request AS vr ON vr.id = v.request_id
SET v.supplemented_by_user_id = @m6_test_super, v.supplemented_at = CURRENT_TIMESTAMP,
    v.supplement_body = 'The full unedited clip is available for this repeat review.'
WHERE vr.id = @m6_test_v02 AND vr.requester_user_id = @m6_test_super AND vr.version = 2
  AND vr.status = 'PENDING_SUPPLEMENT' AND vr.is_deleted = 0
  AND v.round_no = 1 AND v.conclusion = 'NEEDS_SUPPLEMENT' AND v.supplemented_at IS NULL;
SET @m6_test_review_supplement = ROW_COUNT();

UPDATE exp_verification_request
SET status = 'PENDING_REVIEW', version = version + 1
WHERE id = @m6_test_v02 AND requester_user_id = @m6_test_super AND status = 'PENDING_SUPPLEMENT'
  AND version = 2 AND is_deleted = 0 AND @m6_test_review_supplement = 1;
SET @m6_test_review_resume = ROW_COUNT();

INSERT INTO biz_verification (request_id, round_no, expert_id, conclusion, opinion)
SELECT id, 2, assigned_expert_id, 'INCONCLUSIVE', 'The call still lacks diagnostic features.'
FROM exp_verification_request
WHERE id = @m6_test_v02 AND assigned_expert_id = @m6_test_zoology_profile
  AND status = 'PENDING_REVIEW' AND version = 3 AND is_deleted = 0;
SET @m6_test_review_round = ROW_COUNT();

UPDATE exp_verification_request
SET status = 'COMPLETED', version = version + 1
WHERE id = @m6_test_v02 AND assigned_expert_id = @m6_test_zoology_profile
  AND status = 'PENDING_REVIEW' AND version = 3 AND is_deleted = 0 AND @m6_test_review_round = 1;
SET @m6_test_review_complete = ROW_COUNT();

SELECT SHA2(CAST(JSON_ARRAY(task_id, rank_no, species_id, species_name, latin_name, score,
           bbox_json, individual_code, extra_json, is_deleted, created_at, updated_at) AS CHAR), 256)
INTO @m6_test_machine_after FROM ai_identify_result WHERE id = @m6_test_audio_result;

ROLLBACK;

SELECT COUNT(*) INTO @m6_test_restored_questions
FROM exp_question
WHERE (id = @m6_test_q02 AND version = 2 AND status = 'PENDING_ASSIGNMENT')
   OR (id = @m6_test_q05 AND version = 3 AND status = 'PENDING_SUPPLEMENT')
   OR (id = @m6_test_q07 AND version = 4 AND status = 'CLOSED' AND is_deleted = 0)
   OR (id = @m6_test_q08 AND version = 3 AND status = 'ANSWERED' AND closed_at IS NULL);

SELECT COUNT(*) INTO @m6_test_residue
FROM (
    SELECT id FROM exp_assignment WHERE id = @m6_test_new_assignment
    UNION ALL SELECT id FROM exp_reply WHERE question_id = @m6_test_q05 AND reply_type = 'SUPPLEMENT'
    UNION ALL SELECT id FROM biz_verification WHERE request_id = @m6_test_v02 AND
        (round_no = 2 OR supplemented_at IS NOT NULL)
    UNION ALL SELECT id FROM exp_application WHERE id = @m6_test_application AND status <> 'PENDING_REVIEW'
    UNION ALL SELECT id FROM exp_verification_request WHERE id = @m6_test_v02 AND
        (status <> 'PENDING_SUPPLEMENT' OR version <> 2)
) AS rolled_back;

SELECT IF(@m6_test_questions = 10 AND @m6_test_states = 6, 'PASS', 'FAIL') AS six_states,
       IF(@m6_test_assignment_consistency = 10, 'PASS', 'FAIL') AS current_assignment,
       IF(@m6_test_filtered = 2, 'PASS', 'FAIL') AS keyword_query,
       IF(@m6_test_retry = 1 AND @m6_test_role_approved = 2 AND @m6_test_application_decision = 1,
          'PASS', 'FAIL') AS certification_history_and_roles,
       IF(@m6_test_public_answers = 2 AND @m6_test_preaccept_private = 0, 'PASS', 'FAIL') AS publication_scope,
       IF(@m6_test_real_sources = 2 AND @m6_test_optional_null = 10 AND @m6_test_fks = 5
          AND @@SESSION.foreign_key_checks = 1,
          'PASS', 'FAIL') AS team_source_joins_and_fks,
       IF(@m6_test_verification_history = 1 AND @m6_test_machine_before IS NOT NULL
          AND @m6_test_machine_before = @m6_test_machine_after, 'PASS', 'FAIL') AS review_history_and_machine_provenance,
       IF(@m6_test_reoffer = 1 AND @m6_test_stale = 0 AND @m6_test_accept_offer = 1
          AND @m6_test_accept_question = 1 AND @m6_test_decline_retained = 1, 'PASS', 'FAIL') AS decline_and_reoffer,
       IF(@m6_test_added_reply = 1 AND @m6_test_q_supplement = 1 AND @m6_test_dialogue = 2,
          'PASS', 'FAIL') AS question_supplement,
       IF(@m6_test_question_closed = 1 AND @m6_test_assignment_completed = 1,
          'PASS', 'FAIL') AS guarded_close,
       IF(@m6_test_archive_success = 1 AND @m6_test_archive_denied = 0 AND @m6_test_archive_history = 1,
          'PASS', 'FAIL') AS scoped_archive,
       IF(@m6_test_review_supplement = 1 AND @m6_test_review_resume = 1 AND @m6_test_review_round = 1
          AND @m6_test_review_complete = 1, 'PASS', 'FAIL') AS verification_resume,
       IF(@m6_test_restored_questions = 4 AND @m6_test_residue = 0, 'PASS', 'FAIL') AS fixture_rollback;

-- Optional rejection probes. In the same session, start a transaction, select
-- and run only one statement after its error label, then run ROLLBACK.
-- Negative 3819: UPDATE exp_question SET status = 'PROCESSING ' WHERE id = @m6_test_q04;
-- Negative 3819: UPDATE exp_question SET status = 'processing' WHERE id = @m6_test_q04;
-- Negative 3819: UPDATE exp_question SET visibility = 'PUBLIC' WHERE id = @m6_test_q03;
-- Negative 3819: UPDATE exp_question SET status = 'CLOSED' WHERE id = @m6_test_q04;
-- Negative 3819: INSERT INTO exp_verification_request (requester_user_id, request_note) VALUES (@m6_test_super, 'Missing source.');
-- Negative 3819: INSERT INTO biz_verification (request_id, round_no, expert_id, conclusion, confirmed_species_id, opinion) VALUES (@m6_test_v01, 3, @m6_test_botany_profile, 'INCONCLUSIVE', @m6_test_species, 'Invalid species for this decision.');
-- Negative 3819: UPDATE biz_verification SET supplement_body = 'Incomplete evidence write.' WHERE request_id = @m6_test_v02 AND round_no = 1;
-- Negative 1062: INSERT INTO exp_application (expert_id, specialty, bio) VALUES (@m6_test_demo_profile, 'Ecology', 'Already has a pending dossier.');
-- Negative 1062: INSERT INTO exp_assignment (question_id, expert_id, assigned_by_user_id) VALUES (@m6_test_q03, @m6_test_zoology_profile, @m6_test_admin);
-- Negative 1062: INSERT INTO biz_verification (request_id, round_no, expert_id, conclusion, opinion) VALUES (@m6_test_v01, 2, @m6_test_botany_profile, 'INCONCLUSIVE', 'Duplicate round.');
-- Negative 1452: INSERT INTO exp_reply (question_id, assignment_id, author_user_id, reply_type, body) VALUES (@m6_test_q04, @m6_test_a05, @m6_test_botany, 'COMMENT', 'Assignment belongs to a different question.');
-- Negative 1452: INSERT INTO exp_verification_request (requester_user_id, identify_result_id, request_note) SELECT @m6_test_super, COALESCE(MAX(id), 0) + 1, 'Orphan machine result.' FROM ai_identify_result;
