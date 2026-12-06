# M6 integration contract

This contract aligns the M6 database package with the backend main snapshot supplied for review. The group uses MySQL with `senzhi_db` as its normal shared schema. M6 owns writes to its seven tables and calls public services for other modules. New service behavior and interface values identified as proposals require the corresponding owner's approval.

## What changed from the standalone design

| Area | Standalone design | Group-aligned design |
|---|---|---|
| Core tables | `expert_profile`, `expert_question`, `expert_reply`, `verification` | `exp_profile`, `exp_question`, `exp_reply`, `biz_verification`, matching the M6 module README |
| Supporting tables | Separate application, assignment, transition, verification request, and verification supplement tables | `exp_application`, `exp_assignment`, and `exp_verification_request`. One response to a supplement request is recorded on the original `biz_verification` round. Shared audit and history integration belongs to M9. |
| Shared schema | Provisional names and local mocks, with a separate migration for parent keys | Restrictive foreign keys to compatible M1, M2, and M4 parents in the group DDL. M3 and M8 source links use owner-validated logical references. |
| Files | Mock polymorphic links with a per-link publication flag | M1 `sys_file_relation` with M1 file scopes and approved business types. Public M6 Q&A projects sanitized question and answer text. |
| Inbox | M6 outbox and a proposed shared event key | M5 `NotificationService.send` participates in the same transaction. The M5 schema has neither an event-key column nor an event-key uniqueness constraint. |

Repository conventions come from `AGENTS.md`, the root `README.md`, `sql/README.md`, `docs/README.md`, and `src/main/java/edu/bjfu/senzhi/backend/module/expert/README.md`. Service contracts below are grouped by their module packages under `src/main/java/edu/bjfu/senzhi/backend/module/`.

## Physical and logical dependencies

| Owner | Observed main schema | M6 boundary |
|---|---|---|
| M1 identity and authorization | `sql/01_schema.sql` defines `sys_user.id` and `sys_role.id` as `BIGINT UNSIGNED`. The unique `sys_user_role` user/role pair stores role bindings. | M6 person references target `sys_user.id` with restrictive foreign keys. Enabled-account checks and role synchronization use M1. |
| M1 files | `sys_file` stores `uploader_id`, `access_scope`, `org_id`, and `is_deleted`. `sys_file_relation` is unique on `(biz_type, biz_id, file_id)` and carries ordering and creator metadata. | A file relation connects a shared file to an approved M6 business target. Each target and operation has its own authorization check. |
| M2 species | `sql/m2_species_taxonomy.sql` defines `bio_species.id BIGINT UNSIGNED` and species publication status and logical deletion fields. | A verification round can point at `bio_species.id`. M2 controls whether a species can be selected or disclosed. |
| M3 AI Q&A | `sql/m3_kg_qa.sql` declares `qa_chat_message.id BIGINT` and begins with `USE senzhi`. Session ownership comes from `qa_chat_session.user_id`. | Store a signed, logical source message ID. M3 resolves the eligible source within the requester's session. Confirm schema convergence and retention before considering a foreign key. |
| M4 identification | `sql/m4_identify_sample.sql` defines `ai_identify_result.id BIGINT UNSIGNED`. `task_id` joins to `ai_identify_task`, which carries `user_id`, type, status, and logical deletion. | A verification request can reference a result ID with a restrictive foreign key. Ownership, current eligibility, and source projection are M4 concerns. |
| M5 notification | `sql/m5_community_notification.sql` creates `sys_notification` with recipient, type, subject, link, read state, and deletion state. | Call M5 directly in the successful state-changing transaction. M5 owns inbox rows and read state. |
| M7 organization, planning and scope | The M8 DDL documents logical relationships to M7 unit, task, work area, and survey site IDs. The main snapshot lacks an M7 bootstrap establishing these dependencies. | Agree on membership and administrator scopes, M8 deployment readiness, and delegated field access before enabling this integration. |
| M8 observation | `sql/08_field_exec_schema.sql` defines `field_observation.id BIGINT UNSIGNED`, `executor_id`, `unit_id`, `status`, and `is_deleted`. | Store a logical observation reference. M8 resolves ownership, accepted source states, and permitted visibility. |
| M9 audit and history | Its module README names `sys_operation_log`, `sys_biz_history`, `@AuditLog`, and `BizHistoryService`. Main contains documentation and AOP setup for those plans. | Agree on the actual service and schema once M9 publishes them. M6 operational rows preserve the facts needed for most local history reads. |

