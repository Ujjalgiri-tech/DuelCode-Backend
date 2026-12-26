package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Module-scoped adaptive recommendation returned to the module detail page.
 * The decision is made by the Python engine from this user's evaluated
 * attempts in this module only; Java validates the chosen problem and persists it.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleRecommendationDTO {
    private Long moduleId;
    private String moduleName;
    private String moduleDisplayName;
    private String moduleDescription;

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
    private Boolean fallbackUsed;
    private Boolean moduleCompleted;

    private Long recommendationId;
    private Long problemId;
    private String title;
    private String slug;
    private String description;
    private String difficulty;
    private Integer timeLimit;
    private Integer memoryLimit;
    private String supportedLanguages;
    private Integer totalQuestions;
    private Integer solvedQuestions;
    private LocalDateTime createdAt;
}
