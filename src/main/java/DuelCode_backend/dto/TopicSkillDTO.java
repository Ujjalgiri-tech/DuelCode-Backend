package DuelCode_backend.dto;

import DuelCode_backend.model.TopicSkill;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One row of GET /api/learning/topics — per-module skill snapshot. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicSkillDTO {

    private Long moduleId;
    private String moduleName;
    private Double skillScore;
    private Double accuracy;
    private Double testCaseAccuracy;
    private String currentLevel;
    private Integer questionsAttempted;
    private Integer questionsSolved;
    private Integer totalSubmissions;
    private Long compilationErrors;
    private Long runtimeErrors;
    private Double avgExecutionTime;
    private Double avgMemoryUsed;

    public static TopicSkillDTO from(TopicSkill t) {
        if (t == null) return null;
        return TopicSkillDTO.builder()
            .moduleId(t.getModule() == null ? null : t.getModule().getId())
            .moduleName(t.getModule() == null ? null : t.getModule().getName())
            .skillScore(t.getSkillScore())
            .accuracy(t.getAccuracy())
            .currentLevel(t.getCurrentLevel())
            .questionsAttempted(t.getQuestionsAttempted())
            .questionsSolved(t.getQuestionsSolved())
            .totalSubmissions(t.getTotalSubmissions())
            .compilationErrors(t.getCompilationErrors())
            .runtimeErrors(t.getRuntimeErrors())
            .avgExecutionTime(t.getAvgExecutionTime())
            .avgMemoryUsed(t.getAvgMemoryUsed())
            .build();
    }
}
