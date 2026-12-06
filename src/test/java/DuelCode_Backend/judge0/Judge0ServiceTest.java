package DuelCode_Backend.judge0;

import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0Status;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.judge0.service.Judge0Service;

import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.Enum.Verdict;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Judge0ServiceTest {

    // Test-only numeric ids; production code resolves ids dynamically via LanguageService.
    private static final int PY_LANG_ID = 71;
    private static final int JAVA_LANG_ID = 62;
    private static final int CPP_LANG_ID = 54;

    @Mock Judge0Client client;
    Judge0Properties properties;
    Judge0Service service;

    @BeforeEach
    void setup() {
        properties = new Judge0Properties();
        properties.setPollIntervalMs(1);
        properties.setMaxPollAttempts(3);
        service = new Judge0Service(client, properties);
    }

    private Judge0Status status(int id) { return Judge0Status.builder().id(id).build(); }

    @Test
    void mapsJudge0StatusToVerdict() {
        assertEquals(Verdict.ACCEPTED, service.mapRuntimeVerdict(status(3)));
        assertEquals(Verdict.WRONG_ANSWER, service.mapRuntimeVerdict(status(4)));
        assertEquals(Verdict.TIME_LIMIT_EXCEEDED, service.mapRuntimeVerdict(status(5)));
        assertEquals(Verdict.COMPILATION_ERROR, service.mapRuntimeVerdict(status(6)));
        assertEquals(Verdict.RUNTIME_ERROR, service.mapRuntimeVerdict(status(7)));
        assertEquals(Verdict.RUNTIME_ERROR, service.mapRuntimeVerdict(status(11)));
        assertEquals(Verdict.RUNTIME_ERROR, service.mapRuntimeVerdict(status(12)));
        assertEquals(Verdict.INTERNAL_ERROR, service.mapRuntimeVerdict(status(13)));
        assertEquals(Verdict.INTERNAL_ERROR, service.mapRuntimeVerdict(status(14)));
        assertEquals(Verdict.INTERNAL_ERROR, service.mapRuntimeVerdict(null));
    }

    @Test
    void outputMatchingIgnoresTrailingWhitespaceAndBlankLinesAndCrlf() {
        assertTrue(service.outputsMatch("1 2 3", "1 2 3"));
        assertTrue(service.outputsMatch("1 2 3\n", "1 2 3"));
        assertTrue(service.outputsMatch("1 2 3\r\n", "1 2 3\n"));
        assertTrue(service.outputsMatch("a\nb", "a   \nb\t"));
        assertTrue(service.outputsMatch("a\nb\n\n", "a\nb"));
        assertFalse(service.outputsMatch("1 2 3", "1 2 4"));
        assertFalse(service.outputsMatch("a\nb", "a\nc"));
    }

    @Test
    void acceptedWhenAllTestCasesMatch() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder()
            .status(status(3)).stdout("42").time(0.01).memory(1024).build());
        List<TestCase> cases = List.of(
            TestCase.builder().input("").expectedOutput("42").build(),
            TestCase.builder().input("x").expectedOutput("42\n").build());

        var ev = service.evaluate("print(42)", PY_LANG_ID, cases, 2.0, 262144);
        assertEquals(Verdict.ACCEPTED, ev.verdict());
        assertEquals("tok", ev.judge0Token());
    }

    @Test
    void wrongAnswerWhenOutputMismatches() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(status(3)).stdout("43").build());
        var ev = service.evaluate("print(43)", PY_LANG_ID,
            List.of(TestCase.builder().input("").expectedOutput("42").build()), 2.0, 262144);
        assertEquals(Verdict.WRONG_ANSWER, ev.verdict());
    }

    @Test
    void compilationErrorShortCircuits() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(status(6)).build());
        var ev = service.evaluate("bad code", JAVA_LANG_ID,
            List.of(TestCase.builder().expectedOutput("x").build(), TestCase.builder().expectedOutput("y").build()), 2.0, 262144);
        assertEquals(Verdict.COMPILATION_ERROR, ev.verdict());
    }

    @Test
    void timeLimitExceeded() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(status(5)).build());
        var ev = service.evaluate("while(true){}", CPP_LANG_ID, List.of(TestCase.builder().expectedOutput("").build()), 1.0, 262144);
        assertEquals(Verdict.TIME_LIMIT_EXCEEDED, ev.verdict());
    }

    @Test
    void runtimeError() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(status(11)).build());
        var ev = service.evaluate("x", PY_LANG_ID, List.of(TestCase.builder().expectedOutput("").build()), 2.0, 262144);
        assertEquals(Verdict.RUNTIME_ERROR, ev.verdict());
    }

    @Test
    void noTestCasesIsInternalError() {
        var ev = service.evaluate("x", PY_LANG_ID, List.of(), 2.0, 262144);
        assertEquals(Verdict.INTERNAL_ERROR, ev.verdict());
    }

    @Test
    void sendsSandboxedRequestToJudge0() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(status(3)).stdout("o").build());
        service.evaluate("code", JAVA_LANG_ID, List.of(TestCase.builder().input("i").expectedOutput("o").build()), 3.0, 131072);
        verify(client).createSubmission(argThat(req ->
            req.getLanguageId() == JAVA_LANG_ID
                && "i".equals(req.getStdin())
                && Boolean.FALSE.equals(req.getEnableNetwork())
                && req.getCpuTimeLimit() == 3.0
                && req.getMemoryLimit() == 131072
                && req.getExpectedOutput() == null)); // we compare ourselves
    }
}