Load the M1, M2, and M4 parent tables before the M6 DDL. Running the notification flow additionally requires the M5 script and service. The M3 AI source is stored in `exp_question.chat_message_id`. M8 links use `observation_id` on `exp_question` and `exp_verification_request`. Their owners control deletion and projection, so an unavailable source is returned as unavailable under the business authorization rules. A logical link never grants independent source access.

### Shared column crosswalk

The types and nullability below are taken from the owner scripts listed above. Multiple names preceding a type share that definition.

| Table | Columns declared `NOT NULL` | Columns that permit `NULL` |
|---|---|---|
| `sys_user` | `status TINYINT(1)`, `is_deleted TINYINT(1)` | — |
| `sys_role` | `role_code VARCHAR(32)` unique, `data_scope VARCHAR(32)`, `is_super_admin TINYINT(1)`, `status TINYINT(1)` | — |
| `sys_user_role` | `user_id`, `role_id` both `BIGINT UNSIGNED` and unique as a pair, `granted_at DATETIME` | `granted_by BIGINT UNSIGNED` |
| `sys_file` | `uploader_id`, `file_size` both `BIGINT UNSIGNED`, `storage_path VARCHAR(512)`, `access_scope VARCHAR(32)`, `is_deleted TINYINT(1)` | `org_id BIGINT UNSIGNED` |
| `sys_file_relation` | `biz_type VARCHAR(64)`, `biz_id`, `file_id`, `created_by` all `BIGINT UNSIGNED`, `sort_order INT` | — |
| `bio_species` | `cn_name VARCHAR(100)`, `status TINYINT(1)`, `is_deleted TINYINT(1)` | — |
| `ai_identify_task` | `user_id`, `file_id` both `BIGINT UNSIGNED`, `identify_type VARCHAR(32)`, `status VARCHAR(16)` | `target_count INT UNSIGNED` |
| `ai_identify_result` | `task_id BIGINT UNSIGNED`, `score DECIMAL(5,2)`, `is_deleted TINYINT(1)` | `species_id BIGINT UNSIGNED` |
| `field_observation` | `executor_id BIGINT UNSIGNED`, `status VARCHAR(32)`, `is_deleted TINYINT(1)` | `unit_id BIGINT UNSIGNED`, `lng`, `lat` both `DECIMAL(9,6)` |
| `qa_chat_session` | `id`, `user_id` both signed `BIGINT`, `is_deleted TINYINT` | — |
| `qa_chat_message` | `id`, `session_id` both signed `BIGINT`, `role VARCHAR(16)`, `content TEXT`, `is_deleted TINYINT` | `answer_mode VARCHAR(16)` |
| `qa_answer_reference` | `message_id`, `ref_id` both signed `BIGINT`, `ref_type VARCHAR(16)`, `ref_title VARCHAR(128)` | `ref_url VARCHAR(255)` |
| `sys_notification` | `recipient_id BIGINT UNSIGNED`, `type VARCHAR(32)`, `title VARCHAR(200)`, `content VARCHAR(1000)`, `is_read`, `is_deleted` both `TINYINT(1)`, `created_at`, `updated_at` both `DATETIME` | `biz_type VARCHAR(32)`, `biz_id BIGINT UNSIGNED`, `link_url VARCHAR(500)`, `read_at DATETIME` |

## M1 account checks and certification handoff

**Verified signatures**

```java
LoginUser UserQueryService.getLoginUser(Long userId);
Set<String> UserQueryService.findRoleCodes(Long userId);
boolean UserQueryService.isEnabledUser(Long userId);
boolean UserQueryService.isActiveSuperAdmin(Long userId);
AdminUserVO AdminUserService.getDetail(Long userId);
List<RoleVO> AdminUserService.listRoles();
void AdminUserService.grantRoles(Long userId, GrantRolesRequest request);
```

The following static methods are defined in `src/main/java/edu/bjfu/senzhi/backend/common/security/AuthContext.java`.

```java
static LoginUser AuthContext.get();
static LoginUser AuthContext.requireLoginUser();
static Long AuthContext.getCurrentUserId();
static Long AuthContext.getCurrentUserIdOrNull();
static boolean AuthContext.isSuperAdmin();
static boolean AuthContext.hasRole(RoleCode roleCode);
static boolean AuthContext.hasAnyRole(RoleCode... roleCodes);
```

