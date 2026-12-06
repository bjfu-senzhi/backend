-- One-time demo seed for a fresh, isolated team-schema bootstrap.
-- Load M1, M2 and M4 DDL and demo seeds, then M6 DDL. Keep foreign keys enabled.
-- Select the target schema before execution. Stop on the first error and roll
-- back on failure. Use a fresh editor session if retrying a failed preflight.
SET NAMES utf8mb4;

SELECT MAX(u.id) INTO @m6_seed_admin
FROM sys_user AS u
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'SYS_ADMIN' AND r.status = 1
WHERE u.username = 'sysadmin' AND u.status = 1 AND u.is_deleted = 0;

SELECT MAX(u.id) INTO @m6_seed_super
FROM sys_user AS u
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'SUPER_ADMIN' AND r.status = 1
WHERE u.username = 'superadmin' AND u.status = 1 AND u.is_deleted = 0;

SELECT MAX(u.id) INTO @m6_seed_demo
FROM sys_user AS u
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'USER' AND r.status = 1
WHERE u.username = 'user_demo' AND u.status = 1 AND u.is_deleted = 0;

SELECT MAX(CASE WHEN u.username = 'expert_botany' THEN u.id END),
       MAX(CASE WHEN u.username = 'expert_zoology' THEN u.id END)
INTO @m6_seed_botany, @m6_seed_zoology
FROM sys_user AS u
JOIN sys_user_role AS ur ON ur.user_id = u.id
JOIN sys_role AS r ON r.id = ur.role_id AND r.role_code = 'EXPERT' AND r.status = 1
WHERE u.username IN ('expert_botany', 'expert_zoology') AND u.status = 1 AND u.is_deleted = 0;

-- Resolve existing source rows through the file's unique stored name and its owner.
-- An ambiguous source selection fails the preflight rather than choosing an ID.
SELECT IF(COUNT(*) = 1, MAX(ir.id), NULL), IF(COUNT(*) = 1, MAX(s.id), NULL)
INTO @m6_seed_plant_result, @m6_seed_species
FROM sys_file AS f
JOIN ai_identify_task AS it ON it.file_id = f.id AND it.user_id = f.uploader_id
JOIN ai_identify_result AS ir ON ir.task_id = it.id AND ir.rank_no = 1
JOIN bio_species AS s ON s.id = ir.species_id
WHERE f.stored_name = 'm4-demo-ginkgo.jpg' AND f.media_category = 'IMAGE'
  AND f.is_deleted = 0 AND it.user_id = @m6_seed_super
  AND it.identify_type = 'PLANT' AND it.status = 'SUCCESS' AND it.mock_flag = 1
  AND it.is_deleted = 0 AND ir.is_deleted = 0
  AND s.scientific_name = 'Ginkgo biloba' AND s.status = 1 AND s.is_deleted = 0;

SELECT IF(COUNT(*) = 1, MAX(ir.id), NULL) INTO @m6_seed_audio_result
FROM sys_file AS f
JOIN ai_identify_task AS it ON it.file_id = f.id AND it.user_id = f.uploader_id
JOIN ai_identify_result AS ir ON ir.task_id = it.id AND ir.rank_no = 1
WHERE f.stored_name = 'm4-demo-tit.wav' AND f.media_category = 'AUDIO'
  AND f.is_deleted = 0 AND it.user_id = @m6_seed_super
  AND it.identify_type = 'AUDIO' AND it.status = 'SUCCESS' AND it.mock_flag = 1
  AND it.is_deleted = 0 AND ir.is_deleted = 0;

