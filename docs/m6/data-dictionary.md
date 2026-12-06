# M6 data dictionary

The schema targets MySQL 8.0.17 or later with InnoDB. The default table character set and collation are `utf8mb4` and `utf8mb4_0900_ai_ci`. Status, visibility, reply type and conclusion tokens use the exact, case-sensitive `utf8mb4_0900_bin` collation. Date columns use the team's `DATETIME` convention. Use strict SQL mode and a consistent session timezone across modules.

`PK` means primary key. `FK` means a physical foreign key. `Logical` means an indexed source ID whose existence, status and ownership the owner service validates. The physical foreign keys have restrictive deletion behavior. MySQL may create support indexes where an existing index does not cover the FK. A dash in the default column indicates a required value. See [integration-contract.md](integration-contract.md) for shared table columns and service boundaries.

## exp_profile

One stable expert identity per user. The latest approved application supplies the approved professional details. Effective authorization also uses the shared role and enabled account.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Stable M6 expert ID |
| `user_id` | BIGINT UNSIGNED | NOT NULL, UNIQUE, FK to `sys_user.id` | — | Account bound to the identity |
| `created_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Identity creation time |
| `updated_at` | DATETIME | NOT NULL, auto-updated | CURRENT_TIMESTAMP | Last profile write time |
| `is_deleted` | TINYINT(1) | NOT NULL, 0 or 1 | 0 | Marks the row as archived |
| `deleted_at` | DATETIME | Nullable, requires `is_deleted = 1` and a deletion actor, at or after creation | NULL | Time removed from active use |
| `deleted_by_user_id` | BIGINT UNSIGNED | Nullable, paired with `deleted_at`, FK to `sys_user.id` | NULL | Account that archived the profile |

## exp_application

Lead approval required for this additional table.

One submitted application and its decision. A new submission creates another row. Proof files link through `sys_file_relation` using proposed business type `EXPERT_CERT`.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Application ID |
| `expert_id` | BIGINT UNSIGNED | NOT NULL, FK to `exp_profile.id` | — | Applying expert identity |
| `specialty` | VARCHAR(120) | NOT NULL, nonblank | — | Submitted field of expertise |
| `bio` | TEXT | NOT NULL, nonblank | — | Submitted professional biography |
| `status` | VARCHAR(16) | NOT NULL, see review rules below | PENDING_REVIEW | Certification decision state |
| `submitted_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Submission time |
| `reviewed_by_user_id` | BIGINT UNSIGNED | Nullable, FK to `sys_user.id` | NULL | Actual administrator account |
| `reviewed_at` | DATETIME | Nullable, at or after submission when decided | NULL | Decision time |
| `review_note` | VARCHAR(1000) | Nullable, nonblank for rejection | NULL | Administrator’s decision feedback |
| `pending_expert_id` | BIGINT UNSIGNED | Nullable virtual generated column, UNIQUE | Generated | Expert ID for `PENDING_REVIEW` only |

`PENDING_REVIEW` has no reviewer, review time or note. `APPROVED` and `REJECTED` require a reviewer and decision time. Indexes on `(expert_id, submitted_at, id)` and `(status, submitted_at, id)` support dossier history and the certification queue.

## exp_question

