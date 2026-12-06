# M6 database design

The backend repository assigns four tables to M6 in `AGENTS.md` and `module/expert/README.md`. This proposal implements the course assignment's expert certification, six-state Q&A, and review of machine identifications and field observations. It uses three additional tables that require lead approval. See [integration-contract.md](integration-contract.md) for verified Java interfaces, logical references, and owner decisions.

## Tables and changes from the standalone design

| Standalone object | Proposed repository object | Reason and review status |
|---|---|---|
| `expert_profile` | `exp_profile` | Stable M6 identity per account. Permissions are resolved through M1 and professional details through the approved dossier. |
| `expert_question` | `exp_question` | Current Q&A state, source and routing hints, visibility, owner, close time and optimistic version. |
| `expert_reply` | `exp_reply` | Immutable dialogue, supplement request, supplement submission, and final answer, scoped to an assignment. |
| `verification` | `biz_verification` | Numbered expert decision with conclusion, opinion, optional confirmed species, and at most one submitted supplement package attached to the round. |
| `expert_application` | `exp_application` | **Lead approval required.** One submitted dossier and decision per attempt preserves rejection and reapplication history. One pending application per expert is enforced by a generated unique key. |
| `expert_assignment` | `exp_assignment` | **Lead approval required.** One offer per row preserves dispatch and response history. A generated unique key enforces one offered or accepted assignment per question. |
| `verification_request` | `exp_verification_request` | **Lead approval required.** One case with exactly one source and an independent assignment, status, and lock/version, so the case can exist before its first round. |
| `expert_question_transition` | Typed M6 records now and future M9 business history | Offered, accepted, declined and completed assignments retain actual participants and times. Replies store typed turns and actual authors. The question preserves the requester, original submission time and closure time. M9 will supply the general transition and operation timeline after its owner publishes the contract. |
| `verification_supplement` | Supplemental fields on `biz_verification` | A round requesting evidence can receive one package. The package has its own actor, note, time and M1 file bindings. Multiple supplement cycles produce multiple numbered review decisions. |
| `m6_notification_outbox` | Transactional M5 `NotificationService.send` | The Spring implementation participates in the caller's transaction on the common data source. No M6 queue, event key, delivery ledger or duplicate inbox. |
| Mock public tables and parallel integration DDL | Existing team schema | The standalone mock remains in its original package. The three confirmed parent tables use restrictive physical keys. M3 and M8 links use owner-validated logical references. |

## Repository conventions

M6 uses InnoDB, `utf8mb4`, `BIGINT UNSIGNED AUTO_INCREMENT` keys, `DATETIME` fields and `is_deleted TINYINT(1) DEFAULT 0` for archivable aggregate rows. The new `chat_message_id` is signed `BIGINT`, matching the M3 source. Token fields retain the `utf8mb4_0900_bin` collation to reject padded or case-variant state values. MySQL 8.0.17 is the minimum for that collation. Set a consistent application and database session timezone across modules. [MySQL 8.0.17 release notes](https://dev.mysql.com/doc/relnotes/mysql/8.0/en/news-8-0-17.html)

The DDL restricts physical parent deletion. MySQL applies immediate restrictive behavior by default when referential actions are omitted. Use that default on columns that also participate in a `CHECK`. Source indexes support logical references and owner-assisted lookup. Enforced foreign keys guarantee existence. The owning service determines whether a source is active, eligible and accessible. M6 retains original source identifiers and writes confirmed expert values only to its own tables. [MySQL foreign key constraints](https://dev.mysql.com/doc/refman/8.0/en/create-table-foreign-keys.html)

The question's active handler is derived from `exp_assignment.active_question_id`. The two columns tying replies to their question and assignment are intentional. The composite FK prevents a reply from mixing two questions and the direct question key supports an ordered timeline. Cases and their numbered decisions keep mutable workflow state separate from scientific findings. A decision and its reviewer, conclusion, opinion and species remain immutable after insert. A supplement may fill the initially null fields on a `NEEDS_SUPPLEMENT` decision exactly once through the guarded command.

## Transactions and history

The service resolves the actual account and acting role, opens a shared transaction, locks the aggregate by primary key, then revalidates status, active source and permission. Each versioned write requires the expected version, current status and `is_deleted = 0` in the update. A successful write increments `version` once. The service rolls back all assignment, reply, evidence and notification writes if any required step fails. A stale command returns a conflict. For certification, lock the profile and require a pending application before making a decision. Coordinate approval with M1's role update protocol before using real approval against concurrent role editing.

The assignment row records the administrator, recipient and response. The recipient account is the responder and the requester closes the question. The timeline orders dialogue by `created_at, id`, review rounds by `round_no`, and offers by `assigned_at, id`. Typed M6 records can explain ordinary processing, including refusal and every supplement cycle. A comprehensive cross-module audit with the execution role, reasons for privacy changes, and exact order across event types waits for the M9 contract. A failed operation or a failed attempt to pass authorization does not create a business history row.

The three sanctioned role paths are the requester, an eligible designated expert, and a scoped administrator. The actual roles use M1 codes. An administrator may assign and review certification. A professional response or verification requires acting under effective `EXPERT` permission within the assignment. Scope, active account and archived aggregate checks apply to both reads and writes. The final handling expert's historical access is still gated by an active grant and scope. A declined expert loses offer-based access.

## Visibility, list queries and controlled deletion

Questions begin private. After an answer or closure, the owner can explicitly enable a text-only public projection of sanitized question and final answer content. Public endpoints omit files, raw linked records, internal turns, reviewer evidence and sensitive locations. Require both M6 object authorization and M1 file authorization for every file access. Until M1 approves a scoped evidence access policy usable by an assigned expert, the protected file remains unavailable to that actor and the application must show the limitation. See [integration-contract.md](integration-contract.md).

Use the same owner or admin scope, status, archive and keyword predicates for count and page queries. Stable ordering uses `created_at DESC, id DESC` and bounded page size. Compound keys support personal questions, filtered queues, public visibility, expert work, source history and application review. Bind parameters and escape wildcard input before substring matching. Add full-text indexing only if supported by an agreed Chinese-text search policy and volume warrants it.

Allow logical deletion for closed questions and completed review requests. Deactivate an expert profile only when no pending application or active work remains and M1 role handling is coordinated. Set `is_deleted`, deletion time and actual deleting user together. Preserve child rows and source links. For a batch, authorize and guard each selected row independently in a transaction, and return the shared per-item success and failure format. Afterward apply the same filters and fall back to the last valid page. M9 owns general audit history and any future archive operations on its tables.

## Requirements still to confirm

- Approve the three extra tables and the proposed M6 enum codes in Apifox. The supplied snapshot includes the local Apifox settings and M2 OpenAPI export. It does not contain an authoritative M6 API export.
- Confirm M1 additive grant or concurrency protocol, and agree how to handle a revoked expert's active work while preserving the six Q&A states. A protected direct grant, if approved, creates or resolves a stable profile and remains an M1 authorization action.
- Confirm M1 binding type codes and expert evidence access, M3 schema alignment and transfer ownership contract, M4 result-level authorization, M7/M8 scoped observation lookup, M5 notification types, and M9 history and audit interfaces.
- Confirm owner opt-in and moderation for public text, evidence policy for media-only supplements, and how to route expert-group preferences. The proposed flow creates a new question after closure and a new verification request after completion when additional expert work is needed.
