package DuelCode_Backend.judge0.service;

import DuelCode_Backend.exception.CodeExecutionException;
import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0Evaluation;
import DuelCode_Backend.judge0.dto.Judge0Status;
import DuelCode_Backend.judge0.dto.Judge0SubmissionRequest;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.Enum.Verdict;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Judge0 evaluation service. Runs submitted code against a problem's test cases
 * (sample + hidden) via Judge0, maps Judge0 execution status to our verdict,
 * and compares program output to expected output. Submitted code is NEVER
 * executed inside this application; hidden test data is never returned.
 */
@Service
public class Judge0Service {

    private final Judge0Client client;
    private final Judge0Properties properties;

    public Judge0Service(Judge0Client client, Judge0Properties properties) {
        this.client = client;
        this.properties = properties;
    }

    /**
     * @param sourceCode       user source
     * @param language         validated language
     * @param testCases        all test cases (incl. hidden) for evaluation
     * @param timeLimitSeconds per-test CPU limit (problem limit or default)
     * @param memoryLimitKb    per-test memory limit in kilobytes
     */
    public Judge0Evaluation evaluate(String sourceCode,
                                     ProgrammingLanguage language,
                                     List<TestCase> testCases,
                                     double timeLimitSeconds,
                                     int memoryLimitKb) {
        if (testCases == null || testCases.isEmpty()) {
            // No test cases to verify against -> cannot confirm correctness.
            return Judge0Evaluation.of(Verdict.INTERNAL_ERROR, null, null, null, "no test cases");
        }

        double maxTime = 0.0;
        int maxMemory = 0;
        String lastToken = null;
        boolean sawWrongAnswer = false;

        for (TestCase testCase : testCases) {
            String token = client.createSubmission(Judge0SubmissionRequest.builder()
                .sourceCode(sourceCode)
                .languageId(language.getJudge0Id())
                .stdin(testCase.getInput() == null ? "" : testCase.getInput())
                // We compare output ourselves; don't send expected_output.
                .cpuTimeLimit(timeLimitSeconds)
                .wallTimeLimit(timeLimitSeconds + 1.0)
                .memoryLimit(memoryLimitKb)
                .maxProcessesAndOrThreads(1)
                .enableNetwork(false)
                .build());
            lastToken = token;

            Judge0SubmissionResponse result = pollForResult(token);

            if (result.getTime() != null) {
                maxTime = Math.max(maxTime, result.getTime());
            }
            if (result.getMemory() != null) {
                maxMemory = Math.max(maxMemory, result.getMemory());
            }

            Verdict caseVerdict = mapRuntimeVerdict(result.getStatus());
            switch (caseVerdict) {
                case COMPILATION_ERROR ->
                    // Code doesn't compile; no need to run remaining cases.
                    { return Judge0Evaluation.of(Verdict.COMPILATION_ERROR, maxTime, maxMemory, lastToken, "compilation error"); }
                case TIME_LIMIT_EXCEEDED ->
                    { return Judge0Evaluation.of(Verdict.TIME_LIMIT_EXCEEDED, maxTime, maxMemory, lastToken, "time limit exceeded"); }
                case RUNTIME_ERROR ->
                    { return Judge0Evaluation.of(Verdict.RUNTIME_ERROR, maxTime, maxMemory, lastToken, "runtime error"); }
                case INTERNAL_ERROR ->
                    { return Judge0Evaluation.of(Verdict.INTERNAL_ERROR, maxTime, maxMemory, lastToken, "internal error"); }
                default -> { /* ran successfully; check output */ }
            }

            String expected = testCase.getExpectedOutput() == null ? "" : testCase.getExpectedOutput();
            String actual = result.getStdout() == null ? "" : result.getStdout();
            if (!outputsMatch(expected, actual)) {
                sawWrongAnswer = true;
            }
        }

        Verdict verdict = sawWrongAnswer ? Verdict.WRONG_ANSWER : Verdict.ACCEPTED;
        return Judge0Evaluation.of(verdict, maxTime, maxMemory, lastToken, sawWrongAnswer ? "wrong answer" : "accepted");
    }

    /** Polls Judge0 until the submission reaches a terminal status. */
    public Judge0SubmissionResponse pollForResult(String token) {
        int attempts = 0;
        while (attempts < properties.getMaxPollAttempts()) {
            Judge0SubmissionResponse result = client.getSubmission(token);
            Judge0Status status = result.getStatus();
            if (status == null || status.isTerminal()) {
                return result;
            }
            attempts++;
            sleep(properties.getPollIntervalMs());
        }
        throw new CodeExecutionException("Judge0 polling timed out for token " + token);
    }

    /** Maps Judge0 execution status id -> our verdict for runtime outcomes. */
    public Verdict mapRuntimeVerdict(Judge0Status status) {
        if (status == null || status.getId() == null) {
            return Verdict.INTERNAL_ERROR;
        }
        int id = status.getId();
        return switch (id) {
            case Judge0Status.ACCEPTED -> Verdict.ACCEPTED; // ran OK; output checked separately
            case Judge0Status.WRONG_ANSWER -> Verdict.WRONG_ANSWER;
            case Judge0Status.TIME_LIMIT_EXCEEDED -> Verdict.TIME_LIMIT_EXCEEDED;
            case Judge0Status.COMPILATION_ERROR -> Verdict.COMPILATION_ERROR;
            case Judge0Status.INTERNAL_ERROR, Judge0Status.EXEC_FORMAT_ERROR -> Verdict.INTERNAL_ERROR;
            case Judge0Status.RUNTIME_ERROR_SIGSEGV,
                 Judge0Status.RUNTIME_ERROR_SIGXFSZ,
                 Judge0Status.RUNTIME_ERROR_SIGFPE,
                 Judge0Status.RUNTIME_ERROR_SIGABRT,
                 Judge0Status.RUNTIME_ERROR_NZEC,
                 Judge0Status.RUNTIME_ERROR_OTHER -> Verdict.RUNTIME_ERROR;
            default -> Verdict.INTERNAL_ERROR;
        };
    }

    /** Output comparison ignoring trailing whitespace per line + blank lines + CRLF. */
    public boolean outputsMatch(String expected, String actual) {
        return normalize(expected).equals(normalize(actual));
    }

    private String normalize(String s) {
        if (s == null) return "";
        String unified = s.replace("\r\n", "\n").replace('\r', '\n');
        String[] rawLines = unified.split("\n", -1);
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (String line : rawLines) {
            lines.add(stripTrailing(line));
        }
        // drop trailing blank lines
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        // drop leading blank lines (not leading spaces on content)
        while (!lines.isEmpty() && lines.get(0).isEmpty()) {
            lines.remove(0);
        }
        return String.join("\n", lines);
    }

    private String stripTrailing(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\t')) {
            end--;
        }
        return s.substring(0, end);
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Judge0Exception("Polling interrupted", e);
        }
    }
}