`AuthInterceptor` refreshes the session identity through `UserQueryService.getLoginUser` in the configured application. `requireLoginUser` and `getCurrentUserId` raise the unauthorized exception if no user is bound. Use the actual authenticated account and server-resolved acting role. Require an enabled account, active M6 profile, effective `EXPERT` role, and assignment scope for expert commands. `findRoleCodes` alone does not establish that an account is enabled. M1 role codes are `USER`, `EXPERT`, `FIELD_WORKER`, `ORG_ADMIN`, `SYS_ADMIN`, and `SUPER_ADMIN`. A guest has no account role.

`GrantRolesRequest.roleIds` is the complete replacement set of role IDs. The implementation reads the current IDs, computes additions and removals, and checks the caller and last-active-super-admin invariant where applicable. Passing a single `EXPERT` ID can remove other roles. M1 `getDetail` retrieves current assignments and `listRoles` resolves the role code to its ID. A standalone read, merge, and call sequence can overwrite a concurrent grant because an M6 application lock does not serialize the M1 administration endpoint.

Preferred integration is an M1-owned additive, idempotent expertise grant using the same account/role synchronization for all M1 writers, or a versioned replace contract with a stale-write check. Until M1 approves one of those paths, application approval that grants entitlement stays gated. An explicitly agreed replacement adapter must lock or validate its version within M1, read the current role set there, add the looked-up `EXPERT` ID, and preserve every other role. M6 authorizes the reviewer and rechecks the applicant's enabled status before approval. An M1 foreign-reference row only establishes account identity.

Where both services use the repository's configured `DataSourceTransactionManager`, use one Spring transaction for the guarded application decision, effective M1 grant, and corresponding M5 notification. Ensure the role operation participates and let errors roll back the whole action. If multiple flows touch M1 and M6 records, agree on a common lock order. A direct administrative expert grant needs a coordinated M6 profile and audit policy. Revocation or account disablement blocks new actions immediately through the shared identity checks. Active work then follows an agreed reassignment or escalation procedure within the six question states.

## M1 attachment operations

**Verified signatures**

```java
FileVO FileService.upload(MultipartFile file, String accessScope, Long orgId);
FileVO FileService.getMeta(Long fileId);
FileDownload FileService.openDownload(Long fileId);
void FileService.bindToBiz(Long fileId, String bizType, Long bizId, Integer sortOrder);
List<FileVO> FileService.listByBiz(String bizType, Long bizId);
void FileService.deleteLogical(Long fileId);
```

| Business type | Target | Status |
|---|---|---|
| `EXPERT_CERT` | `exp_application.id` | Named by M1 DDL. Confirm that the target is an application attempt. |
| `EXPERT_Q` | `exp_question.id` | Named by M1 DDL. |
| `EXPERT_REPLY` | `exp_reply.id` | Proposed for conversation or question supplements. |
| `EXPERT_VERIFY` | `exp_verification_request.id` | Proposed for initial verification evidence. |
| `EXPERT_VERIFY_SUPPLEMENT` | `biz_verification.id` | Proposed for material submitted in response to that round's request. |

Require at least one authorized proof file for a certification application. Stage uploads first, then bind appropriate file IDs inside the business transaction after validating their target ownership and upload scope. `bindToBiz` uses uploader or platform-administrator write authorization and updates ordering when the same link already exists. The unique relation key remains the database guard for concurrent binds. The shared `FileController` generic bind endpoint currently enforces file write access with no M6 target check. Ask M1 to reserve the M6 business types for trusted M6 commands or to delegate target authorization. Treat relations from unreviewed generic binds as untrusted for M6 evidence.

`FileServiceImpl` applies file ACLs to metadata, preview, and download. `PUBLIC` is publicly readable. `PRIVATE` is readable by the uploader and platform administrators. `ORG` requires organization membership or platform-administrator access. In this snapshot `UserQueryServiceImpl` populates an empty organization set. `listByBiz` authenticates and filters by file ACL, without resolving the M6 target's permissions. A relation therefore provides no assigned-expert access to a requester's or another expert's private file.

