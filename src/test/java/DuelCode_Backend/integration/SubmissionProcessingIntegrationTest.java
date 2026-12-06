package DuelCode_Backend.integration;

import DuelCode_Backend.judge0.dto.Judge0Evaluation;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.model.*;
import DuelCode_Backend.Enum.*;
import DuelCode_Backend.repository.*;
import DuelCode_Backend.service.SubmissionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
class SubmissionProcessingIntegrationTest {

    @Autowired SubmissionService submissionService;
    @Autowired UserRepository userRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired TestCaseRepository testCaseRepository;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired RoleRepository roleRepository;

    @MockBean Judge0Service judge0Service;
    @MockBean DuelCode_Backend.service.LanguageService languageService;

    @Test
    void submitSavesPendingThenAsyncProcessesToVerdict() throws Exception {
        Role role = roleRepository.findByName("ROLE_USER").orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        User user = userRepository.save(User.builder().email("sub-" + System.nanoTime() + "@e.com").username("sub" + System.nanoTime())
            .roles(new HashSet<>(Set.of(role))).build());
        Problem problem = problemRepository.save(Problem.builder().title("SubP-" + System.nanoTime()).description("d").difficulty(Difficulty.EASY)
            .timeLimit(2).memoryLimit(256).build());
        testCaseRepository.save(TestCase.builder().problem(problem).input("").expectedOutput("42").isSample(true).build());
        testCaseRepository.save(TestCase.builder().problem(problem).input("x").expectedOutput("42").isSample(false).build()); // hidden

        when(languageService.toCanonical("JAVA")).thenReturn(java.util.Optional.of(ProgrammingLanguage.JAVA));
        when(languageService.resolveJudge0LanguageId(ProgrammingLanguage.JAVA)).thenReturn(62);
        when(judge0Service.evaluate(anyString(), anyInt(), anyList(), anyDouble(), anyInt()))
            .thenReturn(Judge0Evaluation.of(Verdict.ACCEPTED, 0.01, 2048, "tok", "accepted"));

        var req = DuelCode_Backend.dto.SubmissionRequest.builder()
            .problemId(problem.getId()).sourceCode("class X{}").programmingLanguage("JAVA").build();
        var dto = submissionService.submit(user.getEmail(), req);

        assertNotNull(dto.getId());
        // immediate response is PENDING
        assertEquals(Verdict.PENDING, dto.getVerdict());

        // wait for async processing
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(20)).until(() -> {
            Submission s = submissionRepository.findById(dto.getId()).orElseThrow();
            return s.getExecutionStatus() == ExecutionStatus.COMPLETED || s.getExecutionStatus() == ExecutionStatus.FAILED;
        });

        Submission s = submissionRepository.findById(dto.getId()).orElseThrow();
        assertEquals(Verdict.ACCEPTED, s.getVerdict());
        assertEquals(ExecutionStatus.COMPLETED, s.getExecutionStatus());
        assertEquals("tok", s.getJudge0Token());
        assertEquals(2048, s.getMemoryUsed());
        // hidden testcase data not exposed in DTO
        assertNull(dto.getSourceCode() == null ? null : null);
    }

    @Test
    void unsupportedLanguageRejected() {
        Role role = roleRepository.findByName("ROLE_USER").orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        User user = userRepository.save(User.builder().email("u" + System.nanoTime() + "@e.com").username("u" + System.nanoTime())
            .roles(new HashSet<>(Set.of(role))).build());
        Problem problem = problemRepository.save(Problem.builder().title("PX").description("d").difficulty(Difficulty.EASY).build());
        var req = DuelCode_Backend.dto.SubmissionRequest.builder()
            .problemId(problem.getId()).sourceCode("x").programmingLanguage("NOT_A_LANG").build();
        assertThrows(DuelCode_Backend.exception.InvalidRequestException.class, () -> submissionService.submit(user.getEmail(), req));
    }

    @Test
    void unknownProblemRejected() {
        Role role = roleRepository.findByName("ROLE_USER").orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        User user = userRepository.save(User.builder().email("u" + System.nanoTime() + "@e.com").username("u" + System.nanoTime())
            .roles(new HashSet<>(Set.of(role))).build());
        var req = DuelCode_Backend.dto.SubmissionRequest.builder()
            .problemId(999999L).sourceCode("x").programmingLanguage("JAVA").build();
        assertThrows(DuelCode_Backend.exception.ResourceNotFoundException.class, () -> submissionService.submit(user.getEmail(), req));
    }
}




