package DuelCode_Backend.judge0.service;

import DuelCode_Backend.exception.CodeExecutionException;
import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0CaseResult;
import DuelCode_Backend.judge0.dto.Judge0Evaluation;
import DuelCode_Backend.judge0.dto.Judge0Status;
import DuelCode_Backend.judge0.dto.Judge0SubmissionRequest;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.Enum.EvaluationPolicy;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.Enum.Verdict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Judge0 evaluation service. Runs submitted code against test cases via Judge0
 * (never on this server), maps Judge0 execution status to verdicts, compares
 * program output to expected output with careful normalization, counts passed
 * and failed test cases, and aggregates execution time/memory. Hidden test
 * data is used only server-side and never returned. API keys stay backend-only.
 */
@Service
public class Judge0Service {

    private final Judge0Client client;
    private final Judge0Properties properties;

    @Autowired
    public Judge0Service(Judge0Client client, Judge0Properties properties) {
        this.client = client;
        this.properties = properties;
    }

    /**
     * Evaluate source code against test cases using a Judge0 numeric language id.
     *
     * @param sourceCode       user source
     * @param languageId       Judge0 numeric language id (resolved, not hardcoded)
     * @param testCases        all test cases (incl. hidden) for evaluation
     * @param timeLimitSeconds per-test CPU limit (problem limit or default)
     * @param memoryLimitKb    per-test memory limit in kilobytes
     */
    public Judge0Evaluation evaluate(String sourceCode,
                                     int languageId,
                                     List<TestCase> testCases,
                                     double timeLimitSeconds,
                                     int memoryLimitKb) {
        return evaluate(sourceCode, languageId, testCases, timeLimitSeconds, memoryLimitKb, properties.getEvaluationPolicy());
    }

