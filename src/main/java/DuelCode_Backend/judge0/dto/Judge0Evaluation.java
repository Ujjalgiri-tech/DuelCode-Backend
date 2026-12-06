package DuelCode_Backend.judge0.dto;

import DuelCode_Backend.Enum.Verdict;

/**
 * Aggregated result of running a submission against all test cases.
 * Contains only appropriate feedback; never hidden test case data.
 */
public record Judge0Evaluation(
    Verdict verdict,
    Double executionTime,   // max observed seconds
    Integer memoryUsed,     // max observed kilobytes
    String judge0Token,     // last Judge0 token used
    String detail           // short non-sensitive note (e.g. compile error present)
) {
    public static Judge0Evaluation of(Verdict verdict, Double time, Integer mem, String token, String detail) {
        return new Judge0Evaluation(verdict, time, mem, token, detail);
    }
}