SELECT @m6_seed_admin IS NOT NULL AND @m6_seed_super IS NOT NULL AND @m6_seed_demo IS NOT NULL
           AND @m6_seed_botany IS NOT NULL AND @m6_seed_zoology IS NOT NULL AS m1_demo_accounts_ready,
       @m6_seed_plant_result IS NOT NULL AND @m6_seed_species IS NOT NULL
           AND @m6_seed_audio_result IS NOT NULL AS m2_m4_demo_sources_ready,
       NOT EXISTS (SELECT 1 FROM exp_profile WHERE user_id IN (@m6_seed_botany, @m6_seed_zoology, @m6_seed_demo))
           AND NOT EXISTS (SELECT 1 FROM exp_question WHERE title LIKE 'M6 demo %') AS fixture_ids_unused,
       @@SESSION.foreign_key_checks AS foreign_keys_enabled;

-- This session-local guard fails before any M6 data changes on missing prerequisites
-- or repeated bootstrap. It disappears when the editor connection closes.
CREATE TEMPORARY TABLE m6_demo_seed_guard (
    prerequisites_met TINYINT NOT NULL,
    CONSTRAINT ck_m6_demo_seed_prerequisites CHECK (prerequisites_met = 1)
) ENGINE = InnoDB;

START TRANSACTION;

INSERT INTO m6_demo_seed_guard (prerequisites_met)
SELECT IF(@m6_seed_admin IS NOT NULL AND @m6_seed_super IS NOT NULL AND @m6_seed_demo IS NOT NULL
          AND @m6_seed_botany IS NOT NULL AND @m6_seed_zoology IS NOT NULL
          AND @m6_seed_plant_result IS NOT NULL AND @m6_seed_species IS NOT NULL
          AND @m6_seed_audio_result IS NOT NULL AND @@SESSION.foreign_key_checks = 1
          AND NOT EXISTS (
              SELECT 1 FROM exp_profile WHERE user_id IN (@m6_seed_botany, @m6_seed_zoology, @m6_seed_demo)
          )
          AND NOT EXISTS (SELECT 1 FROM exp_question WHERE title LIKE 'M6 demo %'), 1, 0);

INSERT INTO exp_profile (user_id, created_at, updated_at) VALUES
    (@m6_seed_botany, '2026-12-01 08:00:00', '2026-12-01 08:00:00'),
    (@m6_seed_zoology, '2026-12-01 08:00:00', '2026-12-01 08:00:00'),
    (@m6_seed_demo, '2026-12-01 08:00:00', '2026-12-01 08:00:00');

SELECT MAX(CASE WHEN user_id = @m6_seed_botany THEN id END),
       MAX(CASE WHEN user_id = @m6_seed_zoology THEN id END),
       MAX(CASE WHEN user_id = @m6_seed_demo THEN id END)
INTO @m6_seed_botany_profile, @m6_seed_zoology_profile, @m6_seed_applicant_profile
FROM exp_profile
WHERE user_id IN (@m6_seed_botany, @m6_seed_zoology, @m6_seed_demo);

-- The two approved cases reuse pre-granted M1 demo experts. Real proof bindings
-- and grants are handled by M1. This script makes no shared-table writes.
INSERT INTO exp_application (expert_id, specialty, bio, status, submitted_at,
                             reviewed_by_user_id, reviewed_at, review_note)
VALUES
    (@m6_seed_botany_profile, 'Plant morphology', 'Documents leaf and stem characters.',
        'APPROVED', '2026-12-01 08:20:00', @m6_seed_admin, '2026-12-01 10:00:00', 'Synthetic approved dossier.'),
    (@m6_seed_zoology_profile, 'Bird acoustics', 'Reviews audio field observations.',
        'APPROVED', '2026-12-01 09:00:00', @m6_seed_admin, '2026-12-01 11:00:00', 'Synthetic approved dossier.'),
    (@m6_seed_applicant_profile, 'Forest ecology', 'First submitted dossier.',
        'REJECTED', '2026-12-01 10:00:00', @m6_seed_admin, '2026-12-01 12:00:00', 'Provide a complete certificate.'),
    (@m6_seed_applicant_profile, 'Forest ecology', 'Updated dossier for a second review.',
        'PENDING_REVIEW', '2026-12-02 10:00:00', NULL, NULL, NULL);

