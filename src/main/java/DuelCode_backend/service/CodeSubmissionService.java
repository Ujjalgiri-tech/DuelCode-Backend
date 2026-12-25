package DuelCode_backend.service;

import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.ProgrammingLanguage;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.dto.CodeSubmitRequest;
import DuelCode_backend.dto.CodeSubmitResponse;
import DuelCode_backend.dto.SubmissionDTO;
import DuelCode_backend.dto.TestCaseResult;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.OnlineCompilerException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.SubmissionResult;
import DuelCode_backend.model.TestCase;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.SubmissionResultRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * "Submit Code" service. Loads the problem's test cases from the database
 * (sample + hidden) and judges the code with OnlineCompiler.io /api/run-tests/.
 * Hidden test inputs/expected outputs never leave this service. The result is
 * persisted in the existing submissions / submission_results tables.
 */
@Service
public class CodeSubmissionService {

    private static final Logger log = LoggerFactory.getLogger(CodeSubmissionService.class);

    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final SubmissionRepository submissionRepository;
    private final SubmissionResultRepository submissionResultRepository;
    private final UserRepository userRepository;
    private final OnlineCompilerService onlineCompilerService;
    private final CodeExecutionService executionService;
    private final OnlineCompilerProperties props;
    private final AdaptiveLearningService adaptiveLearningService;
    private final LevelService levelService;

