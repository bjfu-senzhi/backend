-- Senzhi M6 expert certification, Q&A and verification schema.
-- Select the team schema after loading the M1, M2 and M4 parent tables.
-- MySQL 8.0.17+, InnoDB. See docs/m6/README.md for the reviewed load order.
-- Approval requested for exp_application, exp_assignment and exp_verification_request.
-- When no action is explicit, InnoDB's default NO ACTION is immediate and restrictive.
-- Omitting the clause on CHECK-participating columns keeps the CHECK and FK compatible.
SET NAMES utf8mb4;

CREATE TABLE exp_profile (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    deleted_at DATETIME NULL,
    deleted_by_user_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_m6_profile_user (user_id),
    CONSTRAINT fk_m6_profile_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_profile_deleted_by FOREIGN KEY (deleted_by_user_id) REFERENCES sys_user (id),
    CONSTRAINT ck_m6_profile_archive CHECK (
        (is_deleted = 0 AND deleted_at IS NULL AND deleted_by_user_id IS NULL) OR
        (is_deleted = 1 AND deleted_at IS NOT NULL AND deleted_by_user_id IS NOT NULL AND deleted_at >= created_at)
    )
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Proposed additional table. Preserves submitted dossiers and decisions across reapplication.
CREATE TABLE exp_application (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    expert_id BIGINT UNSIGNED NOT NULL,
    specialty VARCHAR(120) NOT NULL,
    bio TEXT NOT NULL,
    status VARCHAR(16) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'PENDING_REVIEW',
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by_user_id BIGINT UNSIGNED NULL,
    reviewed_at DATETIME NULL,
    review_note VARCHAR(1000) NULL,
    pending_expert_id BIGINT UNSIGNED GENERATED ALWAYS AS (
        CASE WHEN status = 'PENDING_REVIEW' THEN expert_id ELSE NULL END
    ) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_m6_application_pending (pending_expert_id),
    KEY idx_m6_application_expert (expert_id, submitted_at, id),
    KEY idx_m6_application_queue (status, submitted_at, id),
    CONSTRAINT fk_m6_application_profile FOREIGN KEY (expert_id) REFERENCES exp_profile (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_application_reviewer FOREIGN KEY (reviewed_by_user_id) REFERENCES sys_user (id),
    CONSTRAINT ck_m6_application_text CHECK (
        CHAR_LENGTH(TRIM(specialty)) > 0 AND CHAR_LENGTH(TRIM(bio)) > 0
    ),
    CONSTRAINT ck_m6_application_review CHECK (
        (status = 'PENDING_REVIEW' AND reviewed_by_user_id IS NULL
            AND reviewed_at IS NULL AND review_note IS NULL) OR
        (status = 'APPROVED' AND reviewed_by_user_id IS NOT NULL
            AND reviewed_at IS NOT NULL AND reviewed_at >= submitted_at) OR
        (status = 'REJECTED' AND reviewed_by_user_id IS NOT NULL
            AND reviewed_at IS NOT NULL AND reviewed_at >= submitted_at
            AND review_note IS NOT NULL AND CHAR_LENGTH(TRIM(review_note)) > 0)
    )
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exp_question (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    requester_user_id BIGINT UNSIGNED NOT NULL,
    requested_expert_id BIGINT UNSIGNED NULL,
    requested_specialty VARCHAR(120) NULL,
    title VARCHAR(240) NOT NULL,
    body TEXT NOT NULL,
    observation_id BIGINT UNSIGNED NULL COMMENT 'Logical reference to field_observation.id',
    chat_message_id BIGINT NULL COMMENT 'Signed logical reference to qa_chat_message.id',
    status VARCHAR(24) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'PENDING_ASSIGNMENT',
    visibility VARCHAR(7) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'PRIVATE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT UNSIGNED NOT NULL DEFAULT 0,
    closed_at DATETIME NULL,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    deleted_at DATETIME NULL,
    deleted_by_user_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    KEY idx_m6_question_owner (requester_user_id, is_deleted, created_at, id),
    KEY idx_m6_question_queue (status, is_deleted, created_at, id),
    KEY idx_m6_question_public (visibility, is_deleted, created_at, id),
    KEY idx_m6_question_preference (requested_expert_id),
    KEY idx_m6_question_observation (observation_id),
    KEY idx_m6_question_chat (chat_message_id),
    CONSTRAINT fk_m6_question_preference FOREIGN KEY (requested_expert_id) REFERENCES exp_profile (id) ON DELETE RESTRICT,
    CONSTRAINT ck_m6_question_status CHECK (status IN (
        'PENDING_ASSIGNMENT', 'PENDING_ACCEPTANCE', 'PROCESSING',
        'PENDING_SUPPLEMENT', 'ANSWERED', 'CLOSED'
    )),
    CONSTRAINT ck_m6_question_visibility CHECK (
        visibility = 'PRIVATE' OR (visibility = 'PUBLIC' AND status IN ('ANSWERED', 'CLOSED'))
    ),
    CONSTRAINT ck_m6_question_text CHECK (
        CHAR_LENGTH(TRIM(title)) > 0 AND CHAR_LENGTH(TRIM(body)) > 0
        AND (requested_specialty IS NULL OR CHAR_LENGTH(TRIM(requested_specialty)) > 0)
    ),
    CONSTRAINT fk_m6_question_owner FOREIGN KEY (requester_user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_question_deleted_by FOREIGN KEY (deleted_by_user_id) REFERENCES sys_user (id),
    CONSTRAINT ck_m6_question_closed CHECK (
        (status = 'CLOSED' AND closed_at IS NOT NULL AND closed_at >= created_at) OR
        (status <> 'CLOSED' AND closed_at IS NULL)
    ),
    CONSTRAINT ck_m6_question_archive CHECK (
        (is_deleted = 0 AND deleted_at IS NULL AND deleted_by_user_id IS NULL) OR
        (is_deleted = 1 AND deleted_at IS NOT NULL AND deleted_by_user_id IS NOT NULL
            AND closed_at IS NOT NULL AND deleted_at >= closed_at)
    )
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Proposed additional table. Preserves each offer and enforces a single active assignment.
CREATE TABLE exp_assignment (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    question_id BIGINT UNSIGNED NOT NULL,
    expert_id BIGINT UNSIGNED NOT NULL,
    assigned_by_user_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(12) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'OFFERED',
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at DATETIME NULL,
    decline_reason VARCHAR(1000) NULL,
    completed_at DATETIME NULL,
    active_question_id BIGINT UNSIGNED GENERATED ALWAYS AS (
        CASE WHEN status IN ('OFFERED', 'ACCEPTED') THEN question_id ELSE NULL END
    ) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_m6_assignment_active (active_question_id),
    UNIQUE KEY uk_m6_assignment_membership (id, question_id),
    KEY idx_m6_assignment_expert (expert_id, status, assigned_at, id),
    KEY idx_m6_assignment_question (question_id, assigned_at, id),
    CONSTRAINT fk_m6_assignment_question FOREIGN KEY (question_id) REFERENCES exp_question (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_assignment_expert FOREIGN KEY (expert_id) REFERENCES exp_profile (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_assignment_admin FOREIGN KEY (assigned_by_user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT ck_m6_assignment_status CHECK (
        (status = 'OFFERED' AND responded_at IS NULL AND decline_reason IS NULL
            AND completed_at IS NULL) OR
        (status = 'ACCEPTED' AND responded_at IS NOT NULL AND responded_at >= assigned_at
            AND decline_reason IS NULL AND completed_at IS NULL) OR
        (status = 'DECLINED' AND responded_at IS NOT NULL AND responded_at >= assigned_at
            AND decline_reason IS NOT NULL AND CHAR_LENGTH(TRIM(decline_reason)) > 0
            AND completed_at IS NULL) OR
        (status = 'COMPLETED' AND responded_at IS NOT NULL AND responded_at >= assigned_at
            AND decline_reason IS NULL AND completed_at IS NOT NULL AND completed_at >= responded_at)
    )
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE exp_reply (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    question_id BIGINT UNSIGNED NOT NULL,
    assignment_id BIGINT UNSIGNED NOT NULL,
    author_user_id BIGINT UNSIGNED NOT NULL,
    reply_type VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL,
    body TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_m6_reply_question (question_id, created_at, id),
    KEY idx_m6_reply_assignment (assignment_id, question_id),
    CONSTRAINT fk_m6_reply_assignment FOREIGN KEY (assignment_id, question_id)
        REFERENCES exp_assignment (id, question_id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_reply_author FOREIGN KEY (author_user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT ck_m6_reply_type CHECK (
        reply_type IN ('COMMENT', 'SUPPLEMENT_REQUEST', 'SUPPLEMENT', 'ANSWER')
    ),
    CONSTRAINT ck_m6_reply_text CHECK (CHAR_LENGTH(TRIM(body)) > 0)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Proposed additional table. Separates request state and locking from review decisions.
CREATE TABLE exp_verification_request (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    requester_user_id BIGINT UNSIGNED NOT NULL,
    identify_result_id BIGINT UNSIGNED NULL,
    observation_id BIGINT UNSIGNED NULL COMMENT 'Logical reference to field_observation.id',
    assigned_expert_id BIGINT UNSIGNED NULL,
    status VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL DEFAULT 'PENDING_REVIEW',
    request_note TEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT UNSIGNED NOT NULL DEFAULT 0,
    is_deleted TINYINT(1) NOT NULL DEFAULT 0,
    deleted_at DATETIME NULL,
    deleted_by_user_id BIGINT UNSIGNED NULL,
    PRIMARY KEY (id),
    KEY idx_m6_vrequest_owner (requester_user_id, is_deleted, created_at, id),
    KEY idx_m6_vrequest_work (assigned_expert_id, status, is_deleted, created_at, id),
    KEY idx_m6_vrequest_identify (identify_result_id, created_at, id),
    KEY idx_m6_vrequest_observation (observation_id, created_at, id),
    CONSTRAINT fk_m6_vrequest_expert FOREIGN KEY (assigned_expert_id) REFERENCES exp_profile (id),
    CONSTRAINT fk_m6_vrequest_owner FOREIGN KEY (requester_user_id) REFERENCES sys_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_vrequest_deleted_by FOREIGN KEY (deleted_by_user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_m6_vrequest_identify FOREIGN KEY (identify_result_id) REFERENCES ai_identify_result (id),
    CONSTRAINT ck_m6_vrequest_source CHECK (
        (identify_result_id IS NOT NULL AND observation_id IS NULL) OR
        (identify_result_id IS NULL AND observation_id IS NOT NULL)
    ),
    CONSTRAINT ck_m6_vrequest_status CHECK (
        status = 'PENDING_REVIEW' OR
        (status IN ('PENDING_SUPPLEMENT', 'COMPLETED') AND assigned_expert_id IS NOT NULL)
    ),
    CONSTRAINT ck_m6_vrequest_text CHECK (CHAR_LENGTH(TRIM(request_note)) > 0),
    CONSTRAINT ck_m6_vrequest_archive CHECK (
        (is_deleted = 0 AND deleted_at IS NULL AND deleted_by_user_id IS NULL) OR
        (is_deleted = 1 AND deleted_at IS NOT NULL AND deleted_by_user_id IS NOT NULL
            AND deleted_at >= created_at AND status = 'COMPLETED')
    )
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE biz_verification (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    request_id BIGINT UNSIGNED NOT NULL,
    round_no INT UNSIGNED NOT NULL,
    expert_id BIGINT UNSIGNED NOT NULL,
    conclusion VARCHAR(20) COLLATE utf8mb4_0900_bin NOT NULL,
    confirmed_species_id BIGINT UNSIGNED NULL,
    opinion TEXT NOT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    supplemented_by_user_id BIGINT UNSIGNED NULL,
    supplemented_at DATETIME NULL,
    supplement_body TEXT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_m6_verification_round (request_id, round_no),
    KEY idx_m6_verification_expert (expert_id, reviewed_at, id),
    KEY idx_m6_verification_species (confirmed_species_id, reviewed_at, id),
    CONSTRAINT fk_m6_verification_request FOREIGN KEY (request_id) REFERENCES exp_verification_request (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_verification_expert FOREIGN KEY (expert_id) REFERENCES exp_profile (id) ON DELETE RESTRICT,
    CONSTRAINT fk_m6_verification_species FOREIGN KEY (confirmed_species_id) REFERENCES bio_species (id),
    CONSTRAINT fk_m6_verification_supplementer FOREIGN KEY (supplemented_by_user_id) REFERENCES sys_user (id),
    CONSTRAINT ck_m6_verification_supplement CHECK (
        (supplemented_by_user_id IS NULL AND supplemented_at IS NULL AND supplement_body IS NULL) OR
        (conclusion = 'NEEDS_SUPPLEMENT' AND supplemented_by_user_id IS NOT NULL
            AND supplemented_at IS NOT NULL AND supplemented_at >= reviewed_at
            AND supplement_body IS NOT NULL AND CHAR_LENGTH(TRIM(supplement_body)) > 0)
    ),
    CONSTRAINT ck_m6_verification_outcome CHECK (
        conclusion = 'CONFIRMED' OR
        (conclusion IN ('NEEDS_SUPPLEMENT', 'INCONCLUSIVE') AND confirmed_species_id IS NULL)
    ),
    CONSTRAINT ck_m6_verification_round CHECK (round_no > 0),
    CONSTRAINT ck_m6_verification_text CHECK (CHAR_LENGTH(TRIM(opinion)) > 0)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
