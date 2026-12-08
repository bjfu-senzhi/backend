# M6 backend phase 1

This phase adds MyBatis data access to the existing backend. The module uses the schema in `sql/m6_expert.sql`. The additional tables `exp_application`, `exp_assignment` and `exp_verification_request` still require team lead approval under the existing M6 review notes.

## Files and responsibilities

| Entity and mapper in `module/expert` | Table | Responsibilities |
|---|---|---|
| `ExpertProfile`, `ExpertProfileMapper` | `exp_profile` | Stable identity lookup by profile or user ID, creation, active pagination, locking and guarded archival |
| `ExpertApplication`, `ExpertApplicationMapper` | `exp_application` | Dossiers, pending and historical reads, latest approval, review queue and conditional decisions |
| `ExpertQuestion`, `ExpertQuestionMapper` | `exp_question` | Submission, owner/admin pages, expert workbench, public text candidates, version checks, closure and archival |
| `ExpertAssignment`, `ExpertAssignmentMapper` | `exp_assignment` | Offer creation, the current assignment, offer history and conditional accept, decline and complete updates |
| `ExpertReply`, `ExpertReplyMapper` | `exp_reply` | Append a turn, list the timeline and list supplement requests and responses |
| `VerificationRequest`, `VerificationRequestMapper` | `exp_verification_request` | Source-specific reads, owner requests, expert pending queue, assignment, versioned updates and archival |
| `Verification`, `VerificationMapper` | `biz_verification` | Append rounds, read current and prior decisions and record one supplement on the latest eligible round |

Each mapper interface has a same-name XML file in `src/main/resources/mapper/expert/`. The team's mapper scan and underscore mapping already cover the new files. `ExpertQuestionQuery` adds question status and literal keyword filtering to `PageQuery`. `ExpertWorkbenchRow` returns routing metadata without the question body, links or attachments. `PublicExpertQuestionRow` carries question and answer text for the future service to authorize, sanitize and project. The two test classes live in the M6 test package. The seven enums `ExpertApplicationStatus`, `ExpertQuestionStatus`, `ExpertAssignmentStatus`, `ExpertReplyType`, `ExpertQuestionVisibility`, `VerificationRequestStatus`, and `VerificationConclusion` use the SQL tokens as their Java names.

## Mapping and transaction boundaries

- IDs, versions, and the unsigned `INT` round number use `Long`. The project supports unsigned `BIGINT` values from zero through `Long.MAX_VALUE`. Larger values require a team-wide type and interface migration. The signed `qa_chat_message.id` mapping also uses `Long`. Flags use nullable `Integer` and database times use `LocalDateTime`.
- `exp_profile` stores identity and lifecycle metadata. Specialty, biography and review details belong to `exp_application`. An expert ID refers to an M6 profile. An actor, reviewer, requester, or author user ID refers to an M1 user.
- Inserts rely on database defaults and return the generated primary key through the entity. The generated `pending_expert_id` and `active_question_id` are read mappings. MyBatis uses enum names for VARCHAR values.
- A page and its count share their scope and filter predicates. Supply a non-null query and normalize the page through the team pagination contract. Keyword searches escape SQL wildcards. The workbench filters by expert and status and returns routing metadata.
- The service must hold the aggregate row lock when writing related rows and validating authorization and legal workflow edges. Guarded updates return a row count. A stale version or state returns zero. Apply bulk-archive decisions per item. The mapper applies terminal-state and active-work constraints. The service supplies the verified actors and owns transition rules, permissions and transaction rollback.
- Record a verification supplement while its parent is still `PENDING_SUPPLEMENT`, then transition the versioned parent in the same transaction. The round update checks that it is the latest round for the requester and that the supplement is still empty. Original machine results remain in M4.
- Ordinary reads hide archived aggregate rows and their related history. Child history remains stored. Future privileged archive readers require an explicit scope. A profile in the active page has not been archived. Expert entitlement remains an M1 role and account decision.

## Running the tests

Use the team build and Java 8 source compatibility. You can run compilation and context checks without the data fixture.

```powershell
mvnw.cmd test-compile
mvnw.cmd "-Dtest=ExpertMapperContextTest,ApplicationContextSmokeTest" test
```

