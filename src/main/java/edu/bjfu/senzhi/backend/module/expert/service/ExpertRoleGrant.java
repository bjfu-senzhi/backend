package edu.bjfu.senzhi.backend.module.expert.service;

/** Optional M6 integration port for an approved M1 additive grant adapter. */
public interface ExpertRoleGrant {
    /** Idempotently grant EXPERT while preserving other roles and joining the caller's transaction. */
    void ensureExpertRole(Long userId);
}
