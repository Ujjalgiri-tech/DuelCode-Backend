package DuelCode_backend.dto;

import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.Verdict;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/** Result of judging a submission against the problem's database test cases. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeSubmitResponse {

    private Long submissionId;
    private Long problemId;
    private Long questionId;
    private String language;
    private String compiler;
    private Verdict verdict;
    /** Percentage of passed test cases (0..100, rounded to 2 decimals). */
    private Double score;
    private Integer passedTestCases;
    private Integer totalTestCases;
    private Double executionTime;
    /** Peak memory in kilobytes. */
    private Integer memoryUsed;
    private ExecutionStatus executionStatus;
    private String compilationOutput;
    private String stderr;
    private String message;
    private LocalDateTime submittedAt;
    private List<TestCaseResult> testCaseResults;
}
