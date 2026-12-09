package edu.bjfu.senzhi.backend.module.expert.vo;

import edu.bjfu.senzhi.backend.module.expert.entity.*;
import edu.bjfu.senzhi.backend.module.expert.enums.*;
import java.time.LocalDateTime;
import java.util.List;

public final class ExpertViews {
    private ExpertViews() {}

    public static final class Specialist {
        public final Long expertId;
        public final String displayName;
        public final String specialty;
        public Specialist(Long expertId, String displayName, String specialty) {
            this.expertId = expertId; this.displayName = displayName; this.specialty = specialty;
        }
    }

    public static final class FileSummary {
        public final Long id;
        public final String name;
        public final String mediaType;
        public FileSummary(Long id, String name, String mediaType) {
            this.id = id; this.name = name; this.mediaType = mediaType;
        }
    }

    public static final class Application {
        public final Long id;
        public final Long expertId;
        public final String specialty;
        public final String bio;
        public final ExpertApplicationStatus status;
        public final LocalDateTime submittedAt;
        public final LocalDateTime reviewedAt;
        public final String reviewNote;
        public final List<FileSummary> files;
        public Application(ExpertApplication row, boolean includeReview, List<FileSummary> files) {
            id = row.getId(); expertId = row.getExpertId(); specialty = row.getSpecialty(); bio = row.getBio();
            status = row.getStatus(); submittedAt = row.getSubmittedAt(); reviewedAt = row.getReviewedAt();
            reviewNote = includeReview ? row.getReviewNote() : null; this.files = files;
        }
    }

    public static final class Assignment {
        public final Long id;
        public final Long expertId;
        public final ExpertAssignmentStatus status;
        public final LocalDateTime assignedAt;
        public final LocalDateTime respondedAt;
        public final LocalDateTime completedAt;
        public final String declineReason;
        public Assignment(ExpertAssignment row, boolean showReason) {
            id = row.getId(); expertId = row.getExpertId(); status = row.getStatus(); assignedAt = row.getAssignedAt();
            respondedAt = row.getRespondedAt(); completedAt = row.getCompletedAt();
            declineReason = showReason ? row.getDeclineReason() : null;
        }
    }

    public static final class Turn {
        public final Long id;
        public final ExpertReplyType type;
        public final String text;
        public final LocalDateTime createdAt;
        public final List<FileSummary> files;
        public Turn(ExpertReply row, List<FileSummary> files) {
            id = row.getId(); type = row.getReplyType(); text = row.getBody();
            createdAt = row.getCreatedAt(); this.files = files;
        }
    }

    public static final class Question {
        public final Long id;
        public final String title;
        public final String specialty;
        public final String body;
        public final ExpertQuestionStatus status;
        public final ExpertQuestionVisibility visibility;
        public final Long version;
        public final LocalDateTime createdAt;
        public final LocalDateTime closedAt;
        public final Long observationId;
        public final Long chatMessageId;
        public final List<FileSummary> files;
        public final List<Turn> turns;
        public final List<Assignment> assignments;
        public Question(ExpertQuestion row, boolean showContent, boolean owner,
                        List<FileSummary> files, List<Turn> turns, List<Assignment> assignments) {
            id = row.getId(); title = showContent ? row.getTitle() : null;
            specialty = row.getRequestedSpecialty(); body = showContent ? row.getBody() : null;
            status = row.getStatus(); visibility = row.getVisibility(); version = row.getVersion();
            createdAt = row.getCreatedAt(); closedAt = row.getClosedAt();
            observationId = owner ? row.getObservationId() : null; chatMessageId = owner ? row.getChatMessageId() : null;
            this.files = files; this.turns = turns; this.assignments = assignments;
        }
    }

    public static final class Review {
        public final Long id;
        public final Long version;
        public final String note;
        public final VerificationRequestStatus status;
        public final Long expertId;
        public final String sourceType;
        public final LocalDateTime createdAt;
        public final List<FileSummary> files;
        public final List<Round> rounds;
        public Review(VerificationRequest row, List<FileSummary> files, List<Round> rounds) {
            id = row.getId(); version = row.getVersion(); note = row.getRequestNote(); status = row.getStatus();
            expertId = row.getAssignedExpertId(); createdAt = row.getCreatedAt();
            sourceType = row.getIdentifyResultId() == null ? "OBSERVATION" : "IDENTIFICATION";
            this.files = files; this.rounds = rounds;
        }
    }

    public static final class Source {
        public final Long id;
        public final Long taskId;
        public final String kind;
        public final Long speciesId;
        public final String speciesName;
        public final java.math.BigDecimal score;
        public final Boolean mock;
        public final Integer targetCount;
        public Source(Long id, Long taskId, String kind, Long speciesId, String speciesName,
                      java.math.BigDecimal score, Boolean mock, Integer targetCount) {
            this.id = id; this.taskId = taskId; this.kind = kind; this.speciesId = speciesId;
            this.speciesName = speciesName; this.score = score; this.mock = mock; this.targetCount = targetCount;
        }
    }

    public static final class Round {
        public final Long id;
        public final Long roundNo;
        public final VerificationConclusion conclusion;
        public final Long speciesId;
        public final Long expertId;
        public final String opinion;
        public final LocalDateTime reviewedAt;
        public final String supplement;
        public final LocalDateTime supplementedAt;
        public final List<FileSummary> files;
        public Round(Verification row, List<FileSummary> files) {
            id = row.getId(); roundNo = row.getRoundNo(); conclusion = row.getConclusion();
            speciesId = row.getConfirmedSpeciesId(); expertId = row.getExpertId(); opinion = row.getOpinion();
            reviewedAt = row.getReviewedAt(); supplement = row.getSupplementBody();
            supplementedAt = row.getSupplementedAt(); this.files = files;
        }
    }
}
