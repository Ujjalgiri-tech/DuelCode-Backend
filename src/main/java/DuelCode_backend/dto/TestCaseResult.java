package DuelCode_backend.dto;

import DuelCode_backend.Enum.Verdict;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One test-case result. Hidden tests return only index, passed and verdict;
 * input, expectedOutput, actualOutput, stderr and message stay null for them.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCaseResult {

    private Integer index;
    private Boolean hidden;
    private Boolean sample;
    private Boolean passed;
    private Verdict verdict;
    /** Visible (sample) tests only. */
    private String input;
    private String expectedOutput;
    private String actualOutput;
    private String stderr;
    private String message;
    private Double executionTime;
    private Integer memoryUsed;
    private Integer exitCode;
}
