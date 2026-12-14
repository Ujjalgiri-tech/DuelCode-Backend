package DuelCode_backend.dto;

import DuelCode_backend.Enum.LearningLevel;
import DuelCode_backend.model.UserSkillProfile;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** GET /api/learning/profile — the user's persisted skill snapshot. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningProfileDTO {

    private Long userId;
    private LearningLevel overallLevel;
    private Double overallAccuracy;
    private Double testCaseAccuracy;
    private Double overallSkillScore;
    private Boolean assessmentCompleted;
    private Integer totalSubmissions;
    private Integer completedSubmissions;
    private Integer acceptedSubmissions;
    private Integer problemsSolved;
    private Long compilationErrors;
    private Long runtimeErrors;
    private Double avgExecutionTime;
    private Double avgMemoryUsed;
    private LocalDateTime updatedAt;

    public static LearningProfileDTO from(UserSkillProfile p) {
        if (p == null) return null;
        return LearningProfileDTO.builder()
            .userId(p.getUser() == null ? null : p.getUser().getId())
            .overallLevel(p.getOverallLevel())
            .overallAccuracy(p.getOverallAccuracy())
            .testCaseAccuracy(p.getTestCaseAccuracy())
            .overallSkillScore(p.getOverallSkillScore())
            .assessmentCompleted(p.getAssessmentCompleted())
            .totalSubmissions(p.getTotalSubmissions())
            .completedSubmissions(p.getCompletedSubmissions())
            .acceptedSubmissions(p.getAcceptedSubmissions())
            .problemsSolved(p.getProblemsSolved())
            .compilationErrors(p.getCompilationErrors())
            .runtimeErrors(p.getRuntimeErrors())
            .avgExecutionTime(p.getAvgExecutionTime())
            .avgMemoryUsed(p.getAvgMemoryUsed())
            .updatedAt(p.getUpdatedAt())
            .build();
    }
}
