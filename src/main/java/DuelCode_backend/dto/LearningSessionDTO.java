package DuelCode_backend.dto;

import DuelCode_backend.Enum.AssessmentType;
import DuelCode_backend.Enum.LearningSessionStatus;
import DuelCode_backend.model.LearningSession;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Session summary returned inside assessment start/next responses. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningSessionDTO {

    private Long sessionId;
    private AssessmentType assessmentType;
    private LearningSessionStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private long attemptsInSession;
    private int targetQuestions;

    public static LearningSessionDTO from(LearningSession s, long attempts, int target) {
        if (s == null) return null;
        return LearningSessionDTO.builder()
            .sessionId(s.getId())
            .assessmentType(s.getAssessmentType())
            .status(s.getSessionStatus())
            .startedAt(s.getStartedAt())
            .completedAt(s.getCompletedAt())
            .attemptsInSession(attempts)
            .targetQuestions(target)
            .build();
    }
}
