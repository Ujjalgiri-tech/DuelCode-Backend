package DuelCode_backend.dto;

import DuelCode_backend.model.LearningAttempt;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** One row of GET /api/learning/history — a recorded learning attempt. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningAttemptDTO {

    private Long attemptId;
    private Long submissionId;
    private Long problemId;
    private String problemTitle;
    private String moduleName;
    private String difficulty;
    private String verdict;
    private Double accuracy;
    private Integer attempts;
    private Double executionTime;
    private Integer memoryUsed;
    private Integer passedTestCases;
    private Integer totalTestCases;
    private LocalDateTime createdAt;

    public static LearningAttemptDTO from(LearningAttempt a) {
        if (a == null) return null;
        var p = a.getProblem();
        var s = a.getSubmission();
        return LearningAttemptDTO.builder()
            .attemptId(a.getId())
            .submissionId(s == null ? null : s.getId())
            .problemId(p == null ? null : p.getId())
            .problemTitle(p == null ? null : p.getTitle())
            .moduleName(p == null || p.getModule() == null ? null : p.getModule().getName())
            .difficulty(p == null ? null : String.valueOf(p.getDifficulty()))
            .verdict(a.getVerdict() == null ? null : a.getVerdict().name())
            .accuracy(a.getAccuracy())
            .attempts(a.getAttempts())
            .executionTime(a.getExecutionTime())
            .memoryUsed(a.getMemoryUsed())
            .passedTestCases(s == null ? null : s.getPassedTestCases())
            .totalTestCases(s == null ? null : s.getTotalTestCases())
            .createdAt(a.getCreatedAt())
            .build();
    }
}