One user question and its current status. Initial attachments link through `sys_file_relation` using proposed business type `EXPERT_Q`.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Question ID |
| `requester_user_id` | BIGINT UNSIGNED | NOT NULL, FK to `sys_user.id` | — | Question owner |
| `requested_expert_id` | BIGINT UNSIGNED | Nullable, FK to `exp_profile.id` | NULL | Preferred expert for routing |
| `requested_specialty` | VARCHAR(120) | Nullable, nonblank if present | NULL | Requested direction for routing |
| `title` | VARCHAR(240) | NOT NULL, nonblank | — | Searchable question title |
| `body` | TEXT | NOT NULL, nonblank | — | Question and observation context |
| `observation_id` | BIGINT UNSIGNED | Nullable, logical link to `field_observation.id` | NULL | Linked observation |
| `chat_message_id` | BIGINT (signed) | Nullable, logical link to `qa_chat_message.id` | NULL | Original M3 assistant answer for a transfer |
| `status` | VARCHAR(24) | NOT NULL, six values below | PENDING_ASSIGNMENT | Current question status |
| `visibility` | VARCHAR(7) | NOT NULL, PRIVATE or PUBLIC, PUBLIC requires ANSWERED or CLOSED | PRIVATE | Owner’s visibility choice |
| `created_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Submission time |
| `updated_at` | DATETIME | NOT NULL, auto-updated | CURRENT_TIMESTAMP | Latest aggregate write time |
| `version` | BIGINT UNSIGNED | NOT NULL | 0 | Optimistic concurrency version |
| `closed_at` | DATETIME | Nullable, present only for CLOSED and at or after creation | NULL | Time the requester confirmed resolution |
| `is_deleted` | TINYINT(1) | NOT NULL, 0 or 1 | 0 | Marks the row as archived |
| `deleted_at` | DATETIME | Nullable, requires `is_deleted = 1` and a deletion actor, requires CLOSED and time at or after closure | NULL | Logical deletion time |
| `deleted_by_user_id` | BIGINT UNSIGNED | Nullable, paired with `deleted_at`, FK to `sys_user.id` | NULL | Account that archived the question |

Status values are `PENDING_ASSIGNMENT`, `PENDING_ACCEPTANCE`, `PROCESSING`, `PENDING_SUPPLEMENT`, `ANSWERED` and `CLOSED`. The owner, queue and public indexes use `(requester_user_id, is_deleted, created_at, id)`, `(status, is_deleted, created_at, id)` and `(visibility, is_deleted, created_at, id)` respectively. The three optional links each have a single-column index.

## exp_assignment

Lead approval required for this additional table.

One offer and its outcome. An offered or accepted assignment occupies the current assignment slot.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Assignment ID |
| `question_id` | BIGINT UNSIGNED | NOT NULL, FK to `exp_question.id` | — | Assigned question |
| `expert_id` | BIGINT UNSIGNED | NOT NULL, FK to `exp_profile.id` | — | Offered or accepting expert |
| `assigned_by_user_id` | BIGINT UNSIGNED | NOT NULL, FK to `sys_user.id` | — | Actual dispatching administrator |
| `status` | VARCHAR(12) | NOT NULL, OFFERED, ACCEPTED, DECLINED or COMPLETED | OFFERED | State of this assignment |
| `assigned_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Offer time |
| `responded_at` | DATETIME | Nullable, required after OFFERED, at or after dispatch | NULL | Acceptance or decline time |
| `decline_reason` | VARCHAR(1000) | Nullable, required and nonblank for DECLINED, NULL otherwise | NULL | Expert’s decline reason |
| `completed_at` | DATETIME | Nullable, required only for COMPLETED, at or after response | NULL | Question closure time |
| `active_question_id` | BIGINT UNSIGNED | Nullable virtual generated column, UNIQUE | Generated | Question ID for OFFERED or ACCEPTED only |

`(id, question_id)` is a unique FK target for the reply membership check. `(expert_id, status, assigned_at, id)` supports the workbench and `(question_id, assigned_at, id)` supports assignment history.

## exp_reply

