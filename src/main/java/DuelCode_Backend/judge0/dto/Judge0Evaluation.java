package DuelCode_Backend.judge0.dto;

import DuelCode_Backend.Enum.Verdict;

import java.util.List;

/**
 * Aggregated result of running a submission against all test cases.
 * Contains only appropriate feedback; never hidden test case data.
 */
public record Judge0Evaluation(
    Verdict verdict,
    Double executionTime,   // max observed seconds
    Integer memoryUsed,     // max observed kilobytes
    String judge0Token,     // last Judge0 token used
    String detail,          // short non-sensitive note
    int passedTests,        // number of test cases passed
    int totalTests,         // total number of test cases
    String compileOutput,   // compiler output if any (not hidden test data)
    String stderr,          // captured stderr (not hidden test data)
    List<Judge0CaseResult> caseResults
) {
    public static Judge0Evaluation of(Verdict verdict, Double time, Integer mem, String token, String detail) {
        return new Judge0Evaluation(verdict, time, mem, token, detail, 0, 0, null, null, List.of());
    }

    public static Judge0Evaluation full(Verdict verdict, Double time, Integer mem, String token, String detail,
                                        int passedTests, int totalTests, String compileOutput, String stderr,
                                        List<Judge0CaseResult> caseResults) {
        return new Judge0Evaluation(verdict, time, mem, token, detail, passedTests, totalTests,
            compileOutput, stderr, caseResults == null ? List.of() : caseResults);
    }
}
