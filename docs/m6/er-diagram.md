# M6 entity relationships

The four core table names are defined in the repository. The three auxiliary tables `exp_application`, `exp_assignment` and `exp_verification_request` need lead approval.

```mermaid
erDiagram
    exp_profile ||--o{ exp_application : submits
    exp_profile o|..o{ exp_question : preferred_for
    exp_profile ||--o{ exp_assignment : receives
    exp_question ||--o{ exp_assignment : has_offers
    exp_question ||..o{ exp_reply : has_turns
    exp_assignment ||--o{ exp_reply : scopes
    exp_profile o|..o{ exp_verification_request : reviews
    exp_profile ||--o{ biz_verification : decides
    exp_verification_request ||--o{ biz_verification : has_rounds

    exp_profile {
        bigint id PK
        bigint user_id FK, UK
        tinyint is_deleted
    }
    exp_application {
        bigint id PK
        bigint expert_id FK
        bigint pending_expert_id UK
        varchar status
    }
    exp_question {
        bigint id PK
        bigint requester_user_id FK
        bigint requested_expert_id FK
        bigint observation_id
        bigint chat_message_id
        varchar status
        varchar visibility
        bigint version
        datetime closed_at
    }
    exp_assignment {
        bigint id PK
        bigint question_id FK
        bigint expert_id FK
        bigint active_question_id UK
        varchar status
    }
    exp_reply {
        bigint id PK
        bigint question_id FK
        bigint assignment_id FK
        bigint author_user_id FK
        varchar reply_type
    }
    exp_verification_request {
        bigint id PK
        bigint requester_user_id FK
        bigint identify_result_id FK
        bigint observation_id
        bigint assigned_expert_id FK
        varchar status
        bigint version
    }
    biz_verification {
        bigint id PK
        bigint request_id FK
        int round_no
        bigint expert_id FK
        varchar conclusion
        bigint confirmed_species_id FK
        bigint supplemented_by_user_id FK
        datetime supplemented_at
    }
```

The composite FK from `exp_reply(assignment_id, question_id)` to `exp_assignment(id, question_id)` guarantees same-question membership. Each request specifies one source. Each pair `(request_id, round_no)` identifies a unique review round. A supplement to that round uses fields on the same row and typed M1 file bindings.

## Team dependencies

Plain lines in this diagram represent the primary physical relationships or their established public joins. Dashed lines represent owner-managed M6 access or pending integration. The data dictionary lists additional user FKs for reviewer, author, dispatcher, supplement and deletion actors.

```mermaid
erDiagram
    sys_user ||--o| exp_profile : identifies
    sys_user ||--o{ exp_question : asks
    sys_user ||--o{ exp_verification_request : requests
    sys_user ||--o{ sys_user_role : holds
    sys_role ||--o{ sys_user_role : grants
    sys_user ||--o{ sys_file : uploaded
    sys_file ||--o{ sys_file_relation : links
    exp_application o|..o{ sys_file_relation : has_proof
    exp_question o|..o{ sys_file_relation : has_evidence
    exp_reply o|..o{ sys_file_relation : has_reply_files
    exp_verification_request o|..o{ sys_file_relation : has_case_files
    biz_verification o|..o{ sys_file_relation : has_supplement_files
    ai_identify_task ||--o{ ai_identify_result : owns
    ai_identify_result o|--o{ exp_verification_request : references_result
    field_observation o|..o{ exp_verification_request : references_observation
    field_observation o|..o{ exp_question : provides_context
    qa_chat_session ||..o{ qa_chat_message : owns
    qa_chat_message o|..o{ exp_question : transfers_from
    bio_species o|--o{ biz_verification : confirmed_species
    sys_user ||--o{ sys_notification : receives
    exp_question o|..o{ sys_notification : has_notice
    exp_application o|..o{ sys_notification : has_notice
    exp_verification_request o|..o{ sys_notification : has_notice
```

`qa_chat_message.id` and the matching logical M6 field are signed `BIGINT`. `field_observation.id` and its M6 references are unsigned. The M9 audit and history tables are planned in the repository. Their structure and relationships are pending an owner contract.
