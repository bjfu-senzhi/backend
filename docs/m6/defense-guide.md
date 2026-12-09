# M6 defense and code walkthrough

The backend references below are relative to the accepted backend source snapshot. Frontend references are relative to the frontend PR-ready overlay. The module handles certification, discussion and expert verification. Recognition, observation creation, catalog maintenance, account management and notifications remain upstream.

## Architecture

```mermaid
flowchart LR
    Browser["React desktop / mobile"] --> Client["expert.ts & shared fetch"]
    Client --> MVC["Tomcat 9 / Spring MVC"]
    MVC --> Interceptor["HttpSession / AuthInterceptor"]
    Interceptor --> Service["M6 transactional services"]
    Service --> Mapper["MyBatis mapper proxy and XML"]
    Mapper --> DB["JDBC / HikariCP / MySQL"]
    Service --> Shared["M1 accounts/files, M2 species, M3 Q&A, M4 identification, M5 notices, M8 observations"]
```

| Table | Responsibility and relationship |
|---|---|
| `exp_profile` | One M6 profile per platform account. Assignments and decisions point at this profile |
| `exp_application` | Preserves repeated applications, status, reviewer and review timestamps for a profile |
| `exp_question` | Owns the requester, optional source, privacy, current state and optimistic version |
| `exp_assignment` | A question has many offers over time, including declined history. A profile handles a current offer |
| `exp_reply` | A question has many typed turns. Turns belong to the relevant assignment |
| `exp_verification_request` | Stores the requester, assignee, scope, state and one original source reference |
| `biz_verification` | Stores numbered decisions and supplements for a verification request. A decision may reference the confirmed species |

DDL begins at lines 9, 28, 61, 112, 146, 167 and 206 respectively in `sql/m6_expert.sql`. Phase 2 schema additions are in `sql/migrations/m6_phase2.sql`. Files use generic M1 relation records. Public question text uses a deliberately separate projection. An expert decision adds M6 data while keeping the machine result unchanged.

## Source map and technologies

| Layer | Where to open | What to explain |
|---|---|---|
| DTO / VO | `module/expert/dto/ExpertRequests.java`, `module/expert/vo/ExpertViews.java` | The request DTO defines accepted parameters and validation. The response projection limits what each viewer receives |
| Entity | `module/expert/entity/` | Java record state mapped to relational rows |
| Mapper and XML | `module/expert/mapper/`, `src/main/resources/mapper/expert/` | MyBatis generates mapper implementations, binds parameters and maps SQL results. The platform creates the pooled JDBC connection and MyBatis session factory |
| Service | `module/expert/service/` | Business scope, status transitions, evidence binding, shared-service calls and transaction boundaries |
| Controller | `module/expert/controller/` | Spring MVC binds and validates the incoming request and wraps the response. HTTP endpoints do not choose user identity from a request body |
| Spring wiring | `src/main/resources/spring/applicationContext.xml`, `spring-mvc.xml`, and `src/main/webapp/WEB-INF/web.xml` | IoC instantiates beans; constructor injection supplies dependencies. Spring AOP proxies the public transactional methods. MyBatis participates through the shared data source transaction manager |
| Session | `config/AuthInterceptor.java:28` and `:101` | The interceptor authenticates the session and refreshes the login snapshot. M6 services enforce authorization and data ownership after routing |
| Frontend | `src/routes/modules/expert.tsx:43`, `src/pages/expert/Workspace.tsx:7`, `src/pages/expert/hooks.ts:6` and `:23` | Desktop and mobile register the same components. Hooks manage load state, prevent duplicate writes and refresh server data |
| Request layer | `src/api/expert.ts:45`, `src/api/request.ts:43` | The typed API defines logical paths. The shared wrapper adds `/api`, preserves cookies and unwraps the response |

Java paths that start with `module/` or `config/` are under `src/main/java/edu/bjfu/senzhi/backend/`.

## Trace a real question

