package DuelCode_Backend.integration;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.Enum.Verdict;
import DuelCode_Backend.dto.SubmitSolutionRequest;
import DuelCode_Backend.judge0.dto.Judge0Status;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.model.*;
import DuelCode_Backend.repository.*;
import DuelCode_Backend.service.LanguageService;
import DuelCode_Backend.service.SubmissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Phase 9C question-evaluation tests. Real DB + real question bank entries +
 * real submission pipeline; Judge0 itself is mocked here (final LIVE
 * verification without mocks requires a configured Judge0 instance —
 * see Judge0LiveIT).
 */
@SpringBootTest
class QuestionEvaluationIT {

    @Autowired SubmissionService submissionService;
    @Autowired ProblemRepository problemRepository;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired TestCaseRepository testCaseRepository;

    @MockBean Judge0Service judge0Service;
    @MockBean LanguageService languageService;

    @Test
    void correctSolutionAcceptedIncorrectSolutionWrongAnswer() {
        // seed a simple original question with one visible + several hidden cases
        Role role = roleRepository.findByName("ROLE_USER").orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        User user = userRepository.save(User.builder().email("eval@e.com").username("eval" + System.nanoTime())
            .roles(new HashSet<>(Set.of(role))).build());
        Problem p = problemRepository.save(Problem.builder()
            .title("Eval Sum Q").slug("eval-sum-q-" + System.nanoTime()).description("sum two ints").difficulty(Difficulty.EASY)
            .supportedLanguages("C,CPP,JAVA,PYTHON,JAVASCRIPT").timeLimit(2).memoryLimit(256).active(true).build());
        testCaseRepository.save(TestCase.builder().problem(p).input("1 1").expectedOutput("2").isSample(true).build());
        for (int i = 0; i < 5; i++) {
            testCaseRepository.save(TestCase.builder().problem(p).input(i + " " + i).expectedOutput(String.valueOf(2 * i)).isSample(false).build());
        }

        when(languageService.requireSupportedLanguage(any(), any())).thenReturn(ProgrammingLanguage.PYTHON);
        when(languageService.toCanonical(anyString())).thenReturn(Optional.of(ProgrammingLanguage.PYTHON));
        when(languageService.resolveJudge0LanguageId(ProgrammingLanguage.PYTHON)).thenReturn(71);

        // --- correct solution: Judge0 returns expected output for every case ---
        when(judge0Service.evaluate(anyString(), eq(71), anyList(), anyDouble(), anyInt()))
            .thenAnswer(inv -> {
                @SuppressWarnings("unchecked")
                List<TestCase> cases = inv.getArgument(2);
                int n = cases.size();
                return DuelCode_Backend.judge0.dto.Judge0Evaluation.full(Verdict.ACCEPTED, 0.01, 1024, "tok", "accepted",
                    n, n, null, null, List.of());
            });

        var accepted = submissionService.submitSolution(user.getEmail(), SubmitSolutionRequest.builder()
            .questionId(p.getId()).sourceCode("print(sum(map(int,input().split())))").languageId(71).build());
        assertEquals(Verdict.ACCEPTED, accepted.getVerdict());
        assertEquals(accepted.getTotalTestCases(), accepted.getPassedTestCases());
        assertTrue(accepted.getTotalTestCases() >= 5);

        // --- incorrect solution: output mismatch -> Wrong Answer ---
        when(judge0Service.evaluate(anyString(), eq(71), anyList(), anyDouble(), anyInt()))
            .thenAnswer(inv -> {
                @SuppressWarnings("unchecked")
                List<TestCase> cases = inv.getArgument(2);
                int n = cases.size();
                return DuelCode_Backend.judge0.dto.Judge0Evaluation.full(Verdict.WRONG_ANSWER, 0.01, 1024, "tok", "wrong_answer",
                    0, n, null, null, List.of());
            });

        var wrong = submissionService.submitSolution(user.getEmail(), SubmitSolutionRequest.builder()
            .questionId(p.getId()).sourceCode("print(999)").languageId(71).build());
        assertEquals(Verdict.WRONG_ANSWER, wrong.getVerdict());
        assertEquals(0, wrong.getPassedTestCases());
    }

    @Test
    void hiddenTestDataNotExposed() {
        // SubmissionDTO has no hidden test fields; verify shape has no hidden info
        var dto = DuelCode_Backend.dto.SubmissionDTO.from(Submission.builder().id(1L).build(), true);
        String json;
        try { json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(dto); }
        catch (Exception e) { throw new RuntimeException(e); }
        assertFalse(json.contains("hidden"), json);
        assertFalse(json.toLowerCase().contains("expectedoutput"), json);
    }
}
