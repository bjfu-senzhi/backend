# M6 API contract

This is the proposed Apifox contract. The source snapshot has no M6 API export. Import [openapi.json](openapi.json) for the complete request and response schemas, role requirements, and examples for each operation. Paths are relative to the backend context root.

Successful operations return HTTP 200 with `{code, message, data}`. Writes returning a number return the new object ID. HTTP 400 handles validation, 401 requires a valid session, 403 denies a role or source scope, 404 hides unavailable records, and 409 signals a stale version, duplicate or integration dependency. Batch archive reports results per item. The frontend should refresh details and versions after successful writes or a conflict.

| Method and path | Access | Path and query parameters | Body | Response data | Behavior |
|---|---|---|---|---|---|
| `POST /api/expert/applications` | Session and object permission | — | `ApplicationInput` | `Long` | Create a PENDING_REVIEW application. |
| `GET /api/expert/applications/me` | Session and object permission | — | — | `ExpertViews.Application` | Read scoped records. |
| `GET /api/expert/applications/me/history` | Session and object permission | — | — | `List<ExpertViews.Application>` | Read scoped records. |
| `GET /api/expert/applications/{id}` | Session and object permission | id | — | `ExpertViews.Application` | Read scoped records. |
| `GET /api/expert/admin/applications` | SYS_ADMIN or SUPER_ADMIN | page, pageSize, keyword, applicationStatus | — | `PageResult<ExpertViews.Application>` | Read scoped records. |
| `POST /api/expert/admin/applications/{id}/review` | SYS_ADMIN or SUPER_ADMIN | id | `ReviewInput` | `Void` | PENDING_REVIEW → APPROVED or REJECTED. Approval requires the coordinated M1 grant port. |
| `GET /api/expert/specialists` | Session and object permission | page, pageSize, keyword | — | `PageResult<ExpertViews.Specialist>` | Read scoped records. |
| `POST /api/expert/questions` | Session and object permission | — | `QuestionInput` | `Long` | Start in PENDING_ASSIGNMENT for Q&A or PENDING_REVIEW for verification. |
| `POST /api/expert/questions/ai-transfer` | Session and object permission | — | `TransferInput` | `Long` | Create or return the existing private PENDING_ASSIGNMENT question for the original M3 answer. |
| `GET /api/expert/questions/mine` | Session and object permission | page, pageSize, keyword, status | — | `PageResult<ExpertViews.Question>` | Read scoped records. |
| `GET /api/expert/questions/public` | Public | page, pageSize, keyword, status | — | `PageResult<PublicExpertQuestionRow>` | Read scoped records. |
| `GET /api/expert/questions/public/{id}` | Public | id | — | `PublicExpertQuestionRow` | Read scoped records. |
| `GET /api/expert/questions/admin` | SYS_ADMIN or SUPER_ADMIN | page, pageSize, keyword, status | — | `PageResult<ExpertViews.Question>` | Read scoped records. |
| `GET /api/expert/questions/workbench` | Assigned, enabled and certified EXPERT | page, pageSize, keyword, status | — | `PageResult<ExpertWorkbenchRow>` | Read scoped records. |
| `GET /api/expert/questions/workbench/history` | Assigned, enabled and certified EXPERT | page, pageSize, keyword, status | — | `PageResult<ExpertViews.Question>` | Read scoped records. |
| `GET /api/expert/questions/{id}` | Session and object permission | id | — | `ExpertViews.Question` | Read scoped records. |
| `POST /api/expert/questions/{id}/assign` | SYS_ADMIN or SUPER_ADMIN | id | `AssignmentInput` | `Void` | Q&A PENDING_ASSIGNMENT → PENDING_ACCEPTANCE. Verification stays PENDING_REVIEW with an assigned expert. |
| `POST /api/expert/questions/{id}/accept` | Assigned, enabled and certified EXPERT | id | `VersionInput` | `Void` | PENDING_ACCEPTANCE → PROCESSING. |
| `POST /api/expert/questions/{id}/decline` | Assigned, enabled and certified EXPERT | id | `DeclineInput` | `Void` | PENDING_ACCEPTANCE → PENDING_ASSIGNMENT. |
| `POST /api/expert/questions/{id}/request-supplement` | Assigned, enabled and certified EXPERT | id | `TextInput` | `Long` | PROCESSING → PENDING_SUPPLEMENT. |
| `POST /api/expert/questions/{id}/supplement` | Session and object permission | id | `TextInput` | `Long` | PENDING_SUPPLEMENT → PROCESSING for Q&A, or PENDING_SUPPLEMENT → PENDING_REVIEW for verification. |
| `POST /api/expert/questions/{id}/answer` | Assigned, enabled and certified EXPERT | id | `TextInput` | `Long` | PROCESSING → ANSWERED. |
| `POST /api/expert/questions/{id}/comments` | Session and object permission | id | `TextInput` | `Long` | Stay in PROCESSING and advance the version. |
| `POST /api/expert/questions/{id}/close` | Session and object permission | id | `VersionInput` | `Void` | ANSWERED → CLOSED. |
| `PUT /api/expert/questions/{id}/publication` | Session and object permission | id | `PublicationInput` | `Void` | Publish or withdraw separate plain text in ANSWERED or CLOSED. |
| `POST /api/expert/questions/{id}/archive` | Session and object permission | id | `VersionInput` | `Void` | Archive a CLOSED question. |
| `POST /api/expert/questions/batch-archive` | Session and object permission | — | `ArchiveBatchInput` | `BatchDeleteResult` | Apply the CLOSED archive guard per item. |
| `POST /api/expert/verifications` | Session and object permission | — | `VerificationRequestInput` | `Long` | Start in PENDING_ASSIGNMENT for Q&A or PENDING_REVIEW for verification. |
| `GET /api/expert/verifications/mine` | Session and object permission | page, pageSize, keyword, verificationStatus | — | `PageResult<ExpertViews.Review>` | Read scoped records. |
| `GET /api/expert/verifications/admin` | SYS_ADMIN or SUPER_ADMIN | page, pageSize, keyword, verificationStatus | — | `PageResult<ExpertViews.Review>` | Read scoped records. |
| `GET /api/expert/verifications/workbench` | Assigned, enabled and certified EXPERT | page, pageSize, keyword, verificationStatus | — | `PageResult<ExpertViews.Review>` | Read scoped records. |
| `GET /api/expert/verifications/by-identification/{id}` | Session and object permission | id | — | `List<ExpertViews.Review>` | Read scoped records. |
| `GET /api/expert/verifications/by-observation/{id}` | Session and object permission | id | — | `List<ExpertViews.Review>` | Read scoped records. |
| `GET /api/expert/verifications/{id}` | Session and object permission | id | — | `ExpertViews.Review` | Read scoped records. |
| `GET /api/expert/verifications/{id}/history` | Session and object permission | id | — | `List<ExpertViews.Round>` | Read scoped records. |
| `GET /api/expert/verifications/{id}/source` | Session and object permission | id, taskId, unitId | — | `ExpertViews.Source` | Read scoped records. |
| `POST /api/expert/verifications/{id}/assign` | SYS_ADMIN or SUPER_ADMIN | id | `AssignmentInput` | `Void` | Q&A PENDING_ASSIGNMENT → PENDING_ACCEPTANCE. Verification stays PENDING_REVIEW with an assigned expert. |
| `POST /api/expert/verifications/{id}/decisions` | Assigned, enabled and certified EXPERT | id | `ConclusionInput` | `Long` | PENDING_REVIEW → PENDING_SUPPLEMENT or COMPLETED. |
| `POST /api/expert/verifications/{id}/supplement` | Session and object permission | id | `TextInput` | `Void` | PENDING_SUPPLEMENT → PROCESSING for Q&A, or PENDING_SUPPLEMENT → PENDING_REVIEW for verification. |

## Frontend integration

- Obtain the requester identity from the existing authenticated session. Keep session cookies on API calls. Send only documented object IDs and the current version on guarded writes.
- Private question details are scoped. Offered experts receive routing information and the version. Accepted experts receive the permitted thread. Public pages use separately reviewed plain text and contain no raw source links, evidence, account identifiers, or offers. Render those fields as text.
- Upload file bytes through M1 and send returned file IDs to M6. Use private uploads. Display only returned file metadata. Existing M1 routes enforce download ACLs. Assigned experts cannot use an M6 assignment to bypass private file or upstream source authorization.
- The admin certification page defaults to pending status. An approval conflict mentioning the M1 grant is a deployment dependency. Present the failure and leave the application pending.
- Submit a task ID and candidate result ID together for identification review. For an observation, submit the observation ID and authorized unit ID. The source view is available only to the requester through owner-authorized APIs.
- The API uses the team's numeric Java Long convention. IDs beyond JavaScript's safe integer range need a coordinated JSON string-ID policy before browser use.