For the mapper integration suite, prepare a dedicated local MySQL instance. Locate its data directory under a unique parent of the form `m6phase1_<32 lowercase hex characters>`, ending in `data`. Bind the instance to `127.0.0.1` on an unused port in 49152–65535 and disable MySQL X Protocol. Follow the [database setup order](README.md#reproduce-the-database-checks). The current snapshot also contains `sql/07_org_area_plan_schema.sql` and `sql/data/07_org_area_plan_seed.sql`. They can be loaded before the M8 DDL, followed by `sql/08_field_exception_review.sql`. M3 still needs the schema name normalized in scratch copies. The M8 DDL is available and the snapshot has no observation seed.

```powershell
mvnw.cmd "-Dtest=ExpertMapperIntegrationTest" "-Dm6.test.instance=<isolated-parent>" "-Dm6.test.port=<local-port>" test
```

The database suite is opt-in. Use a disposable `m6_test` login for the isolated instance with schema read access and only `INSERT` and `UPDATE` privileges on the seven M6 tables. Supply its password in `M6_TEST_DB_PASSWORD`. Set `m6.test.user` for a different local test login. Test configuration creates its own Hikari and MyBatis beans, verifies the data directory, loopback bind, port and enabled foreign keys before using the mappers, and never reads the shared database configuration. Every test write runs in a rollback transaction. A logical observation and chat source ID probe tests the mapping boundary. Authorized observation and chat access belong to the owning services.

## Verification for this delivery

The full project compiled with Eclipse JDT using Java 8 source and target settings and the exact dependencies resolved from the unchanged team POM. The default `mvn test-compile` javac path hit a Windows `AccessDeniedException` in JDK ZipFS while closing dependency JARs. The alternate compiler was used only in the verification workspace. Maven Surefire ran 12 tests successfully with zero failures, errors or skips.

| Test | Result |
|---|---|
| Existing `ApplicationContextSmokeTest` | 4 passed |
| `ExpertMapperContextTest` | 1 passed. All seven mapper proxies and 54 statements loaded under the existing Spring configuration. |
| `ExpertMapperIntegrationTest` | 7 passed on isolated MySQL 8.4.13 with Connector/J 8.0.33 and foreign key checks enabled. |
| Existing M6 SQL assertions | 13 passed against the isolated bootstrap. |

The database tests covered all 10 seeded questions and six statuses, certification and assignment uniqueness, ordered evidence and decisions, scope-specific pagination, zero-row stale writes, archive filters, and an unchanged original machine result. Static review matched all 75 mapped columns to the DDL. The runtime environment supplied MySQL 8.4.13. MySQL 8.0 runtime verification and live M3/M8 authorization remain pending.

## Phase 2 integration plan

1. Implement transactional application and review commands using the profile lock and `UserQueryService.getLoginUser(Long)`. Coordinate an additive grant or synchronized replacement with M1 before applying `AdminUserService.grantRoles(Long, GrantRolesRequest)`, which replaces the complete role set.
2. Prioritize the M3-facing `ExpertQuestionCreateService` proposal in the [integration contract](integration-contract.md#m3-ai-escalation). M3 currently exposes `QaService.transferToExpert(Long, Long, String)` and creates its transfer marker. Keep the original answer ID and confirm the shared transaction, duplicate handling, and response fields with M3.
3. Implement scoped question and review commands. Resolve actor and role from `AuthContext.requireLoginUser()` and `AuthContext.hasRole(RoleCode)`. Coordinate private attachments and binding types with M1 `FileService` and use M5 `NotificationService.send(Long, String, String, String, String, Long, String)` after a successful guarded update in the shared transaction.
4. Validate species through `SpeciesReadService.getBrief(Long)`. `IdentifyTaskLookupService.find(Long)` is task-only. `IdentifyService.getDetail(Long, Long, boolean)` can expose the candidates when the caller can access the task. Agree on result-only and delegated review reads with M4. Confirm M7/M8 organization and location-redaction policies around `ObservationService.detail(Long, Long, boolean)`. Coordinate the future M9 audit and history contract before relying on `@AuditLog`.
5. After agreeing on Apifox routes, payloads and statuses, add controllers with shared session security, pagination, validation and batch results. Include a text-only public projection and add HTTP and transaction tests for roles, stale writes, attachment access and notifications.