M6 must check the target permission on each file operation. For private evidence, enable participant media access only after M1 provides a business-scoped metadata and download mechanism that checks the M6 link, active assignment, and actual viewer. The integration must also cover the generic serving routes and administrative scope. Use private uploads for private evidence and keep workbench attachment reads fail-closed while the required authorization is missing. A public question remains a sanitized text projection, and a published question cannot widen the original file scope. Keep certification proof, supplement evidence, sensitive locations, and joined AI or observation details on authorized routes.

## M2, M4 and M8 source reads

**Verified signatures**

```java
SpeciesBriefVO SpeciesReadService.getBrief(Long speciesId);
boolean SpeciesReadService.exists(Long speciesId);
List<SpeciesBriefVO> SpeciesReadService.listBriefByIds(Collection<Long> speciesIds);
IdentifyTaskSnapshot IdentifyTaskLookupService.find(Long taskId);
IdentifyTaskVO IdentifyService.getDetail(Long taskId, Long userId, boolean admin);
ObservationVO ObservationService.detail(Long id, Long unitId, boolean admin);
```

**Species.** `SpeciesReadService.getBrief` excludes logically deleted rows through the M2 mapper and returns status. Existence alone does not establish publication or eligibility. Confirm the selectable statuses with M2. A species-targeted confirmed review requires an eligible species ID. A confirmed non-species result such as a count can omit it. The verification record remains a separate conclusion and preserves the immutable original identification result.

**Identification.** `IdentifyTaskLookupService.find` accepts a task ID and returns only a task snapshot with owner, type, and status. `IdentifyService.getDetail` accepts a task ID, enforces task ownership or the trusted administrator flag, and returns result IDs among its candidates. Main exports no result-ID-only lookup. If the agreed M6 command supplies both task and result IDs, get task detail under the actual requester's scope and match the exact candidate ID before writing a request. For result-ID-only commands or delegated expert workbench reads, M4 needs an owner-approved lookup that resolves the candidate's task, owner, source mode, current eligibility, and a safe projection. Keep delegated review scope distinct from task ownership. Pass administrative flags only from trusted, authorized server decisions. See `docs/m4-identify-sample-api.md`.

**Observation.** `ObservationService.detail` is unit-scoped only when the caller provides a non-null unit ID and the admin flag is false. Its VO includes `executorId`, status, and precise coordinates, with no unit ID field. This signature by itself cannot establish requester ownership, project access, public visibility, or a delegated M6 workbench scope. Require the authenticated requester to match `executorId` for personal submissions and enforce the real M7/M8 organization or project scope. Agree with M7/M8 on an authorized lookup that resolves unit, task and requester scope, source eligibility, and viewer-specific field masks. Pass a server-derived scope and use the minimum source fields. Defer broader workbench and cross-unit source reads until the owners confirm this path. Keep the original `field_observation` under M8 control.

## M3 AI escalation

Main exposes `QaAnswerVO QaService.transferToExpert(Long userId, Long messageId, String background)` at `POST /api/qa/messages/{messageId}/transfer`. `QaServiceImpl` loads active rows, requires an `ASSISTANT` message in the authenticated user's session, and validates at least five trimmed background characters. It inserts a `TRANSFER` chat-message marker and returns that marker ID as `answerMsgId`, with response mode `TRANSFER`. The SQL column comment names `USER` and `ASSISTANT`. Its `VARCHAR` also permits the marker created in Java. The source contains a TODO for M6 and has no implemented expert create interface or reflective bean lookup. See `docs/m3-kg-qa-api.md` and the M3 service and mapper.

The following internal Java interface shape is proposed for M3/M6 review.

```java
// edu.bjfu.senzhi.backend.module.expert.service.ExpertQuestionCreateService
Long createFromQa(Long requesterUserId, Long answerMessageId, String title, String body);
```

M3 supplies the authenticated requester ID, original active `ASSISTANT` message ID, and checked question context including the user's background. M6 creates the private question in `PENDING_ASSIGNMENT` and returns its ID. Store the original answer ID as source provenance so a later lookup reaches the M3-owned answer and citations. Keep the `TRANSFER` marker ID available under the current M3 response contract. Agree in Apifox before adding a separate expert question ID or changing what success promises. Resolving M3 material for other users from an M6 detail endpoint requires an explicit owner-approved projection.