    public CodeSubmissionService(ProblemRepository problemRepository,
                                 TestCaseRepository testCaseRepository,
                                 SubmissionRepository submissionRepository,
                                 SubmissionResultRepository submissionResultRepository,
                                 UserRepository userRepository,
                                 OnlineCompilerService onlineCompilerService,
                                 CodeExecutionService executionService,
                                 OnlineCompilerProperties props,
                                 AdaptiveLearningService adaptiveLearningService,
                                 LevelService levelService) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.submissionResultRepository = submissionResultRepository;
        this.userRepository = userRepository;
        this.onlineCompilerService = onlineCompilerService;
        this.executionService = executionService;
        this.props = props;
        this.adaptiveLearningService = adaptiveLearningService;
        this.levelService = levelService;
    }

    public CodeSubmitResponse submit(String userEmail, CodeSubmitRequest request) {
        if (request == null) throw new InvalidRequestException("Request body is required.");
        if (request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("Source code cannot be empty.");
        }
        executionService.validateSourceSize(request.getSourceCode());

        if (request.getProblemId() == null) {
            throw new InvalidRequestException("problemId is required.");
        }
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        Problem problem = problemRepository.findById(request.getProblemId())
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + request.getProblemId()));
        if (!Boolean.TRUE.equals(problem.getActive())) {
            throw new InvalidRequestException("Problem is not active: " + request.getProblemId());
        }

        ProgrammingLanguage language = executionService.resolveLanguage(request.getLanguage());
        validateLanguageSupported(problem, language);
        String compiler = props.compilerFor(language);
        if (compiler == null) {
            throw new InvalidRequestException("Unsupported programming language.");
        }
        if (!props.hasApiKey()) {
            throw OnlineCompilerException.missingKey();
        }

        List<TestCase> testCases = testCaseRepository.findByProblemIdOrderByIdAsc(problem.getId());
        if (testCases == null || testCases.isEmpty()) {
            throw new InvalidRequestException("No test cases are configured for this problem.");
        }

        double timeLimit = executionService.clampTime(
            problem.getTimeLimit() != null ? problem.getTimeLimit().doubleValue() : null);
        int memoryMb = executionService.clampMemory(
            problem.getMemoryLimit() != null ? problem.getMemoryLimit() : null);

        // Create the submission record first so provider failures are recorded.
        Submission submission = submissionRepository.save(Submission.builder()
            .user(user)
            .problem(problem)
            .sourceCode(request.getSourceCode())
            .programmingLanguage(language.canonicalName())
            .executionStatus(ExecutionStatus.PENDING)
            .verdict(Verdict.PENDING)
            .passedTestCases(0)
            .totalTestCases(testCases.size())
            .submittedAt(LocalDateTime.now())
            .build());

        try {
            JudgeOutcome outcome = judge(compiler, request.getSourceCode(), testCases, timeLimit, memoryMb);

            submission.setVerdict(outcome.verdict);
            submission.setExecutionStatus(ExecutionStatus.COMPLETED);
            submission.setPassedTestCases(outcome.passed);
            submission.setTotalTestCases(outcome.total);
            submission.setExecutionTime(outcome.executionTime);
            submission.setMemoryUsed(outcome.memoryUsed);
            submission.setCompilationOutput(outcome.compilationOutput);
            submission.setStderr(outcome.stderr);
            submission = submissionRepository.save(submission);

            persistCaseResults(submission, outcome.results);

            try {
                adaptiveLearningService.recordSubmission(submission);
            } catch (Exception e) {
                log.warn("Adaptive learning update failed for submission {}: {}", submission.getId(), e.getMessage());
            }
            try {
                levelService.evaluateSubmission(submission);
            } catch (Exception e) {
                log.warn("Level progression update failed for submission {}: {}", submission.getId(), e.getMessage());
            }

            // Hidden test-case data is private evaluation information. Only public
            // sample test results are returned; hidden cases and aggregate counts
            // are never exposed to the client. Internal counts/score remain in DB.
            List<TestCaseResult> visibleResults = outcome.results == null ? List.of()
                : outcome.results.stream()
                    .filter(r -> !Boolean.TRUE.equals(r.getHidden()))
                    .map(r -> TestCaseResult.builder()
                        .index(r.getIndex())
                        .hidden(false)
                        .sample(true)
                        .passed(r.getPassed())
                        .verdict(r.getVerdict())
                        .input(r.getInput())
                        .expectedOutput(r.getExpectedOutput())
                        .actualOutput(r.getActualOutput())
                        .stderr(r.getStderr())
                        .message(r.getMessage())
                        .executionTime(r.getExecutionTime())
                        .memoryUsed(r.getMemoryUsed())
                        .exitCode(r.getExitCode())
                        .build())
                    .toList();
            String safeCompilationOutput = outcome.verdict == Verdict.COMPILATION_ERROR
                ? outcome.compilationOutput : null;

            return CodeSubmitResponse.builder()
                .submissionId(submission.getId())
                .problemId(problem.getId())
                .questionId(problem.getId())
                .language(language.canonicalName())
                .compiler(compiler)
                .verdict(outcome.verdict)
                .score(null)
                .passedTestCases(null)
                .totalTestCases(null)
                .executionTime(outcome.executionTime)
                .memoryUsed(outcome.memoryUsed)
                .executionStatus(ExecutionStatus.COMPLETED)
                .compilationOutput(safeCompilationOutput)
                .stderr(outcome.stderr)
                .message(safeVerdictMessage(outcome.verdict))
                .submittedAt(submission.getSubmittedAt())
                .testCaseResults(visibleResults)
                .build();
        } catch (OnlineCompilerException e) {
            try {
                submission.setVerdict(Verdict.INTERNAL_ERROR);
                submission.setExecutionStatus(ExecutionStatus.FAILED);
                submissionRepository.save(submission);
            } catch (Exception ignored) {
                // Never mask the original provider error.
            }
            throw e;
        }
    }

    public Page<SubmissionDTO> getProblemSubmissions(String userEmail, Long problemId, Pageable pageable) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        return submissionRepository.findByUserIdAndProblemId(user.getId(), problemId, pageable)
            .map(s -> SubmissionDTO.from(s, true));
    }

    // ------------------------------------------------------------ judging

    record JudgeOutcome(Verdict verdict, int passed, int total, double score,
                        Double executionTime, Integer memoryUsed, String compilationOutput,
                        String stderr, String message, List<TestCaseResult> results) {}

    JudgeOutcome judge(String compiler, String code, List<TestCase> testCases,
                       double timeLimit, int memoryMb) {
        int total = testCases.size();
        int chunkSize = Math.max(1, props.getMaxTestsPerRequest());
        List<TestCaseResult> results = new ArrayList<>();
        List<Verdict> chunkVerdicts = new ArrayList<>();
        double maxTime = 0.0;
        int maxMemory = 0;
        String compileOutput = null;
        String firstStderr = "";
        String summary = null;

        for (int start = 0; start < total; start += chunkSize) {
            int end = Math.min(total, start + chunkSize);
            List<TestCase> chunk = testCases.subList(start, end);
            List<OnlineCompilerService.ProviderTest> payload = new ArrayList<>();
            for (TestCase tc : chunk) {
                boolean hidden = !tc.isSample();
                payload.add(new OnlineCompilerService.ProviderTest(
                    tc.getInput() == null ? "" : tc.getInput(),
                    tc.getExpectedOutput() == null ? "" : tc.getExpectedOutput(),
                    hidden));
            }

            JsonNode response = onlineCompilerService.runTests(compiler, code, payload, timeLimit, memoryMb);
            if (response == null || !response.isObject()) {
                throw OnlineCompilerException.internal();
            }

            Verdict chunkVerdict = mapProviderVerdict(CodeExecutionService.text(response, "verdict"));
            chunkVerdicts.add(chunkVerdict);

            if (compileOutput == null && response.hasNonNull("compile_error")) {
                String ce = response.get("compile_error").asText();
                if (ce != null && !ce.isBlank()) compileOutput = ce;
            }
            if (summary == null && response.hasNonNull("summary")) {
                summary = response.get("summary").asText();
            }

            JsonNode testsNode = response.get("tests");
            int returned = testsNode != null && testsNode.isArray() ? testsNode.size() : 0;
            if (returned != chunk.size()) {
                log.warn("OnlineCompiler returned {} test results for {} tests", returned, chunk.size());
                throw OnlineCompilerException.internal();
            }

            for (int i = 0; i < chunk.size(); i++) {
                TestCase tc = chunk.get(i);
                JsonNode tr = testsNode.get(i);
                boolean hidden = !tc.isSample();
                Verdict verdict = mapTestVerdict(CodeExecutionService.text(tr, "verdict"), chunkVerdict);
                boolean passed = verdict == Verdict.ACCEPTED;

                if (!hidden) {
                    JsonNode timeNode = tr.get("time");
                    JsonNode memNode = tr.get("memory");
                    double t = CodeExecutionService.parseDouble(timeNode, 0.0);
                    int m = (int) Math.round(CodeExecutionService.parseDouble(memNode, 0.0));
                    if (t > maxTime) maxTime = t;
                    if (m > maxMemory) maxMemory = m;
                    String err = CodeExecutionService.text(tr, "error");
                    if (firstStderr.isEmpty() && !err.isBlank()) firstStderr = err;
                    String out = CodeExecutionService.text(tr, "output");

                    results.add(TestCaseResult.builder()
                        .index(start + i + 1)
                        .hidden(false)
                        .sample(true)
                        .passed(passed)
                        .verdict(verdict)
                        .input(tc.getInput())
                        .expectedOutput(tc.getExpectedOutput())
                        .actualOutput(verdict == Verdict.COMPILATION_ERROR ? null : out)
                        .stderr(err.isBlank() ? null : err)
                        .message(passed ? "Passed" : safeCaseMessage(verdict))
                        .executionTime(timeNode == null ? null : t)
                        .memoryUsed(memNode == null ? null : m)
                        .exitCode(tr.hasNonNull("exit_code") ? tr.get("exit_code").asInt() : null)
                        .build());
                } else {
                    // Hidden test: never return input, expected output or actual output.
                    results.add(TestCaseResult.builder()
                        .index(start + i + 1)
                        .hidden(true)
                        .sample(false)
                        .passed(passed)
                        .verdict(verdict)
                        .message(passed ? "Passed" : safeCaseMessage(verdict))
                        .build());
                }
            }
        }

        // Overall verdict: provider semantics = first chunk that is not accepted.
        Verdict overall = Verdict.ACCEPTED;
        for (Verdict v : chunkVerdicts) {
            if (v != Verdict.ACCEPTED) {
                overall = v;
                break;
            }
        }
        // Compilation errors must never be reported as wrong answer.
        if (chunkVerdicts.contains(Verdict.COMPILATION_ERROR)) {
            overall = Verdict.COMPILATION_ERROR;
        }

        int passedCount = (int) results.stream().filter(r -> Boolean.TRUE.equals(r.getPassed())).count();
        double score = total > 0 ? Math.round((passedCount * 10000.0) / total) / 100.0 : 0.0;
        String message = summary != null && !summary.isBlank()
            ? summary
            : passedCount + " of " + total + " test cases passed.";
        if (overall == Verdict.COMPILATION_ERROR && compileOutput == null) {
            message = "Compilation failed. No compiler output was returned for the hidden tests.";
        }

        return new JudgeOutcome(
            overall, passedCount, total, score,
            maxTime > 0 ? round3(maxTime) : null,
            maxMemory > 0 ? maxMemory : null,
            compileOutput,
            firstStderr.isBlank() ? null : firstStderr,
            message,
            results);
    }

    private void persistCaseResults(Submission submission, List<TestCaseResult> results) {
        try {
            submissionResultRepository.deleteBySubmissionId(submission.getId());
        } catch (Exception ignored) {
            // New submission normally has no prior rows.
        }
        List<SubmissionResult> rows = new ArrayList<>();
        for (TestCaseResult r : results) {
            rows.add(SubmissionResult.builder()
                .submission(submission)
                .testCaseId(null)
                .testIndex(r.getIndex() == null ? 0 : r.getIndex())
                .sample(Boolean.TRUE.equals(r.getSample()))
                .passed(Boolean.TRUE.equals(r.getPassed()))
                .verdict(r.getVerdict())
                .actualOutput(r.getHidden() ? null : r.getActualOutput())
                .executionTime(r.getExecutionTime())
                .memoryUsed(r.getMemoryUsed())
                .message(r.getMessage())
                .build());
        }
        submissionResultRepository.saveAll(rows);
    }

    private Verdict mapProviderVerdict(String raw) {
        if (raw == null) return Verdict.INTERNAL_ERROR;
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "accepted" -> Verdict.ACCEPTED;
            case "wrong_answer" -> Verdict.WRONG_ANSWER;
            case "compilation_error" -> Verdict.COMPILATION_ERROR;
            case "runtime_error" -> Verdict.RUNTIME_ERROR;
            case "time_limit_exceeded" -> Verdict.TIME_LIMIT_EXCEEDED;
            case "memory_limit_exceeded" -> Verdict.MEMORY_LIMIT_EXCEEDED;
            case "output_limit_exceeded" -> Verdict.RUNTIME_ERROR;
            case "internal_error", "incomplete", "skipped" -> Verdict.INTERNAL_ERROR;
            default -> Verdict.INTERNAL_ERROR;
        };
    }

    private Verdict mapTestVerdict(String raw, Verdict chunkOverall) {
        if (raw != null && raw.trim().equalsIgnoreCase("skipped")) {
            // Tests skipped because compilation failed / cut-off: reflect the chunk outcome.
            return chunkOverall == Verdict.INTERNAL_ERROR ? Verdict.INTERNAL_ERROR : chunkOverall;
        }
        return mapProviderVerdict(raw);
    }

    /** Safe, user-facing verdict summary. Never includes hidden test-case details. */
    private String safeVerdictMessage(Verdict verdict) {
        return switch (verdict) {
            case ACCEPTED -> "Your solution passed the evaluation.";
            case WRONG_ANSWER -> "Your solution did not produce the expected result for all evaluation checks.";
            case COMPILATION_ERROR -> "Your solution could not be compiled. Check the compiler output and fix the errors.";
            case RUNTIME_ERROR -> "Your solution stopped with a runtime error during evaluation.";
            case TIME_LIMIT_EXCEEDED -> "Your solution exceeded the time limit during evaluation.";
            case MEMORY_LIMIT_EXCEEDED -> "Your solution exceeded the memory limit during evaluation.";
            default -> "The evaluation could not be completed. Please try again.";
        };
    }

    private String safeCaseMessage(Verdict verdict) {
        return switch (verdict) {
            case WRONG_ANSWER -> "Output did not match the expected output.";
            case COMPILATION_ERROR -> "Compilation failed.";
            case RUNTIME_ERROR -> "The program stopped with a runtime error.";
            case TIME_LIMIT_EXCEEDED -> "Execution exceeded the time limit.";
            case MEMORY_LIMIT_EXCEEDED -> "Execution exceeded the memory limit.";
            case INTERNAL_ERROR -> "The execution service could not complete this test.";
            default -> "Test not passed.";
        };
    }

    private void validateLanguageSupported(Problem problem, ProgrammingLanguage language) {
        String supported = problem.getSupportedLanguages();
        if (supported == null || supported.isBlank()) return;
        boolean ok = Arrays.stream(supported.split(","))
            .map(String::trim).filter(s -> !s.isEmpty())
            .anyMatch(s -> s.equalsIgnoreCase(language.canonicalName())
                || s.equalsIgnoreCase(language.getDisplayName())
                || ProgrammingLanguage.fromName(s).map(l -> l == language).orElse(false));
        if (!ok) {
            throw new InvalidRequestException("Language " + language.canonicalName()
                + " is not supported for this problem.");
        }
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
