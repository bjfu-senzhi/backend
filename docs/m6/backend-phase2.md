# M6 backend phase 2

The phase adds transactional Java 8 services and 39 REST operations to the existing Spring MVC backend. It uses the Phase 1 M6 mapper contracts and preserves the existing response, session and transaction infrastructure. See [api-contract.md](api-contract.md), [openapi.json](openapi.json), and [api-test-guide.md](api-test-guide.md).

## Change inventory

| Repository location | Changes |
|---|---|
| `module/expert/controller/` | `ExpertCertificationController`, `ExpertQuestionController`, and `VerificationController` |
| `module/expert/service/` | `ExpertAccess`, `ExpertEvidence`, `ExpertSources`, `ExpertCertificationService`, `ExpertQuestionService`, and `VerificationService` |
| `module/expert/service/` public contracts | `ExpertQuestionCreateService`, `ExpertVerificationReadService`, and optional `ExpertRoleGrant` integration port |
| `module/expert/dto/` and `vo/` | `ExpertRequests`, `ExpertReviewQuery`, and `ExpertViews` |
| `module/expert/entity/VerificationRequest.java` | Adds new verified logical task and identification-kind properties |
| `module/expert/mapper/` and `mapper/expert/` | Add scoped queue, public projection, provenance and conditional-write operations to `ExpertApplicationMapper`, `ExpertProfileMapper`, `ExpertQuestionMapper`, and `VerificationRequestMapper` |
| `src/test/java/.../module/expert/ExpertWorkflowApiTest.java` | Exercises MockMvc through the real Spring stack, MyBatis and isolated MySQL |
| `sql/migrations/m6_phase2.sql` | Separate M6 migration for unique transfer and active-review keys, public text, and verified source provenance |
| `docs/m6/` | This note, the API contract, the OpenAPI definition, test guide and the updated integration contract |

## Deployment

Deploy Phase 2 on a branch that already contains the separate Phase 1 contribution. The source snapshot used here contained the M6 schema and design. Phase 1 Java and XML were overlaid from that delivery for the implementation and verification. The four modified Phase 1 XML and mapper files in this package are complete replacements for those files. All other Phase 1 artifacts must be present in the target branch. The approval status of the three auxiliary tables remains with the team lead.

After the M6 schema, apply the migration once, with foreign key checks enabled. For an existing installation, review these duplicate groups before migration.

```sql
SELECT requester_user_id, chat_message_id, COUNT(*)
FROM exp_question WHERE chat_message_id IS NOT NULL
GROUP BY requester_user_id, chat_message_id HAVING COUNT(*) > 1;

SELECT requester_user_id, identify_result_id, observation_id, COUNT(*)
FROM exp_verification_request
WHERE is_deleted = 0 AND status <> 'COMPLETED'
GROUP BY requester_user_id, identify_result_id, observation_id HAVING COUNT(*) > 1;
```

The unique owner/message key covers archived transfers as well, so one answer cannot create multiple questions. The active review keys allow a new request only after the previous request is completed or archived. Old identification requests can still be reviewed. To read the original result, their requester must supply the original task ID when stored provenance is absent. Existing PUBLIC flags alone do not enable anonymous access through the new endpoints. Owners can publish independently reviewed text for those rows.

## Authorization and consistency

Service methods resolve the current session through M1, then check roles, ownership, assignment, or unit scope. A super administrator acting as an expert must also hold the actual EXPERT role and approved profile. M6 binds private uploads through M1 and filters relations by the uploader associated with the specific application, question or turn. Privileged file lists still require M1 file authorization. The offered expert gets metadata only and public responses use a separate field whitelist. M8 sources require the authorized unit, the original executor and an eligible observation status.

The service serializes relevant writes on profile, question, or review rows. Existing compare-and-set predicates enforce current state and version. Child rows and M5 notification writes join the existing Spring transaction. Batch archive uses one transaction per item. Native business history persists in application, assignment, turn and review rows. Log messages report committed transitions, actual actors and execution mode, without recording payloads. M9 has not published a durable audit API in this snapshot.