    /** Backward-compatible overload resolving id from the canonical enum is intentionally NOT supported. */
    public Judge0Evaluation evaluate(String sourceCode,
                                     int languageId,
                                     List<TestCase> testCases,
                                     double timeLimitSeconds,
                                     int memoryLimitKb,
                                     EvaluationPolicy policy) {
        if (testCases == null || testCases.isEmpty()) {
            // No test cases to verify against -> cannot confirm correctness.
            return Judge0Evaluation.full(Verdict.INTERNAL_ERROR, null, null, null, "no test cases",
                0, 0, null, null, List.of());
        }

        int total = testCases.size();
        double maxTime = 0.0;
        int maxMemory = 0;
        String lastToken = null;
        String compileOutput = null;
        String firstStderr = null;
        List<Judge0CaseResult> caseResults = new ArrayList<>();

        // ---- Obtain per-test results (batch when appropriate, else sequential) ----
        List<Judge0SubmissionResponse> results = new ArrayList<>();
        List<TestCase> ordered = new ArrayList<>(testCases);

        if (policy == EvaluationPolicy.RUN_ALL_TESTS
                && properties.isBatchEnabled()
                && ordered.size() > 1
                && ordered.size() <= properties.getBatchMaxSize()) {
            try {
                results = runBatch(sourceCode, languageId, ordered, timeLimitSeconds, memoryLimitKb);
            } catch (Judge0Exception e) {
                // Provider doesn't support batch / transient error -> sequential fallback.
                results = new ArrayList<>();
            }
        }

        boolean sequential = results.isEmpty();
        if (sequential) {
            results = new ArrayList<>();
            for (TestCase tc : ordered) {
                String token = client.createSubmission(baseRequest(sourceCode, languageId, tc, timeLimitSeconds, memoryLimitKb));
                lastToken = token;
                Judge0SubmissionResponse result = pollForResult(token);
                results.add(result);
                if (policy == EvaluationPolicy.STOP_ON_FIRST_FAILURE
                        && isFailingCase(result, tc, memoryLimitKb)) {
                    break;
                }
                // Always short-circuit on compilation error; remaining cases cannot differ.
                if (mapRuntimeVerdict(result.getStatus()) == Verdict.COMPILATION_ERROR) break;
            }
        }

        // ---- Evaluate each result ----
        Verdict terminalFailure = null; // highest-ranked non-wrong-answer failure
        boolean sawWrongAnswer = false;
        int passed = 0;

        for (int i = 0; i < results.size(); i++) {
            Judge0SubmissionResponse result = results.get(i);
            TestCase tc = i < ordered.size() ? ordered.get(i) : null;
            if (lastToken == null) lastToken = result.getToken();

            if (result.getTime() != null) maxTime = Math.max(maxTime, result.getTime());
            if (result.getMemory() != null) maxMemory = Math.max(maxMemory, result.getMemory());
            if (result.getCompileOutput() != null && !result.getCompileOutput().isBlank() && compileOutput == null) {
                compileOutput = result.getCompileOutput();
            }
            if (result.getStderr() != null && !result.getStderr().isBlank() && firstStderr == null) {
                firstStderr = result.getStderr();
            }

            Verdict runtimeVerdict = mapRuntimeVerdict(result.getStatus());
            Verdict caseVerdict;
            boolean outputMatch = false;

            if (runtimeVerdict == Verdict.ACCEPTED || runtimeVerdict == Verdict.WRONG_ANSWER) {
                String expected = tc == null || tc.getExpectedOutput() == null ? "" : tc.getExpectedOutput();
                String actual = result.getStdout() == null ? "" : result.getStdout();
                outputMatch = outputsMatch(expected, actual);
                caseVerdict = outputMatch ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
            } else {
                caseVerdict = runtimeVerdict;
                // Memory-limit heuristic: Judge0 CE has no dedicated MLE status; a killed
                // process at/over the memory limit that did not time out is MLE.
                if ((caseVerdict == Verdict.RUNTIME_ERROR)
                        && result.getMemory() != null && result.getMemory() >= memoryLimitKb) {
                    caseVerdict = Verdict.MEMORY_LIMIT_EXCEEDED;
                }
            }

            boolean passedCase = caseVerdict == Verdict.ACCEPTED;
            if (passedCase) passed++;
            if (!passedCase) {
                if (caseVerdict == Verdict.WRONG_ANSWER) {
                    sawWrongAnswer = true;
                } else if (rank(caseVerdict) > rank(terminalFailure)) {
                    terminalFailure = caseVerdict;
                }
            }

            caseResults.add(new Judge0CaseResult(
                tc == null ? null : tc.getId(),
                i + 1,
                tc != null && tc.isSample(),
                passedCase,
                caseVerdict,
                result.getStdout(),
                result.getTime(),
                result.getMemory(),
                result.getStatus() == null ? null : result.getStatus().getDescription()));
        }

        // total remains full test-case count; passed counted only among executed.
        // In short-circuit mode not every case is executed; verdict reflects known failure.
        Verdict verdict;
        if (terminalFailure != null) {
            verdict = terminalFailure; // COMPILATION_ERROR / TLE / MLE / RUNTIME_ERROR / INTERNAL_ERROR
        } else if (sawWrongAnswer || passed < total) {
            verdict = Verdict.WRONG_ANSWER;
        } else {
            verdict = Verdict.ACCEPTED;
        }

        String detail = verdict == Verdict.ACCEPTED ? "accepted" : verdict.name().toLowerCase();
        return Judge0Evaluation.full(verdict, maxTime == 0.0 ? null : maxTime,
            maxMemory == 0 ? null : maxMemory, lastToken, detail,
            passed, total, compileOutput, firstStderr, caseResults);
    }

    private int rank(Verdict v) {
        if (v == null) return 0;
        return switch (v) {
            case COMPILATION_ERROR -> 5;
            case MEMORY_LIMIT_EXCEEDED -> 4;
            case TIME_LIMIT_EXCEEDED -> 3;
            case RUNTIME_ERROR -> 2;
            case INTERNAL_ERROR -> 1;
            default -> 0;
        };
    }

    private boolean isFailingCase(Judge0SubmissionResponse result, TestCase tc, int memoryLimitKb) {
        Verdict rv = mapRuntimeVerdict(result.getStatus());
        if (rv != Verdict.ACCEPTED && rv != Verdict.WRONG_ANSWER) return true;
        String expected = tc == null || tc.getExpectedOutput() == null ? "" : tc.getExpectedOutput();
        String actual = result.getStdout() == null ? "" : result.getStdout();
        return !outputsMatch(expected, actual);
    }

