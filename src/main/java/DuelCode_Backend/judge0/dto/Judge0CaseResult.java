package DuelCode_Backend.judge0.dto;

import DuelCode_Backend.Enum.Verdict;

/**
 * Per-test-case outcome. NEVER includes hidden test input or expected output.
 */
public record Judge0CaseResult(
    Long testCaseId,
    int testIndex,
    boolean sample,
    boolean passed,
    Verdict verdict,
    String actualOutput, // captured output; only surfaced internally / for sample cases
    Double time,
    Integer memory,
    String message
) {}
