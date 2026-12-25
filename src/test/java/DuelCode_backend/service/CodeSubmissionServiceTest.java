package DuelCode_backend.service;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.dto.CodeSubmitRequest;
import DuelCode_backend.dto.CodeSubmitResponse;
import DuelCode_backend.exception.OnlineCompilerException;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CodeSubmissionServiceTest {

    private ProblemRepository problemRepository;
    private TestCaseRepository testCaseRepository;
    private SubmissionRepository submissionRepository;
    private SubmissionResultRepository submissionResultRepository;
    private UserRepository userRepository;
    private OnlineCompilerService provider;
    private AdaptiveLearningService adaptiveLearningService;
    private LevelService levelService;
    private CodeSubmissionService service;
    private final ObjectMapper mapper = new ObjectMapper();

    private User user;
    private Problem problem;
    private List<TestCase> testCases;

    @BeforeEach
    void setUp() {
        problemRepository = mock(ProblemRepository.class);
        testCaseRepository = mock(TestCaseRepository.class);
        submissionRepository = mock(SubmissionRepository.class);
        submissionResultRepository = mock(SubmissionResultRepository.class);
        userRepository = mock(UserRepository.class);
        provider = mock(OnlineCompilerService.class);
        adaptiveLearningService = mock(AdaptiveLearningService.class);
        levelService = mock(LevelService.class);

        OnlineCompilerProperties props = new OnlineCompilerProperties();
        props.setApiKey("test-api-key");
        CodeExecutionService executionService = new CodeExecutionService(provider, props);

        service = new CodeSubmissionService(problemRepository, testCaseRepository,
            submissionRepository, submissionResultRepository, userRepository,
            provider, executionService, props, adaptiveLearningService, levelService);

        user = mock(User.class);
        when(user.getId()).thenReturn(5L);
        when(userRepository.findByEmail("dev@example.com")).thenReturn(Optional.of(user));

        problem = Problem.builder()
            .id(1L).title("Sum").slug("sum").difficulty(Difficulty.EASY)
            .active(true).supportedLanguages("PYTHON,JAVA,C,CPP")
            .timeLimit(2).memoryLimit(256).build();
        when(problemRepository.findById(1L)).thenReturn(Optional.of(problem));

        testCases = List.of(
            TestCase.builder().id(11L).problem(problem).input("3\n1 2 3\n").expectedOutput("6\n").isSample(true).build(),
            TestCase.builder().id(12L).problem(problem).input("4\n5 5 5 5\n").expectedOutput("20\n").isSample(true).build(),
            TestCase.builder().id(13L).problem(problem).input("2\n-5 10\n").expectedOutput("5\n").isSample(false).build());
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(testCases);

        when(submissionRepository.save(any(Submission.class))).thenAnswer(inv -> {
            Submission s = inv.getArgument(0);
            if (s.getId() == null) s.setId(100L);
            return s;
        });
        when(submissionResultRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    private CodeSubmitRequest request() {
        return CodeSubmitRequest.builder()
            .problemId(1L).language("PYTHON")
            .sourceCode("n = int(input())\nprint(n + 10)").build();
    }

    private JsonNode acceptedResponse() throws Exception {
        return mapper.readTree("""
            {"verdict":"accepted","score":100.0,"passed":3,"total":3,
             "time_limit":2,"memory_limit":256,"compile_error":null,
             "tests":[
               {"verdict":"accepted","hidden":false,"time":"0.01","memory":"9000","exit_code":0,"output":"6\\n","error":""},
               {"verdict":"accepted","hidden":false,"time":"0.02","memory":"9500","exit_code":0,"output":"20\\n","error":""},
               {"verdict":"accepted","hidden":true}
             ],
             "summary":"3 of 3 tests passed."}
            """);
    }

    @Test
    void acceptedSubmissionSavesVerdictScoreAndHidesHiddenData() throws Exception {
        when(provider.runTests(eq("python-3.14"), anyString(), anyList(), eq(2.0), eq(256)))
            .thenReturn(acceptedResponse());

        CodeSubmitResponse r = service.submit("dev@example.com", request());

        assertEquals(Verdict.ACCEPTED, r.getVerdict());
        // Safe response: aggregate counts/score are not exposed to the client.
        assertNull(r.getScore());
        assertNull(r.getPassedTestCases());
        assertNull(r.getTotalTestCases());
        assertEquals(ExecutionStatus.COMPLETED, r.getExecutionStatus());
        assertEquals(0.02, r.getExecutionTime());
        assertEquals(9500, r.getMemoryUsed());
        assertEquals(100L, r.getSubmissionId());
        assertEquals("Your solution passed the evaluation.", r.getMessage());

        // Hidden test entries must never be sent to the client.
        assertTrue(r.getTestCaseResults().stream().noneMatch(t -> Boolean.TRUE.equals(t.getHidden())));
        assertEquals(2, r.getTestCaseResults().size());

        // Visible test exposes sample comparison.
        var sample = r.getTestCaseResults().get(0);
        assertEquals("6\n", sample.getExpectedOutput());
        assertEquals("6\n", sample.getActualOutput());

        // Persisted submission + per-case results, adaptive learning and level hooks called.
        ArgumentCaptor<Submission> saved = ArgumentCaptor.forClass(Submission.class);
        verify(submissionRepository, atLeast(2)).save(saved.capture());
        Submission persisted = saved.getAllValues().get(saved.getAllValues().size() - 1);
        assertEquals(Verdict.ACCEPTED, persisted.getVerdict());
        assertEquals(3, persisted.getPassedTestCases());
        verify(submissionResultRepository).saveAll(anyList());
        verify(adaptiveLearningService).recordSubmission(persisted);
        verify(levelService).evaluateSubmission(persisted);
    }

    @Test
    void twoOfThreeTestsPassedGivesWrongAnswerAnd6677Score() throws Exception {
        JsonNode response = mapper.readTree("""
            {"verdict":"wrong_answer","score":66.67,"passed":2,"total":3,
             "tests":[
               {"verdict":"accepted","hidden":false,"time":"0.01","memory":"9000","exit_code":0,"output":"6\\n","error":""},
               {"verdict":"accepted","hidden":false,"time":"0.01","memory":"9000","exit_code":0,"output":"20\\n","error":""},
               {"verdict":"wrong_answer","hidden":true}
             ],"summary":"2 of 3 tests passed."}
            """);
        when(provider.runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt())).thenReturn(response);

        CodeSubmitResponse r = service.submit("dev@example.com", request());
        assertEquals(Verdict.WRONG_ANSWER, r.getVerdict());
        assertNull(r.getScore());
        assertNull(r.getPassedTestCases());
        assertNull(r.getTotalTestCases());
        assertEquals("Your solution did not produce the expected result for all evaluation checks.", r.getMessage());
        assertTrue(r.getTestCaseResults().stream().noneMatch(t -> Boolean.TRUE.equals(t.getHidden())));
    }

    @Test
    void compilationErrorIsNotOverriddenByWrongAnswer() throws Exception {
        JsonNode response = mapper.readTree("""
            {"verdict":"compilation_error","score":0.0,"passed":0,"total":3,
             "compile_error":"main.py: line 1: invalid syntax",
             "tests":[
               {"verdict":"skipped","hidden":false},
               {"verdict":"skipped","hidden":false},
               {"verdict":"skipped","hidden":true}
             ],"summary":"0 of 3 tests passed."}
            """);
        when(provider.runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt())).thenReturn(response);

        CodeSubmitResponse r = service.submit("dev@example.com", request());
        assertEquals(Verdict.COMPILATION_ERROR, r.getVerdict());
        assertNull(r.getScore());
        assertEquals("main.py: line 1: invalid syntax", r.getCompilationOutput());
        assertTrue(r.getTestCaseResults().stream().allMatch(t -> t.getVerdict() == Verdict.COMPILATION_ERROR));
        assertTrue(r.getTestCaseResults().stream().noneMatch(t -> Boolean.TRUE.equals(t.getHidden())));
    }

    @Test
    void runtimeErrorVerdictIsPreserved() throws Exception {
        JsonNode response = mapper.readTree("""
            {"verdict":"runtime_error","score":33.33,"passed":1,"total":3,
             "tests":[
               {"verdict":"accepted","hidden":false,"time":"0.01","memory":"9000","exit_code":0,"output":"6\\n","error":""},
               {"verdict":"runtime_error","hidden":false,"time":"0.01","memory":"9000","exit_code":1,"output":"","error":"ZeroDivisionError"},
               {"verdict":"runtime_error","hidden":true}
             ]}
            """);
        when(provider.runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt())).thenReturn(response);

        CodeSubmitResponse r = service.submit("dev@example.com", request());
        assertEquals(Verdict.RUNTIME_ERROR, r.getVerdict());
        assertNull(r.getScore());
        assertTrue(r.getStderr().contains("ZeroDivisionError"));
        assertTrue(r.getTestCaseResults().stream().noneMatch(t -> Boolean.TRUE.equals(t.getHidden())));
    }

    @Test
    void moreThan32TestsAreChunkedAcrossRequests() throws Exception {
        List<TestCase> many = new ArrayList<>();
        for (int i = 0; i < 33; i++) {
            many.add(TestCase.builder().id((long) (100 + i)).problem(problem)
                .input(String.valueOf(i)).expectedOutput(String.valueOf(i + 10)).isSample(i < 30).build());
        }
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(many);

        when(provider.runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt())).thenAnswer(inv -> {
            List<OnlineCompilerService.ProviderTest> tests = inv.getArgument(2);
            StringBuilder json = new StringBuilder();
            json.append("{\"verdict\":\"accepted\",\"passed\":").append(tests.size())
                .append(",\"total\":").append(tests.size()).append(",\"tests\":[");
            for (int i = 0; i < tests.size(); i++) {
                if (i > 0) json.append(",");
                boolean hidden = tests.get(i).hidden();
                json.append(hidden ? "{\"verdict\":\"accepted\",\"hidden\":true}"
                    : "{\"verdict\":\"accepted\",\"hidden\":false,\"time\":\"0.01\",\"memory\":\"1000\",\"exit_code\":0,\"output\":\"x\",\"error\":\"\"}");
            }
            json.append("]}");
            return mapper.readTree(json.toString());
        });

        CodeSubmitResponse r = service.submit("dev@example.com", request());
        assertEquals(Verdict.ACCEPTED, r.getVerdict());
        assertNull(r.getTotalTestCases());
        assertNull(r.getPassedTestCases());
        assertEquals(30, r.getTestCaseResults().size());
        verify(provider, times(2)).runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt());
    }

    @Test
    void providerRateLimitMarksSubmissionFailedAndPropagates() {
        when(provider.runTests(anyString(), anyString(), anyList(), anyDouble(), anyInt()))
            .thenThrow(OnlineCompilerException.rateLimited());

        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.submit("dev@example.com", request()));
        assertEquals(429, ex.getStatus().value());
        assertEquals("Execution limit reached. Please try again later.", ex.getMessage());

        ArgumentCaptor<Submission> saved = ArgumentCaptor.forClass(Submission.class);
        verify(submissionRepository, atLeast(2)).save(saved.capture());
        Submission last = saved.getAllValues().get(saved.getAllValues().size() - 1);
        assertEquals(Verdict.INTERNAL_ERROR, last.getVerdict());
        assertEquals(ExecutionStatus.FAILED, last.getExecutionStatus());
    }

    @Test
    void missingKeyPropagatesClearError() {
        OnlineCompilerProperties noKey = new OnlineCompilerProperties();
        noKey.setApiKey("");
        CodeExecutionService execNoKey = new CodeExecutionService(provider, noKey);
        CodeSubmissionService noKeyService = new CodeSubmissionService(problemRepository,
            testCaseRepository, submissionRepository, submissionResultRepository, userRepository,
            provider, execNoKey, noKey, adaptiveLearningService, levelService);

        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> noKeyService.submit("dev@example.com", request()));
        assertEquals("OnlineCompiler API key is not configured.", ex.getMessage());
        verifyNoInteractions(provider);
    }

    @Test
    void problemWithoutTestCasesIsRejected() {
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(List.of());
        var ex = assertThrows(DuelCode_backend.exception.InvalidRequestException.class,
            () -> service.submit("dev@example.com", request()));
        assertTrue(ex.getMessage().contains("No test cases"));
    }

    @Test
    void unsupportedLanguageForProblemIsRejected() {
        problem.setSupportedLanguages("JAVA");
        var ex = assertThrows(DuelCode_backend.exception.InvalidRequestException.class,
            () -> service.submit("dev@example.com", request()));
        assertTrue(ex.getMessage().contains("not supported for this problem"));
    }
}
