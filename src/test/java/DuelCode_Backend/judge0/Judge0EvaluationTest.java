package DuelCode_Backend.judge0;

import DuelCode_Backend.Enum.EvaluationPolicy;
import DuelCode_Backend.Enum.Verdict;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0Status;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.model.TestCase;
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
class Judge0EvaluationTest {

    @Mock Judge0Client client;
    Judge0Properties props;
    Judge0Service service;

    @BeforeEach
    void setup() {
        props = new Judge0Properties();
        props.setPollIntervalMs(1);
        props.setMaxPollAttempts(3);
        props.setBatchEnabled(false); // test sequential path deterministically
        service = new Judge0Service(client, props);
    }

    private Judge0Status st(int id) { return Judge0Status.builder().id(id).build(); }

    @Test
    void passedAndFailedCounts() {
        when(client.createSubmission(any())).thenReturn("tok");
        // 3 cases: 2 match, 1 mismatch
        when(client.getSubmission("tok")).thenReturn(
            Judge0SubmissionResponse.builder().status(st(3)).stdout("1").build(),
            Judge0SubmissionResponse.builder().status(st(3)).stdout("2").build(),
            Judge0SubmissionResponse.builder().status(st(3)).stdout("WRONG").build());
        var ev = service.evaluate("code", 71, List.of(
            TestCase.builder().expectedOutput("1").build(),
            TestCase.builder().expectedOutput("2").build(),
            TestCase.builder().expectedOutput("3").build()), 2.0, 262144);
        assertEquals(Verdict.WRONG_ANSWER, ev.verdict());
        assertEquals(2, ev.passedTests());
        assertEquals(3, ev.totalTests());
        assertEquals(3, ev.caseResults().size());
    }

    @Test
    void allPassAccepted() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(st(3)).stdout("ok").build());
        var ev = service.evaluate("code", 62, List.of(
            TestCase.builder().expectedOutput("ok").build(), TestCase.builder().expectedOutput("ok").build()), 2.0, 262144);
        assertEquals(Verdict.ACCEPTED, ev.verdict());
        assertEquals(2, ev.passedTests());
        assertEquals(2, ev.totalTests());
    }

    @Test
    void compilationErrorCountsZeroPassed() {
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(st(6)).compileOutput("err").build());
        var ev = service.evaluate("bad", 62, List.of(TestCase.builder().expectedOutput("x").build()), 2.0, 262144);
        assertEquals(Verdict.COMPILATION_ERROR, ev.verdict());
        assertEquals(0, ev.passedTests());
        assertEquals("err", ev.compileOutput());
    }

    @Test
    void outputNormalizationKeepsMeaningfulOutput() {
        assertTrue(service.outputsMatch("a\nb", "a\nb\r\n"));
        assertTrue(service.outputsMatch("a\nb\n", "a\nb"));
        assertTrue(service.outputsMatch("a  \nb\t", "a\nb"));
        assertTrue(service.outputsMatch("a\nb\n\n", "a\nb"));
        // meaningful leading blank line is NOT stripped
        assertFalse(service.outputsMatch("\na", "a"));
        // meaningful leading spaces not stripped
        assertFalse(service.outputsMatch("  a", "a"));
        assertFalse(service.outputsMatch("a\nb", "a\nc"));
    }

    @Test
    void stopOnFirstFailurePolicyShortCircuits() {
        props.setEvaluationPolicy(EvaluationPolicy.STOP_ON_FIRST_FAILURE);
        when(client.createSubmission(any())).thenReturn("tok");
        when(client.getSubmission("tok")).thenReturn(Judge0SubmissionResponse.builder().status(st(3)).stdout("WRONG").build());
        var ev = service.evaluate("code", 71, List.of(
            TestCase.builder().expectedOutput("1").build(), TestCase.builder().expectedOutput("2").build(),
            TestCase.builder().expectedOutput("3").build()), 2.0, 262144);
        // stopped after first failing case
        assertEquals(Verdict.WRONG_ANSWER, ev.verdict());
        verify(client, times(1)).createSubmission(any());
    }
}