One immutable conversation turn in an accepted assignment. Turn attachments link through `sys_file_relation` using proposed business type `EXPERT_REPLY`.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Turn ID |
| `question_id` | BIGINT UNSIGNED | NOT NULL, part of composite assignment FK | — | Parent question |
| `assignment_id` | BIGINT UNSIGNED | NOT NULL, `(assignment_id, question_id)` FK to `exp_assignment(id, question_id)` | — | Assignment under which the turn was written |
| `author_user_id` | BIGINT UNSIGNED | NOT NULL, FK to `sys_user.id` | — | Account that wrote the turn |
| `reply_type` | VARCHAR(20) | NOT NULL, COMMENT, SUPPLEMENT_REQUEST, SUPPLEMENT or ANSWER | — | Kind of turn |
| `body` | TEXT | NOT NULL, nonblank | — | Turn text or context for attached material |
| `created_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Turn time |

`(question_id, created_at, id)` orders the conversation and `(assignment_id, question_id)` supports the composite FK.

## exp_verification_request

Lead approval required for this additional table.

One request for professional review of a single upstream source. Initial review evidence links through `sys_file_relation` using proposed business type `EXPERT_VERIFY`.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Review request ID |
| `requester_user_id` | BIGINT UNSIGNED | NOT NULL, FK to `sys_user.id` | — | Account requesting review |
| `identify_result_id` | BIGINT UNSIGNED | Nullable, FK to `ai_identify_result.id`, exactly one source required | NULL | Original machine result |
| `observation_id` | BIGINT UNSIGNED | Nullable, logical link to `field_observation.id`, exactly one source required | NULL | Original observation |
| `assigned_expert_id` | BIGINT UNSIGNED | Nullable, FK to `exp_profile.id`, required after PENDING_REVIEW | NULL | Current reviewer |
| `status` | VARCHAR(20) | NOT NULL, PENDING_REVIEW, PENDING_SUPPLEMENT or COMPLETED | PENDING_REVIEW | Current request status |
| `request_note` | TEXT | NOT NULL, nonblank | — | User’s reason and background |
| `created_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Request time |
| `updated_at` | DATETIME | NOT NULL, auto-updated | CURRENT_TIMESTAMP | Latest aggregate write time |
| `version` | BIGINT UNSIGNED | NOT NULL | 0 | Optimistic concurrency version |
| `is_deleted` | TINYINT(1) | NOT NULL, 0 or 1 | 0 | Marks the row as archived |
| `deleted_at` | DATETIME | Nullable, requires `is_deleted = 1` and a deletion actor, requires COMPLETED and time at or after creation | NULL | Logical deletion time |
| `deleted_by_user_id` | BIGINT UNSIGNED | Nullable, paired with `deleted_at`, FK to `sys_user.id` | NULL | Account that archived the request |

Indexes on `(requester_user_id, is_deleted, created_at, id)` and `(assigned_expert_id, status, is_deleted, created_at, id)` support personal history and queues. Source history uses `(identify_result_id, created_at, id)` and `(observation_id, created_at, id)`.

## biz_verification

One immutable expert conclusion in an ordered review history.

| Column | Type | Constraints | Default | Meaning |
|---|---|---|---|---|
| `id` | BIGINT UNSIGNED | PK, AUTO_INCREMENT | Generated | Review decision ID |
| `request_id` | BIGINT UNSIGNED | NOT NULL, FK to `exp_verification_request.id` | — | Parent review request |
| `round_no` | INT UNSIGNED | NOT NULL, positive, unique per request | — | Review round number |
| `expert_id` | BIGINT UNSIGNED | NOT NULL, FK to `exp_profile.id` | — | Expert that made this decision |
| `conclusion` | VARCHAR(20) | NOT NULL, CONFIRMED, NEEDS_SUPPLEMENT or INCONCLUSIVE | — | Expert decision |
| `confirmed_species_id` | BIGINT UNSIGNED | Nullable, FK to `bio_species.id`, permitted only for CONFIRMED | NULL | Confirmed species for identification |
| `opinion` | TEXT | NOT NULL, nonblank | — | Expert reasoning or requested evidence |
| `reviewed_at` | DATETIME | NOT NULL | CURRENT_TIMESTAMP | Decision time |
| `supplemented_by_user_id` | BIGINT UNSIGNED | Nullable, FK to `sys_user.id` | NULL | Actual requester submitting the evidence |
| `supplemented_at` | DATETIME | Nullable, at or after decision time when present | NULL | Response time for the evidence request |
| `supplement_body` | TEXT | Nullable, nonblank when present | NULL | Supplemental explanation or context for approved file links |

`(request_id, round_no)` orders the review history. `(expert_id, reviewed_at, id)` and `(confirmed_species_id, reviewed_at, id)` support review history filters. The service requires a species ID for confirmation on a species identification workflow.

All supplement columns are null until the requester supplies evidence for the latest `NEEDS_SUPPLEMENT` decision. The guarded write fills the three columns together. Supplement attachments use the proposed `EXPERT_VERIFY_SUPPLEMENT` business type and this round's ID.
