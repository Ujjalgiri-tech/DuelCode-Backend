package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.ExecutionStatus;
import DuelCode_Backend.model.Submission;
import DuelCode_Backend.Enum.Verdict;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Submission view. Never exposes hidden test cases, Judge0 API keys, or raw
 * compiler output that might reveal hidden test data. Only appropriate verdict
 * feedback is returned. sourceCode is returned to the owner/admin only.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionDTO {

    private Long id;
    private Long userId;
    private Long problemId;
    /** Alias for problemId matching the question-bank naming. */
    private Long questionId;
    private Long contestId;
    private String sourceCode;
    private String programmingLanguage;
    private Integer judge0LanguageId;
    private String judge0Token;
    private ExecutionStatus executionStatus;
    private Verdict verdict;
    /** Final verdict alias, e.g. Accepted/Wrong Answer... kept as enum name. */
    private Integer passedTestCases;
    private Integer totalTestCases;
    private Double executionTime; // seconds
    private Integer memoryUsed;   // kilobytes
    private LocalDateTime submittedAt;

    public static SubmissionDTO from(Submission s, boolean includeSourceCode) {
        if (s == null) {
            return null;
        }
        Long problemId = s.getProblem() == null ? null : s.getProblem().getId();
        return SubmissionDTO.builder()
            .id(s.getId())
            .userId(s.getUser() == null ? null : s.getUser().getId())
            .problemId(problemId)
            .questionId(problemId)
            .contestId(s.getContest() == null ? null : s.getContest().getId())
            .sourceCode(includeSourceCode ? s.getSourceCode() : null)
            .programmingLanguage(s.getProgrammingLanguage())
            .judge0LanguageId(s.getJudge0LanguageId())
            .judge0Token(s.getJudge0Token())
            .executionStatus(s.getExecutionStatus())
            .verdict(s.getVerdict())
            .passedTestCases(s.getPassedTestCases())
            .totalTestCases(s.getTotalTestCases())
            .executionTime(s.getExecutionTime())
            .memoryUsed(s.getMemoryUsed())
            .submittedAt(s.getSubmittedAt())
            .build();
    }

    public static SubmissionDTO from(Submission s) {
        return from(s, true);
    }
}
