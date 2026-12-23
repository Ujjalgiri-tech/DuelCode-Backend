package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Overall coding performance metrics. Rates are percentages 0..100.
 * Denominators are documented on each field.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodingPerformanceDTO {

    /** Distinct problems with at least one official (judged) submission. */
    private Integer totalProblemsAttempted;
    /** Distinct problems with at least one ACCEPTED submission. */
    private Integer uniqueProblemsSolved;
    /** Accepted official submissions / all official submissions (terminal, non-internal) * 100. */
    private Double acceptanceRate;
    /** Accepted problems / distinct problems among the recent deduplicated problem attempts * 100. */
    private Double recentAccuracy;
    /** All official submissions with a terminal verdict (newest first history included). */
    private Integer totalOfficialSubmissions;
    private Integer acceptedSubmissions;
    /** Official submissions per verdict (ACCEPTED, WRONG_ANSWER, ...). */
    private java.util.Map<String, Integer> verdictCounts;
    /** Active coding seconds summed over this user's coding sessions. */
    private Long totalCodingTimeSeconds;
    /** Average active seconds per started coding session, or null. */
    private Double avgActiveSolvingTimeSeconds;
    /** Sum of run attempts recorded in coding sessions (not official submissions). */
    private Integer totalRunAttempts;
    /** Average execution time (seconds) of accepted submissions, or null. */
    private Double avgExecutionTimeSeconds;
    /** Average peak memory (KB) of accepted submissions, or null. */
    private Double avgMemoryUsedKb;
    private Integer activeDays;
    private Integer currentStreakDays;
    private Integer sessionsTracked;
    private List<DifficultyStat> difficultyStats;
    private List<LanguageStat> languageStats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DifficultyStat {
        private String difficulty;
        private Integer attemptedProblems;
        private Integer solvedProblems;
        private Integer submissions;
        private Integer accepted;
        /** Accepted submissions / submissions * 100. */
        private Double acceptanceRate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LanguageStat {
        private String language;
        private Integer submissions;
        private Integer accepted;
        private Double acceptanceRate;
        private Double avgExecutionTimeSeconds;
        private Double avgMemoryUsedKb;
    }
}
