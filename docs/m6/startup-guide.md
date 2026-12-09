# M6 local startup and demo

## Open the acceptance environment

The verified Windows setup uses JDK 21.0.12.1, Maven Wrapper 3.9.16, Node 22.23.4, npm 10.9.9, Vite 8.4.0, MySQL 8.4.13 and Tomcat 9.0.112. Java artifacts use classfile version 52. The team baseline targets Java 8 and Tomcat 9 because it imports `javax.servlet`.

| Target | Local URL |
|---|---|
| Baseline desktop | `http://127.0.0.1:15183/#/expert` |
| Baseline mobile | `http://127.0.0.1:15183/#/m/expert` |
| Baseline admin | `http://127.0.0.1:15183/#/admin/experts` |
| Baseline backend API | `http://127.0.0.1:18083/api` |
| Isolated M1 approval preview | `http://127.0.0.1:15184/#/expert/apply` |
| Approval preview backend API | `http://127.0.0.1:18084/api` |

Both backend deployments use the ROOT context. The approval preview uses the same isolated database and a separate application process with the unmerged, review-only M1 adapter. Browser cookies are scoped by host and path. Use separate browser profiles, or use one port pair at a time and sign in again when switching.

## Rebuild on another workstation

1. Prepare an isolated MySQL instance bound to loopback with a private data directory and an unused port. Verify `SELECT @@datadir, @@bind_address, @@port, @@foreign_key_checks;` against the instance you intended. Create local credentials for that instance and keep them outside the repository. Use a fresh schema. Tests in the supplied backend can also read the database configuration, so set the isolated connection before running Maven.
2. In that instance, create the schema with `sql/00_create_db.sql`. Run the following in order with the MySQL client or DBeaver, with foreign keys enabled.

   | Order | SQL files |
   |---|---|
   | M1 | `01_schema.sql`, `data/01_auth_seed.sql` |
   | M2 | `m2_species_taxonomy.sql`, `data/02_species_seed.sql` |
   | M3 | `m3_kg_qa.sql`, `data/03_m3_kg_qa_seed.sql` |
   | M4 | `m4_identify_sample.sql`, `data/05_m4_identify_sample.sql` |
   | M5 | `m5_community_notification.sql`, `data/05_community_notify_seed.sql` |
   | M7 and M8 | `07_org_area_plan_schema.sql`, `data/07_org_area_plan_seed.sql`, `08_field_exec_schema.sql`, `08_field_exception_review.sql` |
   | M6 | `m6_expert.sql`, `data/06_expert_seed.sql`, `migrations/m6_phase2.sql` |

   For a fresh import, use scratch copies of the M3 DDL and seed with their `USE senzhi;` directed to `senzhi_db`. Omit reset `DELETE` lines from the temporary M2 and M4 seed copies. The shared originals remain intact.
3. Use PowerShell from the backend root. Set the credentials in the current terminal and provide the JDK location.

   ```powershell
   $env:JAVA_HOME = Split-Path (Split-Path (Get-Command javac).Source)
   $dbPort = Read-Host 'Isolated MySQL port'
   $dbUser = Read-Host 'Isolated MySQL user'
   $dbPassword = Read-Host 'Isolated MySQL password' -MaskInput
   $env:JDK_JAVA_OPTIONS = "-Djdbc.url=jdbc:mysql://127.0.0.1:$dbPort/senzhi_db?allowPublicKeyRetrieval=true&sslMode=DISABLED -Djdbc.username=$dbUser -Djdbc.password=$dbPassword"
   .\mvnw.cmd clean package
   ```

   The optional M6 database suites specifically require their isolation checks, including a high loopback port and an instance data-directory name matching `m6phase1_[a-f0-9]{32}`. On such an instance also set `M6_TEST_DB_PASSWORD` in the terminal and pass `-Dm6.test.instance=<instance> -Dm6.test.port=<port> -Dm6.test.user=<user>` to Maven. Use the wrapper test output to confirm the suites actually ran.
4. Deploy the WAR as `ROOT.war` in a dedicated Tomcat 9 instance with its own `CATALINA_BASE`, using the same isolated JDBC settings. Configure its HTTP connector for loopback and an unused port, then run `%CATALINA_HOME%\bin\catalina.bat run` from Command Prompt. Use a separate Tomcat base for the coordination preview after approving the adapter. The accepted workspace uses embedded Tomcat with the exploded contents of the Maven WAR.
5. In the frontend repo, copy the frontend PR-ready overlay into matching source directories. Apply the separate route patch after M1 approval. For a test copy only, the patch may be validated with `git apply --check <absolute-patch-path>`, then applied with `git apply <absolute-patch-path>`. In PowerShell from the frontend root:

   ```powershell
   npm ci
   npm run lint
   npm run build
   $env:VITE_M6_MOCK = 'false'
   $env:VITE_API_PROXY_TARGET = 'http://127.0.0.1:18083'
   npm run dev -- --host 127.0.0.1 --port 15183 --strictPort
   ```

6. Confirm `GET /api/expert/questions/public` returns the platform JSON envelope via the Vite URL. Perform protected actions from the browser login so the session cookie is carried by the shared fetch wrapper.

### Restart the already prepared acceptance workspace

From `work/m6-acceptance`, keep its isolated MySQL instance running, then launch the saved builds in separate PowerShell windows:

```powershell
.\start-war.ps1
# Approval preview only:
.\start-war.ps1 -Port 18084 -Artifact overlay-webapp
```

Run the frontend command above with `15183 → 18083`. For the preview use `15184 → 18084` and Vite's `--bypass-lock` only if both local dev servers must run from the same directory.

## Demo accounts and three scenarios

Use the common demo account password documented in the backend M1 acceptance guide. It is an application login for the seed data. Keep the isolated MySQL password separate.

| Account | Use |
|---|---|
| `user_demo` | Requester, private questions, certification history |
| `expert_botany`, `expert_zoology` | Offered and accepted assignments, refusal and reassignment |
| `sysadmin` | Certification review and assignment |
| `superadmin` | Owner of the seed M4 identification tasks, with admin scope |
| `worker_a` | Unit-scoped owner for an M8 observation fixture, if that fixture has been created |

1. **Certification.** Register a fresh ordinary account. Upload a small PNG proof privately and submit. Approve with the administrator in the approved adapter build or isolated preview. On the applicant page choose “刷新认证状态与角色”, then open the expert workbench. On baseline, demonstrate the pending approval error or the complete rejection and resubmission path.
2. **Question.** Submit a private question as `user_demo`. Assign one expert, decline it with a reason, then reassign. Accept, request evidence, return as requester to supplement, then answer as expert. Close as requester. To demo public visibility, explicitly enter sanitized title, question and answer. View it in an anonymous tab and archive only after closing.
3. **Verification.** Use a successful recognition candidate owned by the account or an eligible unit-scoped observation. Create a review and assign an expert. Demonstrate a supplement round and a final outcome, optionally selecting a catalog species. Read both rounds and the original source as the requester. The source remains a separate record. On the expert screen, explain the current private-source access constraint.
