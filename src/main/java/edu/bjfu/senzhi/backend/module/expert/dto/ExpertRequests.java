package edu.bjfu.senzhi.backend.module.expert.dto;

import edu.bjfu.senzhi.backend.module.expert.enums.ExpertApplicationStatus;
import edu.bjfu.senzhi.backend.module.expert.enums.ExpertQuestionVisibility;
import edu.bjfu.senzhi.backend.module.expert.enums.VerificationConclusion;

import javax.validation.Valid;
import javax.validation.constraints.*;
import java.util.List;

public final class ExpertRequests {
    private ExpertRequests() {}

    public static class Application {
        @NotBlank @Size(max = 120) public String specialty;
        @NotBlank @Size(max = 5000) public String bio;
        @NotEmpty @Size(max = 10) public List<@NotNull @Positive Long> fileIds;
    }

    public static class Review {
        @NotNull public ExpertApplicationStatus decision;
        @Size(max = 1000) public String note;
    }

    public static class Question {
        @NotBlank @Size(max = 240) public String title;
        @NotBlank @Size(max = 12000) public String body;
        @Size(max = 120) public String specialty;
        @Positive public Long preferredExpertId;
        @Positive public Long observationId;
        @Positive public Long observationUnitId;
        @Positive public Long chatSessionId;
        @Positive public Long chatMessageId;
        public ExpertQuestionVisibility visibility;
        @Size(max = 10) public List<@NotNull @Positive Long> fileIds;
    }

    public static class Version {
        @NotNull @PositiveOrZero public Long version;
    }

    public static class Assignment extends Version {
        @NotNull @Positive public Long expertId;
    }

    public static class Text extends Version {
        @Size(max = 12000) public String text;
        @Size(max = 10) public List<@NotNull @Positive Long> fileIds;
    }

    public static class Decline extends Version {
        @NotBlank @Size(max = 1000) public String reason;
    }

    public static class Publication extends Version {
        @NotNull public ExpertQuestionVisibility visibility;
        @Size(max = 240) public String title;
        @Size(max = 4000) public String question;
        @Size(max = 4000) public String answer;
    }

    public static class ArchiveItem extends Version {
        @NotNull @Positive public Long id;
    }

    public static class ArchiveBatch {
        @NotEmpty @Size(max = 100) public List<@NotNull @Valid ArchiveItem> items;
    }

    public static class Transfer {
        @NotNull @Positive public Long sessionId;
        @NotNull @Positive public Long messageId;
        @NotBlank @Size(min = 5, max = 3000) public String background;
    }

    public static class VerificationRequest {
        @Positive public Long identifyTaskId;
        @Positive public Long identifyResultId;
        @Positive public Long observationId;
        @Positive public Long observationUnitId;
        @NotBlank @Size(max = 12000) public String note;
        @Size(max = 10) public List<@NotNull @Positive Long> fileIds;
    }

    public static class Conclusion extends Version {
        @NotNull public VerificationConclusion conclusion;
        @Positive public Long speciesId;
        @NotBlank @Size(max = 12000) public String opinion;
    }
}
