# M6 API test guide

Import [openapi.json](openapi.json) into a private Apifox workspace and set its server URL to the local backend context root. The repository's shared Apifox project settings stay unchanged. Log in using the existing M1 auth endpoint in separate sessions for the requester, administrator, and each expert. The protected routes use the session cookie, with no user or operator ID in any command body.

## Certification

1. Upload a private proof file through M1, then send its ID with `POST /api/expert/applications`. A successful response contains the application ID. Repeat the request and expect HTTP 409.
2. As the applicant, view `/applications/me`, `/applications/me/history`, and `/applications/{id}` under `/api/expert`. A third party gets HTTP 404. The applicant or a platform admin can see the proof metadata.
3. As the administrator, open `/admin/applications`. Review via `/admin/applications/{id}/review` with `{"decision":"REJECTED","note":"More proof is needed"}`. The user can submit again and both records remain visible to the applicant and authorized administrators.
4. Approval without the approved M1 adapter returns HTTP 409 and keeps `PENDING_REVIEW`. Once the adapter is installed, verify that approval adds `EXPERT`, preserves prior roles, and creates the notification. Force a grant failure in the isolated integration environment and verify that no successful approval or notice commits.

## Question and transfer

1. Send `POST /api/expert/questions` with a title and body. Save the private question ID. For an AI transfer instead, use `POST /api/expert/questions/ai-transfer` with an accessible `sessionId`, original assistant `messageId`, and background. Repeat with the same IDs and expect the original M6 ID. Check that the source remains unchanged.
2. From `/api/expert/questions/admin?status=PENDING_ASSIGNMENT`, assign an expert with the current version. Return to `/workbench?status=PENDING_ACCEPTANCE` in the assigned expert's session. Before acceptance the private details are withheld. A different expert cannot accept. Trigger a decline and verify the return to `PENDING_ASSIGNMENT` before assigning again.
3. Use acceptance, then request evidence, supplement as the requester, and submit the answer as the accepted expert. Check each resulting status and version from the authorized detail endpoint. Repeat any state-changing request with its stale version and expect HTTP 409. Verify that notices appear via the existing M5 inbox.
4. Close as the requester. The public route still returns HTTP 404 until the owner uses `PUT /api/expert/questions/{id}/publication` with the current version and separately reviewed public title, question, and answer. Verify anonymous access to the sanitized projection. Ensure the private body, raw source IDs, users, proof, and evidence are absent.
5. Archive a closed question, and submit a batch with a valid closed question and an inaccessible or stale item. Check each item outcome. The archived question disappears from ordinary reads and public results. History stays in the database.

## Verification

1. Select an identification result from a task owned by the logged-in requester. Send both the task ID and candidate result ID with `POST /api/expert/verifications`. For an observation, send the observation and permitted unit IDs. Expect one active request per requester and source.
2. Assign an eligible expert through `/{id}/assign` under the verification base path. Query the expert workbench. Attempt a decision from another expert and expect HTTP 404.
3. Send a `NEEDS_SUPPLEMENT` decision with an opinion and version. Supply the evidence as the requester via `/{id}/supplement`. Then submit `CONFIRMED` with a valid species or `INCONCLUSIVE` without one. A count or individual-match source can be confirmed without a species. Check both numbered rounds at `/{id}/history`.
4. Query `/{id}/source` as the requester and confirm the candidate remains unchanged. For M8 send the unit ID. When tested with an assigned expert, raw source access stays restricted to the owner pending M4/M8 delegation contracts. Only evidence authorized by M1 and M6 is shown.

## Local automated suite

In an isolated instance, run the team schema and M6 seeds described in [README.md](README.md), followed by `sql/migrations/m6_phase2.sql`. See [backend-phase2.md](backend-phase2.md) for the isolation settings, migration checks, build commands, and actual test scope.