## Owner coordination

| Owner | Deployment or integration decision |
|---|---|
| M1 | Implement and approve an adapter for `ExpertRoleGrant.ensureExpertRole(Long)`. It must participate in the caller's transaction, serialize relevant M1 role changes, and use an additive idempotent grant. The existing `AdminUserService.grantRoles` replaces the role set. Phase 2 approval returns a conflict while the adapter is absent. Confirm the file business codes and participant-scoped private evidence read capability. |
| M3 | Wire the existing transfer action to `ExpertQuestionCreateService.createFromQa(requesterUserId, sessionId, answerMessageId, background)`. The M6 implementation rechecks originals using the public `QaService.listMessages` ownership check and deduplicates transfers. The native M3 handler still writes its marker as before. Agree on M3's response field and share the required transaction. |
| M4 | `IdentifyTaskLookupService.find` provides only task scope. M6 validates both task and candidate using `IdentifyService.getDetail` with requester scope. Agree on result-only and delegated review reads if required. |
| M5 | Confirm type and subject values and routing in the frontend. `NotificationService.send` uses the common transaction. |
| M7/M8 | Agree on delegated original observation access and location disclosure for expert reviewers. Requesters can access originals through M7 scope and M8 owner checks. |
| M9 | Confirm the shared audit annotation and history API. No implementation is present in the supplied snapshot. |
| Team lead | Confirm M6's auxiliary tables, role revocation handling for active questions, and the proposed Apifox contract. |

## Build and verification

For a normal environment use `mvnw.cmd test-compile`. Use the dedicated loopback database convention in [backend-phase1.md](backend-phase1.md#running-the-tests). Around the bootstrap, normalize the two M3 `USE` directives only in scratch copies, include the present M7 and M8 SQL, and apply the M6 migration. Use a disposable test account. The HTTP tests write fixtures to `sys_file`, `qa_chat_session`, `qa_chat_message`, and `field_observation` and use the real file-association and notification writes. Grant test fixture privileges only in the isolated database. Most tests roll back. The two-session API probe commits from independent connections and archives its scratch question.

```powershell
mvnw.cmd "-Dtest=ExpertWorkflowApiTest,ExpertMapperContextTest,ExpertMapperIntegrationTest,ApplicationContextSmokeTest" "-Dm6.test.instance=<isolated-parent>" "-Dm6.test.port=<local-port>" test
```

The default `mvn test-compile` javac path failed again on dependency JAR access in this Windows workspace. The fallback compiled 306 main sources and 28 test sources. It uses Eclipse JDT 3.40.0 and Java 8 source and target settings on JDK 21, followed by Maven Surefire 3.5.6. A fallback command is `java -jar ecj-3.40.0.jar -1.8 -encoding UTF-8 -parameters -classpath <resolved-classpath> -d <output> @sources.args`. Compile main and test sets separately. Use the main output on the test classpath, then run `mvn org.apache.maven.plugins:maven-surefire-plugin:3.5.6:test` with the four test class names and isolated database properties. The compiler and temporary classpath are verification tooling only.

| Targeted verification | Result |
|---|---|
| Existing application context | Four tests passed. |
| Expert mapper context | One test passed. |
| Existing mapper integration | Seven tests passed on isolated MySQL 8.4.13. |
| Expert REST workflows | Six MockMvc tests passed on isolated MySQL 8.4.13 using the real Spring stack. |

The REST tests cover the question lifecycle, real M1 file metadata and binding, M5 messages, safe approval failure and resubmission, AI ownership and deduplication through M3, M4 and M2 verification, and observation scope through M7/M8. The concurrency test observed one successful assignment and one conflict. The independent batch transactions returned one success and one failure. All 18 targeted tests completed with zero skips, failures or errors. The test data came from the local team scripts and isolated fixtures. Test coverage does not include a live M1 additive grant, the original M3 handler calling M6, delegated upstream reads by assigned experts, a durable M9 audit adapter, a MySQL 8.0 server, or deployment to Tomcat and shared Apifox.
