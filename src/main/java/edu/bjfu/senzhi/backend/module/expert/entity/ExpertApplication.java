package edu.bjfu.senzhi.backend.module.expert.entity;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import java.time.LocalDateTime;

/** Persistence record for exp_application. */
public class ExpertApplication {
    private Long id;
    private Long expertId;
    private String specialty;
    private String bio;
    private ExpertApplicationStatus status;
    private LocalDateTime submittedAt;
    private Long reviewedByUserId;
    private LocalDateTime reviewedAt;
    private String reviewNote;
    /** Read from the database-generated column. */
    private Long pendingExpertId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getExpertId() { return expertId; }
    public void setExpertId(Long expertId) { this.expertId = expertId; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public ExpertApplicationStatus getStatus() { return status; }
    public void setStatus(ExpertApplicationStatus status) { this.status = status; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public Long getReviewedByUserId() { return reviewedByUserId; }
    public void setReviewedByUserId(Long reviewedByUserId) { this.reviewedByUserId = reviewedByUserId; }

    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }

    public Long getPendingExpertId() { return pendingExpertId; }
    public void setPendingExpertId(Long pendingExpertId) { this.pendingExpertId = pendingExpertId; }
}