-- Main has no seeded M3 chat message or M8 observation owned by these accounts.
-- The two optional source IDs retain their NULL defaults.
INSERT INTO exp_question (requester_user_id, requested_expert_id, requested_specialty,
                          title, body, status, visibility, created_at, updated_at, version, closed_at)
VALUES
    (@m6_seed_demo, @m6_seed_botany_profile, NULL,
        'M6 demo 01 - Leaf margin identification', 'Which leaf characters should I record?',
        'PENDING_ASSIGNMENT', 'PRIVATE', '2026-12-03 08:00:00', '2026-12-03 08:00:00', 0, NULL),
    (@m6_seed_super, NULL, 'Bird acoustics',
        'M6 demo 02 - Short call identification', 'The recording contains three brief notes.',
        'PENDING_ASSIGNMENT', 'PRIVATE', '2026-12-03 08:01:00', '2026-12-03 10:02:00', 2, NULL),
    (@m6_seed_demo, @m6_seed_botany_profile, NULL,
        'M6 demo 03 - Bark texture identification', 'Is the outer bark enough to distinguish the tree?',
        'PENDING_ACCEPTANCE', 'PRIVATE', '2026-12-03 08:02:00', '2026-12-03 09:03:00', 1, NULL),
    (@m6_seed_demo, NULL, 'Plant morphology',
        'M6 demo 04 - Inspecting a leaf stalk', 'Which stalk characters help with comparison?',
        'PROCESSING', 'PRIVATE', '2026-12-03 08:03:00', '2026-12-03 10:04:00', 2, NULL),
    (@m6_seed_super, NULL, NULL,
        'M6 demo 05 - Recording length for a bird call', 'Is this one-second clip useful?',
        'PENDING_SUPPLEMENT', 'PRIVATE', '2026-12-03 08:04:00', '2026-12-03 11:05:00', 3, NULL),
    (@m6_seed_demo, NULL, 'Plant morphology',
        'M6 demo 06 - Common leaf traits', 'What visible traits can a beginner record?',
        'ANSWERED', 'PUBLIC', '2026-12-03 08:05:00', '2026-12-03 13:06:00', 5, NULL),
    (@m6_seed_super, NULL, NULL,
        'M6 demo 07 - Bird recording background noise', 'Does wind make the clip unsuitable?',
        'CLOSED', 'PRIVATE', '2026-12-03 08:06:00', '2026-12-03 12:07:00', 4, '2026-12-03 12:07:00'),
    (@m6_seed_super, NULL, 'Bird acoustics',
        'M6 demo 08 - Filtering an audio observation', 'What should I keep from an original recording?',
        'ANSWERED', 'PRIVATE', '2026-12-03 08:07:00', '2026-12-03 11:08:00', 3, NULL),
    (@m6_seed_demo, @m6_seed_botany_profile, NULL,
        'M6 demo 09 - Bark and leaf guidance', 'How can I compare photos of tree bark?',
        'CLOSED', 'PUBLIC', '2026-12-03 08:08:00', '2026-12-03 13:09:00', 5, '2026-12-03 12:09:00'),
    (@m6_seed_demo, NULL, 'Plant morphology',
        'M6 demo 10 - Photographing a leaf underside', 'Which perspective provides usable evidence?',
        'PROCESSING', 'PRIVATE', '2026-12-03 08:09:00', '2026-12-03 12:10:00', 4, NULL);

SELECT MAX(CASE WHEN title LIKE 'M6 demo 02 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 03 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 04 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 05 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 06 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 07 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 08 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 09 - %' THEN id END),
       MAX(CASE WHEN title LIKE 'M6 demo 10 - %' THEN id END)
INTO @m6_seed_q02, @m6_seed_q03, @m6_seed_q04, @m6_seed_q05, @m6_seed_q06,
     @m6_seed_q07, @m6_seed_q08, @m6_seed_q09, @m6_seed_q10
FROM exp_question
WHERE title LIKE 'M6 demo %';

INSERT INTO exp_assignment (question_id, expert_id, assigned_by_user_id, status,
                            assigned_at, responded_at, decline_reason, completed_at)