1. The form at `frontend/src/pages/expert/Questions.tsx:91` collects question text and optional source IDs. The shared uploader first uploads private file IDs if needed.
2. The API client in `src/api/expert.ts:45` delegates to `src/api/request.ts:43`. The client posts to `/api/expert/questions`; the browser carries the M1 cookie.
3. `ExpertQuestionController.java:23` accepts and validates the DTO. `ExpertQuestionService.java:46` derives the requester, validates optional sources, writes a private question in `PENDING_ASSIGNMENT`, binds attachments and records the event.
4. `ExpertQuestionMapper.xml:10` inserts the row using MyBatis parameter binding and returns its generated ID. The frontend routes to the question detail using this ID.
5. `ExpertQuestionService.java:98` assigns, `:115` accepts or declines, `:132` writes discussion or evidence turns, and `:174` closes. `ExpertQuestionMapper.xml:138` uses current status and expected version in the update. A stale write returns a conflict. The caller reloads current state.

Question flow: pending assignment → pending acceptance → processing → answered → closed. Declining returns to pending assignment. Requesting evidence routes processing to pending supplement, and evidence returns it to processing. Public GET endpoints read sanitized text after eligible publication.

## Trace a real certification review

1. After private upload, `ExpertCertificationController.java:22` calls `ExpertCertificationService.java:42`. The service validates evidence ownership and starts an application linked to an M6 profile.
2. An administrator posts the review. `ExpertCertificationController.java:52` calls `ExpertCertificationService.java:67`; it checks the reviewer, pending state and reason if rejected.
3. Approval calls the integration port at `ExpertCertificationService.java:79` and verifies that `EXPERT` and every prior role remain. Application update, grant and notification share the same transaction. The baseline intentionally returns a conflict when the adapter is absent. The separate M1 review patch supplies an additive grant.
4. The applicant can refresh application and role state in `src/pages/expert/Applications.tsx:34`. The browser never grants the role. The session returns roles from the server and the expert workbench is protected at both layers.

## Trace verification and cross-module calls

`VerificationController.java:22` receives the source reference and request. Creation is implemented in `VerificationService.java:45`. Assignment is at line 69, expert conclusions at line 82, supplements at line 114 and source lookup at line 177. `VerificationRequestMapper.xml:81` updates status with an expected version. The next `biz_verification` round records the independently stored decision. Original source access uses the upstream scope and is owner-only in the baseline.

M1 provides private file upload, access rules, identity and profile support. M2 validates a confirmed species. M3 passes original assistant-message context for transfer. M4 supplies machine identification or task data. M8 enforces observation ownership and unit scope. M5 persists notices. Shared interfaces or scoped calls form the module boundary. M6 does not inject another module's mapper.

## Questions to practice

| Question | Answer |
|---|---|
| Why separate application and profile? | Profile is stable. An application is a reviewable historical attempt. A rejection can be followed by a new application without losing the audit trail |
| Why use both a state comparison and a version? | The state enforces the legal operation and version identifies the exact revision the caller saw. A discussion updates version even when status stays the same |
| How is an attachment protected? | It uploads as private, is bound by the M6 record in the transaction, and is filtered in responses. M1 independently enforces metadata, download and preview access |
| Where is JDBC used with MyBatis? | Spring builds a Hikari datasource, the MyBatis mapper binds arguments to JDBC prepared statements, and the transaction manager commits or rolls back connection work |
| Why use an additive grant? | Replacing a role set can overwrite other permissions or race with another change. The proposed adapter inserts only the M1 expert role, preserves prior grants and requires the caller's transaction |
| What does optimistic locking protect? | A second command based on the same revision cannot overwrite the first transition. An unsuccessful guarded update yields a conflict that the UI can refresh |
| Can the expert revise the machine result? | The expert records their conclusion separately, including species where applicable. Users can inspect the immutable machine candidate and the decision history |
| Why separate Mock from the real API? | Mock is opt-in in development. On the baseline acceptance build every business result came from Tomcat and MySQL. Controlled denial, fallback and data ownership were still observable |

## Limits worth stating

Successful certification approval depends on M1 approving and merging the grant adapter. Assigned experts currently receive only materials permitted by the upstream services. Delegated source or private media access needs an assignment-bound grant and revocation when the assignment ends. The production database and Android WebView were separate from this local exercise. Review the [acceptance report](final-acceptance.md) before presenting.