When enabled, the public Spring service should join the caller's default `REQUIRED` transaction if M3 and M6 use the same data source. Create the expert question and transfer marker atomically and fail the whole transfer if either write fails. The current endpoint has no idempotency key and the M6 reference supports multiple questions from one answer. M3 and M6 should decide whether retrying the same transfer returns an existing question or opens a separate case, then agree on the key and concurrency behavior.

## M5 inbox integration

**Verified signature**

```java
Long NotificationService.send(Long recipientId, String type, String title, String content,
                              String bizType, Long bizId, String linkUrl);
```

`NotificationServiceImpl.send` inserts an unread row in a Spring transaction with `rollbackFor = Exception.class` and default `REQUIRED` propagation. The M5 DDL names `EXPERT_TASK` and `EXPERT_REPLY` as type examples. It has a free-form `biz_type` and no declared list of M6 subject codes. Agree on the final types, business target keys, deep links, and recipient fan-out with M5. Length limits are 32 for type and business type, 200 for title, 1000 for content, and 500 for the link.

| Action | Suggested M5 type and subject | Recipient |
|---|---|---|
| Application submitted or reviewed | Proposed `EXPERT_CERT` type and `EXPERT_CERT` subject with application ID | Scoped reviewers on submission, applicant on approval or rejection |
| Question assigned or refused | `EXPERT_TASK` with proposed `EXPERT_Q` subject and question ID | Offered expert on assignment, scoped queue owner on refusal |
| Question supplement requested or received | `EXPERT_TASK` with `EXPERT_Q` subject and question ID | Requester or accepted expert, respectively |
| Final question answer | `EXPERT_REPLY` with `EXPERT_Q` subject and question ID | Requester |
| Verification assignment, evidence or decision | `EXPERT_TASK` with proposed `EXPERT_VERIFY` subject and request ID | Assigned expert on assignment or evidence, requester on evidence request or final decision |

Run the guarded M6 action first. Send only after the parent update succeeds and all required business writes and permission checks pass, within the same transaction. A losing compare-and-set or stale request returns a conflict without notification. An uncaught failure rolls back both the M6 state and the M5 write when they share the configured transaction manager. A repeatable non-state event or a retry after an uncertain commit still needs command-level deduplication if the application allows it. Notifications carry generic text and an authorization-checked link. M5 owns notification read state and recipient-scoped access.

## History, API and approvals

Retain assignment offers and their response times and actors, the reply order and author, and the owner's close time on the question. Keep per-attempt reviewer records and complete verification rounds. These rows reconstruct the principal workflow actions. Main has no Java `AuditLog` annotation or `BizHistoryService` implementation. M9 must publish the shared contract for exact old/new state edges, actual actor and acting role, reason, time, cross-unit details, and per-item bulk results. Agree on transactional history writes, failure handling, archive semantics, and how to keep sensitive material out of operation logs before enabling audit integration. The package creates no M9 tables.

The repository's `.apifox/settings.json` identifies Senzhi Platform API project `9108143`, branch `main`. This review used the local API documents and controllers. Main supplies an M2 OpenAPI export and Markdown contracts for M1, M3, M4, and M5. M6 routes and payloads require team approval and a matching Apifox export. Use the shared `{ code, message, data }` response, server-side pagination, and batch result convention with `successCount`, `failCount`, and failure reasons. DDL enforces identity and row constraints. Application commands enforce actual actors, ownership, assignment scope, stale-write checks, and transaction-side effects.

| Approval | Required owner decision |
|---|---|
| M1 | Confirm the reviewed table additions and deployment order. Agree on additive expert grants or synchronized replacement, file binding types, generic endpoint reservations, and scoped access to private attachments. |
| M2 and M4 | Confirm species eligibility and the safe result lookup by result and task, especially for assigned experts and count reviews. |
| M3 | Confirm signed ID and schema handling, create-service method and transaction, original answer provenance, repeat-transfer behavior, and response fields in Apifox. |
| M5 | Confirm type and business key mappings, click targets and recipients, and whether any retriable integration needs separate command deduplication. |
| M7 and M8 | Confirm deployment prerequisites, unit and project access, observation ownership and eligibility, and publication/location masks. |
| M9 | Confirm exact shared state history and audit interfaces and archive behavior. |
| M6 and team maintainer | Approve the seven-table ownership boundary, public text moderation and redaction, expert routing and role revocation policy, and synchronize API definitions before implementation. |