VALUES
    (@m6_seed_q02, @m6_seed_botany_profile, @m6_seed_admin, 'DECLINED', '2026-12-03 09:02:00',
        '2026-12-03 10:02:00', 'Please assign this recording to a bird acoustics expert.', NULL),
    (@m6_seed_q03, @m6_seed_botany_profile, @m6_seed_admin, 'OFFERED', '2026-12-03 09:03:00', NULL, NULL, NULL),
    (@m6_seed_q04, @m6_seed_botany_profile, @m6_seed_admin, 'ACCEPTED', '2026-12-03 09:04:00',
        '2026-12-03 10:04:00', NULL, NULL),
    (@m6_seed_q05, @m6_seed_zoology_profile, @m6_seed_admin, 'ACCEPTED', '2026-12-03 09:05:00',
        '2026-12-03 10:05:00', NULL, NULL),
    (@m6_seed_q06, @m6_seed_botany_profile, @m6_seed_admin, 'ACCEPTED', '2026-12-03 09:06:00',
        '2026-12-03 10:06:00', NULL, NULL),
    (@m6_seed_q07, @m6_seed_zoology_profile, @m6_seed_admin, 'COMPLETED', '2026-12-03 09:07:00',
        '2026-12-03 10:07:00', NULL, '2026-12-03 12:07:00'),
    (@m6_seed_q08, @m6_seed_zoology_profile, @m6_seed_admin, 'ACCEPTED', '2026-12-03 09:08:00',
        '2026-12-03 10:08:00', NULL, NULL),
    (@m6_seed_q09, @m6_seed_botany_profile, @m6_seed_admin, 'COMPLETED', '2026-12-03 09:09:00',
        '2026-12-03 10:09:00', NULL, '2026-12-03 12:09:00'),
    (@m6_seed_q10, @m6_seed_botany_profile, @m6_seed_admin, 'ACCEPTED', '2026-12-03 09:10:00',
        '2026-12-03 10:10:00', NULL, NULL);

SELECT MAX(CASE WHEN question_id = @m6_seed_q05 THEN id END),
       MAX(CASE WHEN question_id = @m6_seed_q06 THEN id END),
       MAX(CASE WHEN question_id = @m6_seed_q07 THEN id END),
       MAX(CASE WHEN question_id = @m6_seed_q08 THEN id END),
       MAX(CASE WHEN question_id = @m6_seed_q09 THEN id END),
       MAX(CASE WHEN question_id = @m6_seed_q10 THEN id END)
INTO @m6_seed_a05, @m6_seed_a06, @m6_seed_a07, @m6_seed_a08, @m6_seed_a09, @m6_seed_a10
FROM exp_assignment
WHERE question_id IN (@m6_seed_q05, @m6_seed_q06, @m6_seed_q07, @m6_seed_q08, @m6_seed_q09, @m6_seed_q10);

INSERT INTO exp_reply (question_id, assignment_id, author_user_id, reply_type, body, created_at)
VALUES
    (@m6_seed_q05, @m6_seed_a05, @m6_seed_zoology, 'SUPPLEMENT_REQUEST',
        'Please add an unedited clip with several full call sequences.', '2026-12-03 11:05:00'),
    (@m6_seed_q06, @m6_seed_a06, @m6_seed_demo, 'COMMENT',
        'Most leaves are intact and show the full margin.', '2026-12-03 10:30:00'),
    (@m6_seed_q06, @m6_seed_a06, @m6_seed_botany, 'ANSWER',
        'Record the leaf arrangement, stalk and shape of the margin.', '2026-12-03 11:06:00'),
    (@m6_seed_q07, @m6_seed_a07, @m6_seed_zoology, 'ANSWER',
        'Retain the original recording and document the noise level.', '2026-12-03 11:07:00'),
    (@m6_seed_q08, @m6_seed_a08, @m6_seed_zoology, 'ANSWER',
        'Keep the unmodified recording and describe edits in its notes.', '2026-12-03 11:08:00'),
    (@m6_seed_q09, @m6_seed_a09, @m6_seed_botany, 'ANSWER',
        'Compare mature and younger bark, and record a measured scale.', '2026-12-03 11:09:00'),
    (@m6_seed_q10, @m6_seed_a10, @m6_seed_botany, 'SUPPLEMENT_REQUEST',
        'Please show the underside and leaf base in focus.', '2026-12-03 11:10:00'),
    (@m6_seed_q10, @m6_seed_a10, @m6_seed_demo, 'SUPPLEMENT',
        'A sharp underside photograph is available in this scenario.', '2026-12-03 12:10:00');

