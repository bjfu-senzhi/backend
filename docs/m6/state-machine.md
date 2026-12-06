# M6 workflow states

The course assignment fixes the six question states and the three verification outcomes. The English codes and other internal states below are proposed for Apifox confirmation. The snapshot includes no M6 API export. Actor identity and scope come from the server session.

## Expert certification

```mermaid
stateDiagram-v2
    [*] --> PENDING_REVIEW: User submits a new dossier with proof
    PENDING_REVIEW --> APPROVED: Scoped administrator approves and grants authority
    PENDING_REVIEW --> REJECTED: Scoped administrator records a rejection reason
    APPROVED --> [*]
    REJECTED --> [*]
```

Each attempt has its own `exp_application` row and retains the submitted details and proof links. A rejected user may submit a new pending row under the same profile. A profile lock and generated unique key serialize pending attempts. Review updates the selected pending row and records the actual reviewer and timestamp. Approval, the M1 role operation and the M5 notice belong in one transaction. Coordinating the M1 role replacement protocol is a deployment prerequisite. A protected direct grant is an M1 policy decision.

## Expert questions

```mermaid
stateDiagram-v2
    [*] --> PENDING_ASSIGNMENT: Owner submits
    PENDING_ASSIGNMENT --> PENDING_ACCEPTANCE: Administrator offers assignment
    PENDING_ACCEPTANCE --> PENDING_ASSIGNMENT: Offered expert declines
    PENDING_ACCEPTANCE --> PROCESSING: Offered expert accepts
    PROCESSING --> PENDING_SUPPLEMENT: Assigned expert requests evidence
    PENDING_SUPPLEMENT --> PROCESSING: Owner submits evidence
    PROCESSING --> ANSWERED: Assigned expert posts final answer
    ANSWERED --> CLOSED: Owner confirms resolution
    CLOSED --> [*]
```

| Action | Required changes |
|---|---|
| Submit | Create a private question at version zero. Validate optional context and bind authorized initial evidence. |
| Assign | Insert an `OFFERED` assignment under the locked question and notify the expert. |
| Accept | Set the current offer to `ACCEPTED` and save its response time. |
| Decline | Set the offer to `DECLINED` with response time and reason. A new offer then uses a new assignment ID. |
| Request a supplement | Add a `SUPPLEMENT_REQUEST` turn and notify the owner. |
| Submit a supplement | Add a `SUPPLEMENT` turn, bind approved evidence, and notify the accepted expert. The accepted assignment continues. |
| Answer | Add the final `ANSWER` turn under the accepted assignment and notify the owner. |
| Close | Record `closed_at` on the question and set the accepted assignment to `COMPLETED` with its completion time. |

Each action updates the aggregate and dependent rows atomically. During processing the requester and accepted expert can post `COMMENT` turns. The supplement loop can repeat. The owner may opt in to public text at `ANSWERED` or `CLOSED`. Visibility, comments and logical deletion do not create more question states. Each versioned user-visible write advances the same aggregate version.

## Expert verification

```mermaid
stateDiagram-v2
    [*] --> PENDING_REVIEW: Owner submits one eligible source
    PENDING_REVIEW --> PENDING_REVIEW: Scoped administrator assigns an expert
    PENDING_REVIEW --> PENDING_SUPPLEMENT: Assigned expert records NEEDS_SUPPLEMENT
    PENDING_SUPPLEMENT --> PENDING_REVIEW: Owner supplies evidence for the latest round
    PENDING_REVIEW --> COMPLETED: Assigned expert records CONFIRMED or INCONCLUSIVE
    COMPLETED --> [*]
```

Requests can begin unassigned. The reviewer appends a numbered round while holding the versioned request lock. A species-targeted confirmation includes an eligible `bio_species.id`. A confirmed non-species result such as a count can omit it. The owner can fill the three supplemental fields on the latest `NEEDS_SUPPLEMENT` round once and attach files to that round's ID. In one transaction, store the package, bind its files, update the request, and send the eligible notice. The next review appends a new round. Both completion outcomes are retained, and any later request starts a new case. Original identification results and field observations remain under their owners.

See the [integration contract](integration-contract.md) for role, attachment, source, notification and future M9 audit boundaries.
