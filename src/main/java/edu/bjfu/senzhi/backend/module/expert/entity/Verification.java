package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.VerificationConclusion;
import java.time.LocalDateTime;

/** Persistence record for biz_verification. */
public class Verification {
    private Long id;
    private Long requestId;
    private Long roundNo;
    private Long expertId;
    private VerificationConclusion conclusion;
    private Long confirmedSpeciesId;
    private String opinion;
    private LocalDateTime reviewedAt;
    private Long supplementedByUserId;
    private LocalDateTime supplementedAt;
    private String supplementBody;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }

    public Long getRoundNo() { return roundNo; }
    public void setRoundNo(Long roundNo) { this.roundNo = roundNo; }

    public Long getExpertId() { return expertId; }
    public void setExpertId(Long expertId) { this.expertId = expertId; }

    public VerificationConclusion getConclusion() { return conclusion; }
    public void setConclusion(VerificationConclusion conclusion) { this.conclusion = conclusion; }

    public Long getConfirmedSpeciesId() { return confirmedSpeciesId; }
    public void setConfirmedSpeciesId(Long confirmedSpeciesId) { this.confirmedSpeciesId = confirmedSpeciesId; }

    public String getOpinion() { return opinion; }
    public void setOpinion(String opinion) { this.opinion = opinion; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public Long getSupplementedByUserId() { return supplementedByUserId; }
    public void setSupplementedByUserId(Long supplementedByUserId) { this.supplementedByUserId = supplementedByUserId; }

    public LocalDateTime getSupplementedAt() { return supplementedAt; }
    public void setSupplementedAt(LocalDateTime supplementedAt) { this.supplementedAt = supplementedAt; }

    public String getSupplementBody() { return supplementBody; }
    public void setSupplementBody(String supplementBody) { this.supplementBody = supplementBody; }
}
