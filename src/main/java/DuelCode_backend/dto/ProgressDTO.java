package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * GET /api/learning/progress — full analytics for My Progress / Dashboard.
 * Every number is computed from the user's real submissions; empty history
 * yields zeros and empty lists (frontend renders empty states).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressDTO {

    private LearningProfileDTO profile;
    private List<TopicSkillDTO> topics;
    private List<TopicSkillDTO> weakestTopics;
    private List<TopicSkillDTO> strongestTopics;
    private List<DifficultyStat> difficultyStats;
    private int currentStreakDays;
    private int activeDays;
    private long compilationErrors;
    private long runtimeErrors;
    private long wrongAnswers;
    private long timeLimitExceeded;
    private long memoryLimitExceeded;
    /** Optimization: mean executionTime/timeLimit over accepted submissions (0..1+). */
    private Double avgTimeRatioAccepted;
    /** Per-day timeline (ascending) for progress/optimization charts. */
    private List<TimelinePoint> timeline;
    private List<RecentSubmission> recentSubmissions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DifficultyStat {
        private String difficulty;
        private long totalSubmissions;
        private long completedSubmissions;
        private long acceptedSubmissions;
        private long distinctSolved;
        private double accuracy;        // accepted / completed, 0..1
        private double testCaseAccuracy; // passed / total tests, 0..1
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimelinePoint {
        private String date; // ISO yyyy-MM-dd
        private long submissions;
        private long accepted;
        private long solved; // distinct problems first accepted that day (approx: accepted subs)
        private double accuracy;
        private Double avgExecutionTime;
        private Double avgTimeRatio;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentSubmission {
        private Long submissionId;
        private Long problemId;
        private String problemTitle;
        private String moduleName;
        private String difficulty;
        private String verdict;
        private String programmingLanguage;
        private Integer passedTestCases;
        private Integer totalTestCases;
        private Double executionTime;
        private Integer memoryUsed;
        private String submittedAt;
    }
}
