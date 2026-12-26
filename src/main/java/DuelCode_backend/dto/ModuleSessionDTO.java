package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Current state of a sequential module learning session. Only the currently
 * assigned question is returned; the next question is never revealed before
 * the user advances with an accepted official submission.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleSessionDTO {
    private Long sessionId;
    private Long moduleId;
    private String moduleName;
    private String moduleDisplayName;
    private String moduleDescription;
    private String moduleIcon;
    private String moduleTone;
    private String sessionStatus;

    private Integer questionNumber;
    private Long currentProblemId;
    private String title;
    private String difficulty;
    private Integer timeLimit;
    private Integer memoryLimit;
    private String supportedLanguages;
    private Boolean currentAccepted;
    private Boolean runVerified;
    private Boolean canAdvance;
    private Boolean moduleCompleted;
    private String message;

    private String engine;
    private Double overallAccuracy;
    private Double recentAccuracy;
    private Integer recentWindowSize;
    private Integer attemptsInWindow;
    private Integer acceptedInWindow;
    private Integer evaluatedAttempts;
    private Integer acceptedAttempts;
    private String recommendedDifficulty;
    private String difficultyBasis;
    private Double difficultyMetricAccuracy;
    private Boolean slidingWindowActive;
    private Integer slidingWindowMinAttempts;
    private Integer possibleWindows;
    private Integer windowStartIndex;
    private Integer windowEndIndex;
    private String reason;
    private Integer totalQuestions;
    private Integer solvedQuestions;
}