-- Source media and machine result rows remain owned by M1/M4.
INSERT INTO exp_verification_request
    (requester_user_id, identify_result_id, assigned_expert_id, status,
        request_note, created_at, updated_at, version)
VALUES
    (@m6_seed_super, @m6_seed_plant_result, @m6_seed_botany_profile, 'COMPLETED',
        'M6 demo review 01 - Review the machine candidate and leaf evidence.',
        '2026-12-04 08:00:00', '2026-12-04 12:01:00', 4);
SET @m6_seed_v01 = LAST_INSERT_ID();

INSERT INTO exp_verification_request
    (requester_user_id, identify_result_id, assigned_expert_id, status,
        request_note, created_at, updated_at, version)
VALUES
    (@m6_seed_super, @m6_seed_audio_result, @m6_seed_zoology_profile, 'PENDING_SUPPLEMENT',
        'M6 demo review 02 - Review the audio candidate.',
        '2026-12-04 08:01:00', '2026-12-04 10:02:00', 2);
SET @m6_seed_v02 = LAST_INSERT_ID();

INSERT INTO exp_verification_request
    (requester_user_id, identify_result_id, assigned_expert_id, status,
        request_note, created_at, updated_at, version)
VALUES
    (@m6_seed_super, @m6_seed_audio_result, @m6_seed_zoology_profile, 'COMPLETED',
        'M6 demo review 03 - Earlier audio pass before the renewed request.',
        '2026-12-03 08:00:00', '2026-12-03 10:03:00', 2);
SET @m6_seed_v03 = LAST_INSERT_ID();

INSERT INTO exp_verification_request
    (requester_user_id, identify_result_id, request_note, created_at, updated_at)
VALUES
    (@m6_seed_super, @m6_seed_plant_result, 'M6 demo review 04 - Independent follow-up after the first request.',
        '2026-12-05 08:00:00', '2026-12-05 08:00:00');

INSERT INTO biz_verification (request_id, round_no, expert_id, conclusion, confirmed_species_id, opinion,
                              reviewed_at, supplemented_by_user_id, supplemented_at, supplement_body)
VALUES
    (@m6_seed_v01, 1, @m6_seed_botany_profile, 'NEEDS_SUPPLEMENT', NULL, 'Please submit a photograph of the stem.',
        '2026-12-04 10:01:00', @m6_seed_super, '2026-12-04 11:01:00', 'An extra photo shows the stem and scale.'),
    (@m6_seed_v01, 2, @m6_seed_botany_profile, 'CONFIRMED', @m6_seed_species,
        'The supplemented leaf and stem evidence supports Ginkgo.', '2026-12-04 12:01:00', NULL, NULL, NULL),
    (@m6_seed_v02, 1, @m6_seed_zoology_profile, 'NEEDS_SUPPLEMENT', NULL,
        'Please provide the unedited recording.', '2026-12-04 10:02:00', NULL, NULL, NULL),
    (@m6_seed_v03, 1, @m6_seed_zoology_profile, 'INCONCLUSIVE', NULL,
        'The available sample does not distinguish the candidate.', '2026-12-03 10:03:00', NULL, NULL, NULL);

COMMIT;

SELECT status, COUNT(*) AS question_count
FROM exp_question
WHERE title LIKE 'M6 demo %' AND is_deleted = 0
GROUP BY status
ORDER BY status;
