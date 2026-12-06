# M6 database review package

| File | Review purpose |
|---|---|
| [sql/m6_expert.sql](../../sql/m6_expert.sql) | Four assigned M6 tables and three additions for lead review |
| [sql/data/06_expert_seed.sql](../../sql/data/06_expert_seed.sql) | Ten M6 questions, certification outcomes and identification-review fixtures resolved against team data |
| [tests/test.sql](tests/test.sql) | SQL assertions, rollback-only state changes and documented rejection probes |
| [database-design.md](database-design.md) | Requirements, old-to-new schema mapping, transaction boundaries and pending decisions |
| [data-dictionary.md](data-dictionary.md) | Field types, defaults, constraints and index purposes |
| [er-diagram.md](er-diagram.md) | M6 and shared-table relationships |
| [state-machine.md](state-machine.md) | Certification, Q&A and review transitions |
| [integration-contract.md](integration-contract.md) | Verified owner table shapes and Java contracts, proposed integration and handoffs |

Target branch `feature-expert`. Review reference `Refs #12`. The requested review covers SQL and design only. The existing consolidated `sql/01_schema.sql` remains under the team lead's control.

## Reproduce the database checks

Use an empty, isolated MySQL instance. The schema targets MySQL 8.0.17 or later. In DBeaver, select the isolated connection and use **Execute SQL Script** for each file in order. Set **Commit type** to **No commit**, select **Stop + rollback** for script errors, and enable **Fetch query results**. The scripts provide their own transaction boundaries. Keep foreign key checks enabled and run each transaction in one session. [DBeaver SQL execution](https://dbeaver.com/docs/dbeaver/SQL-Execution/)

| Order | File from the team repository or this package | Sandbox preparation |
|---|---|---|
| 1 | `sql/00_create_db.sql`, `sql/01_schema.sql`, `sql/data/01_auth_seed.sql` | Select the resulting `senzhi_db` schema. |
| 2 | `sql/m2_species_taxonomy.sql`, `sql/data/02_species_seed.sql` | On a verified empty sandbox, omit four fixture-cleanup `DELETE` statements in a local copy. |
| 3 | `sql/m3_kg_qa.sql`, `sql/data/03_m3_kg_qa_seed.sql` | In local copies, normalize both `USE senzhi` directives to `USE senzhi_db` for a unified run. Report the upstream mismatch to M3/M1. |
| 4 | `sql/m4_identify_sample.sql`, `sql/data/05_m4_identify_sample.sql` | On a verified empty sandbox, omit five fixture-cleanup `DELETE` statements in a local copy. |
| 5 | `sql/m5_community_notification.sql`, `sql/data/05_community_notify_seed.sql`, `sql/08_field_exec_schema.sql` | M5 owns inbox rows. M8 provides observation DDL. |
| 6 | `sql/m6_expert.sql`, `sql/data/06_expert_seed.sql`, `docs/m6/tests/test.sql` | Use the same selected schema. Install the M6 DDL once in a fresh schema. |

The M6 seed requires the upstream M1, M2 and M4 fixtures. It resolves users, active roles, file and result context, and species using team data. It writes M6 rows. Use a fresh M6 schema for the demonstration. The supplied M3 seed can initialize its knowledge data but creates no user chat messages. The snapshot supplies no M7 table DDL or M8 observation seed. The stock M6 seed leaves optional chat and observation references empty. It leaves certification and evidence file bindings to the M1 service or a separately approved integration fixture.

Review the seed preflight and the final question-state count. The stock distribution is two pending assignment, one pending acceptance, two processing, one pending supplement, two answered, and two closed. The final row of the test should contain 13 `PASS` values. It uses guarded updates and rolls back probe writes. For each optional rejection probe, start a separate transaction in the same editor session, execute the SQL statement after its error label, then roll back.

## SQL validation record

The supplied `backend-main.zip` snapshot has SHA-256 `492d5161269501c43fa15710769a66bebe306b119f6b08318ccb7f0a5870088e`. The group load order above and the M6 scripts were exercised on MySQL Community Server 8.4.13 on Windows using a fresh workspace data directory and a private named pipe with TCP disabled. Foreign key checks were enabled. The source archive and all extracted upstream scripts were kept unchanged. The sandbox adjustments were confined to local copies.

- The M6 DDL created seven tables with 20 restrictive foreign keys. Twelve show `RESTRICT` and eight show InnoDB's immediate `NO ACTION`. M6 uses 12 cross-module FKs and eight internal FKs. Metadata verified the signed M3 message ID and unsigned M8 observation ID.
- The seed produced ten questions across all six states. All 13 delivered SQL assertions passed and all 12 rejection probes returned the expected error codes. Tests covered certification decisions, refusal and reoffer, supplement loops, closure, logical deletion guards, verification history, original identification-result checks and stale versions.
- A two-session assignment probe committed one offer and advanced the question to version one. The second session used the stale expected version and updated zero rows. The final state was `PENDING_ACCEPTANCE` with exactly one active assignment.
- The optional stock observation check reported `SKIP` because upstream contains no observation rows. A separate rollback-only lab probe used the real M3 and M8 table definitions. It validated SQL ownership predicates and preserved the exact large signed chat ID and unsigned observation ID. It used a synthetic M8 task reference because M7 tables are absent. Scratch rows did not persist.
- MySQL 8.4 emitted expected deprecation warnings for the repository's integer display widths and upstream `VALUES()` usage. This run covers the SQL behavior on 8.4.13. MySQL 8.0, runtime Java authorization and notifications, and Apifox endpoint tests were outside this verification run.

## Review decisions

1. Approve `exp_application`, `exp_assignment` and `exp_verification_request` and confirm where the lead will add the reviewed DDL to the consolidated schema.
2. Confirm M1 additive or serialized role grants, expert-only evidence viewing and reserved file binding types. Confirm requester-only publication, text sanitization and any moderation.
3. Agree on M3 database naming and transfer contract, M4 result-level authorization, M7/M8 scoped observation data, M5 topic names, and the M9 business-history and audit contracts.
4. Confirm the proposed state codes in Apifox and provide shared fixtures for chat transfer, field review and authorized protected attachments.
