# M6 final acceptance

Accepted on December 9, 2026 using the supplied `backend-main (2).zip` and `frontend-main (1).zip`. Refer to the [startup guide](startup-guide.md) for environments and demo commands and the [defense guide](defense-guide.md) for code references.

## Snapshot and repairs

- The backend archive contained the M6 DDL, migration, seed, seven entities, MyBatis mappers and XML, the service layer, three Spring MVC controllers, and the API contract.
- The React implementation and its frontend documentation were present under the backend archive. The frontend archive held its expert README and two placeholder routes. The frontend PR overlay reuses the existing module files and adds applicant-side session and status refresh after review.
- The shared registration patch adds `expertRoutes` and removes the two M6 placeholders. It applies cleanly to the supplied frontend root. The test copy used this patch. The frontend package contains the private route module and carries the shared registry patch separately for approval.
- M1 has an overwrite-style role authorization method and no additive M6 adapter in the baseline. The separate M1 approval patch adds an idempotent insert and an authorization-checked adapter with mandatory transaction propagation. It was compiled and exercised only in the isolated preview. Neither upstream module source tree received unapproved changes.

## Build and environment

| Check | Result |
|---|---|
| Isolated MySQL 8.4.13 | Passed on loopback port 63449. Imported team schema and seed scripts with foreign keys enabled, including 7 M6 InnoDB tables and 20 M6 foreign keys. All six question statuses were present. The verification and approval flows persisted expected rows |
| Wrapper | Maven Wrapper 3.9.16 ran with JDK 21.0.12.1. The direct `clean package` attempt failed at javac dependency-archive access in this Windows environment |
| Compilation and packaging recovery | ECJ compiled 306 main and 28 test sources with Java 8 source/target. Maven WAR Plugin 3.4.0 generated `backend-1.0-SNAPSHOT.war` |
| M6 backend checks | 14 passed in three suites, mapper context 1, mapper integration 7, and workflow API 6. The suites used the verified isolated database |
| Full backend suite | 137 executed, 115 passed, 22 cleanup errors in the pre-existing M1 file tests. `AccessDeniedException` also occurred when retrying with a workspace-local JUnit temp directory. The clean package workflow is not fully green |
| Backend runtime | The extracted WAR ran as ROOT on embedded Tomcat 9.0.112. Spring MVC, MyBatis, database sessions and protected routes handled actual HTTP calls |
| Frontend | `npm ci`, TypeScript, Vite build and scoped M6 lint passed. Vite reported its 500 kB chunk advisory. Full-repo lint reported three existing React hook violations in `DroneSortiePage.tsx`, `GpsCheckPage.tsx`, and `ObservationPage.tsx` |
| Frontend runtime | Vite proxy successfully used the real local API and HttpSession. M6 Mock remained disabled. Desktop, 360 px and 390 px Edge viewports passed the exercised navigations and horizontal-overflow checks |

## Real workflow results

| Flow | Evidence |
|---|---|
| Certification on the baseline | Private proof PNG, resubmission, rejection, retained history, and the expected 409 on approval with no grant adapter. This is a known missing integration |
| Certification with the isolated M1 preview patch | A fresh ordinary applicant uploaded evidence. The owner was denied approval. The administrator approved. The applicant refreshed the current session, retained USER, gained EXPERT and opened the expert workbench. MySQL confirmed `APPROVED` and both roles. Duplicate review returned 409. A restricted JDBC account reached notification insertion and received MySQL's permission error. Both the added role and the application decision rolled back |
| Question | Created private content with an image, verified offered-content masking and cross-account denial, declined, reassigned, accepted, requested supplements, added discussion, answered, closed, and published sanitized text. Verified stale-write conflict. Anonymous readers saw only the public projection |
| Lists and archive | Passed real mobile keyword search, paging, current-page selection reset, single archive, checkbox-based batch archive and fallback from an emptied last page. A separate real mixed batch returned one success, one failure and a reason. The owner downloaded a bound private image; the assigned expert and the guest were denied |
| Verification | Created M4 identification and M8 observation requests, enforced owner-bound source lookup, assigned an expert, recorded two rounds with a supplement, and verified the original machine response was unchanged. Confirmed a separate result through real M2 species lookup |
| M3 transfer | Asked a real M3 question and reused its assistant-answer context. The M6 deep link retained the source ID and a duplicate transfer returned the existing expert question |

## Coordination and remaining coverage

1. **M1 route registration.** Approve and apply the separate shared frontend patch. The supplied frontend release cannot reach the module until this is done.
2. **M1 experts.** The additive-grant patch stays review-only. Merge it with M1 approval and test production-equivalent account policy before relying on approval on the baseline.
3. **Evidence delegation.** The baseline protects private files and limits raw M4/M8 sources to the requester. Assigned experts can see supplements and files only within the existing shared ACL. Coordinate an assignment-bound grant covering exactly the needed file and source IDs, with a deny-by-default rule, ownership check and revocation when the assignment ends. This needs the M1 file and M4/M8 source owners. No privacy scope was widened during testing.
4. **Repository-wide checks.** Investigate Windows JUnit file cleanup for M1, and send the three lint errors to the field execution owners. Android WebView and remote deployment were not exercised.

The backend delivery contains these acceptance documents. The M1 adapter patch is delivered separately. The frontend delivery contains the recovered module files and documentation. The existing upstream/shared files, database credentials, compiled outputs, test data directories and dependencies are excluded from the PR packages.
