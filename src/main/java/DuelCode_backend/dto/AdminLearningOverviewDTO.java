package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * GET /api/learning/admin/overview (admin only) — platform-wide adaptive
 * learning health: profile/level distribution, error totals incl. Judge0
 * INTERNAL_ERROR failures, and weakest topics across all learners.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLearningOverviewDTO {

    private long usersWithProfile;
    private long assessmentsCompleted;
    private long totalRecommendations;
    private long pendingRecommendations;
    private double averageSkillScore;
    /** LearningLevel name -> user count. */
    private Map<String, Long> levelDistribution;
    private long compilationErrors;
    private long runtimeErrors;
    private long judge0InternalErrors;
    private long totalSubmissions;
    private long acceptedSubmissions;
    private List<TopicSkillDTO> weakestTopicsOverall;
    private List<ProblemPerformance> weakestProblems;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProblemPerformance {
        private Long problemId;
        private String title;
        private String moduleName;
        private String difficulty;
        private long submissions;
        private long accepted;
        private double acceptanceRate;
    }
}