    private Judge0SubmissionRequest baseRequest(String sourceCode, int languageId, TestCase tc,
                                                double timeLimitSeconds, int memoryLimitKb) {
        return Judge0SubmissionRequest.builder()
            .sourceCode(sourceCode)
            .languageId(languageId)
            .stdin(tc.getInput() == null ? "" : tc.getInput())
            .cpuTimeLimit(timeLimitSeconds)
            .wallTimeLimit(timeLimitSeconds + 1.0)
            .memoryLimit(memoryLimitKb)
            .maxProcessesAndOrThreads(1)
            .enableNetwork(false)
            .build();
    }

    /** Batch create + poll all. Returns results aligned with input order. */
    private List<Judge0SubmissionResponse> runBatch(String sourceCode, int languageId, List<TestCase> ordered,
                                                    double timeLimitSeconds, int memoryLimitKb) {
        List<Judge0SubmissionRequest> requests = new ArrayList<>();
        for (TestCase tc : ordered) requests.add(baseRequest(sourceCode, languageId, tc, timeLimitSeconds, memoryLimitKb));
        List<String> tokens = client.createSubmissionsBatch(requests);
        if (tokens == null || tokens.size() != ordered.size()) {
            throw new Judge0Exception("Batch submission did not return expected tokens");
        }
        List<Judge0SubmissionResponse> out = new ArrayList<>();
        for (String token : tokens) out.add(pollForResult(token));
        return out;
    }

    /**
     * Run arbitrary code once against custom input (Run Code). Uses Judge0
     * sandbox with CPU/memory limits + no network. Never executes locally.
     */
    public Judge0SubmissionResponse executeOnce(String sourceCode, int languageId, String stdin,
                                                double timeLimitSeconds, int memoryLimitKb) {
        String token = client.createSubmission(Judge0SubmissionRequest.builder()
            .sourceCode(sourceCode)
            .languageId(languageId)
            .stdin(stdin == null ? "" : stdin)
            .cpuTimeLimit(timeLimitSeconds)
            .wallTimeLimit(timeLimitSeconds + 1.0)
            .memoryLimit(memoryLimitKb)
            .maxProcessesAndOrThreads(1)
            .enableNetwork(false)
            .build());
        Judge0SubmissionResponse result = pollForResult(token);
        if (result.getToken() == null || result.getToken().isBlank()) result.setToken(token);
        return result;
    }

    /** Polls Judge0 until the submission reaches a terminal status. Bounded + backoff. */
    public Judge0SubmissionResponse pollForResult(String token) {
        int attempts = 0;
        long baseSleep = Math.max(1, properties.getPollIntervalMs());
        long maxSleep = Math.max(baseSleep, properties.getMaxPollIntervalMs());
        while (attempts < properties.getMaxPollAttempts()) {
            Judge0SubmissionResponse result = client.getSubmission(token);
            Judge0Status status = result.getStatus();
            if (status == null || status.isTerminal()) {
                return result;
            }
            attempts++;
            // bounded exponential backoff
            long sleepMs = Math.min(maxSleep, baseSleep * (1L << Math.min(attempts, 16)));
            sleep(sleepMs);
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

    /**
     * Output comparison: unify CRLF/CR -> LF, strip trailing whitespace per
     * line, drop trailing blank lines. Does NOT remove leading blank lines or
     * leading spaces (meaningful output). Unicode-safe.
     */
    public boolean outputsMatch(String expected, String actual) {
        return normalize(expected).equals(normalize(actual));
    }

    public String normalize(String s) {
        if (s == null) return "";
        String unified = s.replace("\r\n", "\n").replace('\r', '\n');
        String[] rawLines = unified.split("\n", -1);
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (String line : rawLines) {
            lines.add(stripTrailing(line));
        }
        // drop trailing blank lines only (leading content preserved)
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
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
