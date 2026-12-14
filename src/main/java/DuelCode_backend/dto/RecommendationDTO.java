package DuelCode_backend.dto;

import DuelCode_backend.Enum.AssessmentType;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.RecommendationStatus;
import DuelCode_backend.model.QuestionRecommendation;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * GET /api/learning/recommendation/next — the engine's persisted
 * recommendation. Problem fields mirror ProblemDTO's public view (no hidden
 * test data); `reason` explains, from measured performance, why this
 * question was chosen. `assessmentMode` marks initial-assessment picks.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationDTO {

    private Long recommendationId;
    private RecommendationStatus status;
    private String reason;
    private Double score;
    private String skillBeingEvaluated;
    private Boolean assessmentMode;
    /** Assessment progress when assessmentMode=true (1-based current index). */
    private Integer assessmentStep;
    private Integer assessmentTotal;

    // Problem fields
    private Long problemId;
    private Long questionId;
    private String title;
    private String slug;
    private String description;
    private Difficulty difficulty;
    private Long moduleId;
    private String moduleName;
    private Integer timeLimit;
    private Integer memoryLimit;

    private LocalDateTime createdAt;

    public static RecommendationDTO from(QuestionRecommendation r) {
        return from(r, null, null, null, null);
    }

    public static RecommendationDTO from(QuestionRecommendation r, AssessmentType type,
                                         Integer step, Integer total, Boolean assessmentMode) {
        if (r == null) return null;
        var p = r.getProblem();
        return RecommendationDTO.builder()
            .recommendationId(r.getId())
            .status(r.getStatus())
            .reason(r.getRecommendationReason())
            .score(r.getRecommendationScore())
            .skillBeingEvaluated(r.getSkillBeingEvaluated())
            .assessmentMode(assessmentMode != null ? assessmentMode : type == AssessmentType.INITIAL_ASSESSMENT)
            .assessmentStep(step)
            .assessmentTotal(total)
            .problemId(p == null ? null : p.getId())
            .questionId(p == null ? null : p.getId())
            .title(p == null ? null : p.getTitle())
            .slug(p == null ? null : p.getSlug())
            .description(p == null ? null : p.getDescription())
            .difficulty(r.getDifficulty() != null ? r.getDifficulty() : (p == null ? null : p.getDifficulty()))
            .moduleId(p == null || p.getModule() == null ? null : p.getModule().getId())
            .moduleName(p == null || p.getModule() == null ? null : p.getModule().getName())
            .timeLimit(p == null ? null : p.getTimeLimit())
            .memoryLimit(p == null ? null : p.getMemoryLimit())
            .createdAt(r.getCreatedAt())
            .build();
    }
}
