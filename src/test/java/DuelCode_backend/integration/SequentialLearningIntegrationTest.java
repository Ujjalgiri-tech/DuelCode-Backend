package DuelCode_backend.integration;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.CodeRunRequest;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.dto.ModuleSessionDTO;
import DuelCode_backend.dto.NextQuestionRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.Module;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.TestCase;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ModuleRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.AdaptiveLearningService;
import DuelCode_backend.service.SequentialLearningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end sequential module workflow against H2 and the real Python engine:
 * AI-assigned question, strict accepted-only advancement, Python-selected next
 * question, sliding-window activation after five evaluated attempts, window
 * advancement, user isolation, refresh restore and duplicate advance safety.
 */
@SpringBootTest
class SequentialLearningIntegrationTest {

    @Autowired SequentialLearningService sequential;
    @Autowired AdaptiveLearningService adaptive;
    @Autowired ModuleRepository moduleRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired TestCaseRepository testCaseRepository;
    @Autowired UserRepository userRepository;

    private int seq = 1;

    private Module module(String name) {
        return moduleRepository.save(Module.builder().name(name + "-" + System.nanoTime()).build());
    }

    private Problem problem(Module module, String label, Difficulty difficulty) {
        String suffix = System.nanoTime() + "-" + (seq++);
        return problemRepository.save(Problem.builder()
            .title(label + " " + suffix)
            .slug(("seq-" + label + "-" + suffix).toLowerCase().replaceAll("[^a-z0-9-]", "-"))
            .description("Sequential test question " + label)
            .difficulty(difficulty)
            .active(true)
            .timeLimit(2)
            .memoryLimit(256)
            .module(module)
            .starterCode(new HashMap<>())
            .tags(new HashSet<>())
            .build());
    }

    private User user(String label) {
        String suffix = Long.toString(System.nanoTime(), 36);
        String base = ("s" + label + suffix).replaceAll("[^A-Za-z0-9]", "");
        return userRepository.save(User.builder()
            .username(base.substring(0, Math.min(10, base.length())))
            .fullName(label)
            .email(label.toLowerCase() + "-" + System.nanoTime() + "@example.com")
            .emailVerified(true)
            .accountStatus(AccountStatus.ACTIVE)
            .password("$2a$hashed")
            .build());
    }

    /** Persists a real evaluated submission row and triggers the official adaptive update. */
    private void officialSubmit(User user, Problem problem, Verdict verdict) {
        Submission s = submissionRepository.save(Submission.builder()
            .user(user)
            .problem(problem)
            .sourceCode("print(1)")
            .programmingLanguage("PYTHON")
            .executionStatus(ExecutionStatus.COMPLETED)
            .verdict(verdict)
            .passedTestCases(verdict == Verdict.ACCEPTED ? 5 : 0)
            .totalTestCases(5)
            .submittedAt(LocalDateTime.now())
            .build());
        adaptive.recordSubmission(s);
    }

    private NextQuestionRequest from(Long problemId) {
        NextQuestionRequest req = new NextQuestionRequest();
        req.setCurrentProblemId(problemId);
        return req;
    }

    @Test
    void sessionAssignsOnlyCurrentQuestionAndRequiresAcceptedToAdvance() {
        Module mod = module("SeqArrays");
        Problem e1 = problem(mod, "seq-easy-one", Difficulty.EASY);
        Problem e2 = problem(mod, "seq-easy-two", Difficulty.EASY);
        Problem m1 = problem(mod, "seq-medium-one", Difficulty.MEDIUM);
        Problem h1 = problem(mod, "seq-hard-one", Difficulty.HARD);
        User u1 = user("U1");
        User u2 = user("U2");

        // Test 1 + 9: first session start assigns one question automatically; resume restores it.
        ModuleSessionDTO first = sequential.startOrResume(u1.getEmail(), mod.getId());
        assertNotNull(first.getSessionId());
        assertEquals(1, first.getQuestionNumber());
        assertNotNull(first.getCurrentProblemId());
        assertEquals(e1.getId(), first.getCurrentProblemId());
        assertEquals("EASY", first.getDifficulty());
        assertEquals(4, first.getTotalQuestions());
        assertFalse(first.getCurrentAccepted());
        assertFalse(first.getCanAdvance());
        assertFalse(first.getModuleCompleted());
        assertEquals(0, first.getEvaluatedAttempts());
        assertFalse(first.getSlidingWindowActive());

        ModuleSessionDTO resumed = sequential.startOrResume(u1.getEmail(), mod.getId());
        assertEquals(first.getSessionId(), resumed.getSessionId());
        assertEquals(first.getCurrentProblemId(), resumed.getCurrentProblemId());
        assertEquals(1, resumed.getQuestionNumber());
        assertFalse(resumed.getCurrentAccepted());

        // Test 2 + 3: a wrong official submission does not unlock Next, and backend rejects Next.
        officialSubmit(u1, e1, Verdict.WRONG_ANSWER);
        ModuleSessionDTO afterWrong = sequential.startOrResume(u1.getEmail(), mod.getId());
        assertEquals(e1.getId(), afterWrong.getCurrentProblemId());
        assertFalse(afterWrong.getCurrentAccepted());
        assertFalse(afterWrong.getCanAdvance());
        assertEquals(1, afterWrong.getEvaluatedAttempts());
        InvalidRequestException locked = assertThrows(InvalidRequestException.class,
            () -> sequential.nextQuestion(u1.getEmail(), mod.getId(), from(e1.getId())));
        assertTrue(locked.getMessage().contains("accepted"));

        // Test 4: an official ACCEPTED submission unlocks Next but keeps the current question assigned.
        officialSubmit(u1, e1, Verdict.ACCEPTED);
        ModuleSessionDTO afterAccepted = sequential.startOrResume(u1.getEmail(), mod.getId());
        assertEquals(e1.getId(), afterAccepted.getCurrentProblemId());
        assertTrue(afterAccepted.getCurrentAccepted());
        assertTrue(afterAccepted.getCanAdvance());
        assertEquals(1, afterAccepted.getQuestionNumber());
        assertEquals(1, afterAccepted.getSolvedQuestions());
        // Test 9: refresh after acceptance restores accepted state and current question.
        ModuleSessionDTO refreshed = sequential.startOrResume(u1.getEmail(), mod.getId());
        assertEquals(e1.getId(), refreshed.getCurrentProblemId());
        assertTrue(refreshed.getCurrentAccepted());
        assertTrue(refreshed.getCanAdvance());

        // Test 5: Next asks Python for the next eligible question from the same module.
        ModuleSessionDTO next = sequential.nextQuestion(u1.getEmail(), mod.getId(), from(e1.getId()));
        assertNotNull(next.getCurrentProblemId());
        assertNotEquals(e1.getId(), next.getCurrentProblemId());
        assertEquals(mod.getId(), next.getModuleId());
        assertEquals(2, next.getQuestionNumber());
        assertFalse(next.getCurrentAccepted());
        assertFalse(next.getCanAdvance());
        Long assignedSecond = next.getCurrentProblemId();

        // Test 10: duplicate Next from the old question must not assign another question.
        ModuleSessionDTO duplicate = sequential.nextQuestion(u1.getEmail(), mod.getId(), from(e1.getId()));
        assertEquals(assignedSecond, duplicate.getCurrentProblemId());
        assertEquals(2, duplicate.getQuestionNumber());
        assertFalse(duplicate.getCurrentAccepted());

        // Another user gets their own session and cannot advance it before acceptance.
        ModuleSessionDTO other = sequential.startOrResume(u2.getEmail(), mod.getId());
        assertNotEquals(first.getSessionId(), other.getSessionId());
        assertEquals(1, other.getQuestionNumber());
        assertFalse(other.getCurrentAccepted());
        assertThrows(InvalidRequestException.class,
            () -> sequential.nextQuestion(u2.getEmail(), mod.getId(), from(e1.getId())));
    }

    @Test
    void verifiedCorrectRunUnlocksNextWithoutCountingAsEvaluatedAttempt() {
        Module mod = module("SeqRunUnlock");
        Problem e1 = problem(mod, "run-easy-one", Difficulty.EASY);
        Problem e2 = problem(mod, "run-easy-two", Difficulty.EASY);
        User u = user("RUN");
        testCaseRepository.save(TestCase.builder()
            .problem(e1)
            .input("2\n1 2\n")
            .expectedOutput("3\n")
            .isSample(true)
            .build());

        ModuleSessionDTO first = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(e1.getId(), first.getCurrentProblemId());
        assertFalse(first.getCurrentAccepted());
        assertFalse(first.getRunVerified());
        assertFalse(first.getCanAdvance());

        // Wrong Run output does not unlock Next.
        CodeRunRequest wrongReq = CodeRunRequest.builder()
            .problemId(e1.getId()).input("2\n1 2\n").language("PYTHON").sourceCode("print(4)").build();
        CodeRunResponse wrongRes = CodeRunResponse.builder()
            .success(true).stdout("4\n").status("Accepted").build();
        sequential.verifyRunOutput(u.getEmail(), wrongReq, wrongRes);
        assertEquals(Boolean.FALSE, wrongRes.getMatchesExpectedOutput());
        ModuleSessionDTO afterWrongRun = sequential.startOrResume(u.getEmail(), mod.getId());
        assertFalse(afterWrongRun.getRunVerified());
        assertFalse(afterWrongRun.getCanAdvance());
        assertThrows(InvalidRequestException.class,
            () -> sequential.nextQuestion(u.getEmail(), mod.getId(), from(e1.getId())));

        // Correct Run output unlocks Next but is not an official accepted submission.
        CodeRunRequest correctReq = CodeRunRequest.builder()
            .problemId(e1.getId()).input("2\n1 2\n").language("PYTHON").sourceCode("print(3)").build();
        CodeRunResponse correctRes = CodeRunResponse.builder()
            .success(true).stdout("3\n\n").status("Accepted").build();
        sequential.verifyRunOutput(u.getEmail(), correctReq, correctRes);
        assertEquals(Boolean.TRUE, correctRes.getMatchesExpectedOutput());
        ModuleSessionDTO afterRun = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(e1.getId(), afterRun.getCurrentProblemId());
        assertFalse(afterRun.getCurrentAccepted());
        assertTrue(afterRun.getRunVerified());
        assertTrue(afterRun.getCanAdvance());
        assertEquals(0, afterRun.getEvaluatedAttempts());
        assertEquals(0, afterRun.getSolvedQuestions());

        // Next moves forward through Python and excludes the current question.
        ModuleSessionDTO next = sequential.nextQuestion(u.getEmail(), mod.getId(), from(e1.getId()));
        assertEquals(e2.getId(), next.getCurrentProblemId());
        assertEquals(2, next.getQuestionNumber());
        assertFalse(next.getRunVerified());
        assertFalse(next.getCanAdvance());
    }

    @Test
    void slidingWindowActivatesAfterFiveEvaluatedAttemptsAndAdvancesWithPython() {
        Module mod = module("SeqWindow");
        Problem e1 = problem(mod, "win-easy-one", Difficulty.EASY);
        problem(mod, "win-easy-two", Difficulty.EASY);
        problem(mod, "win-easy-three", Difficulty.EASY);
        Problem m1 = problem(mod, "win-medium-one", Difficulty.MEDIUM);
        Problem m2 = problem(mod, "win-medium-two", Difficulty.MEDIUM);
        problem(mod, "win-medium-three", Difficulty.MEDIUM);
        Problem h1 = problem(mod, "win-hard-one", Difficulty.HARD);
        Problem h2 = problem(mod, "win-hard-two", Difficulty.HARD);
        Problem h3 = problem(mod, "win-hard-three", Difficulty.HARD);
        User u = user("WIN");

        // Q1: first question is Easy (no history).
        ModuleSessionDTO s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(e1.getId(), s.getCurrentProblemId());
        assertEquals("EASY", s.getDifficulty());

        // Attempt 1: Q1 accepted. After acceptance the current question stays Q1 until Next is clicked.
        officialSubmit(u, e1, Verdict.ACCEPTED);
        s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(e1.getId(), s.getCurrentProblemId());
        assertTrue(s.getCurrentAccepted());
        assertEquals(1, s.getEvaluatedAttempts());
        assertFalse(s.getSlidingWindowActive());

        // Q2: after 1 accepted (<5) overall 100% -> Python assigns HARD.
        s = sequential.nextQuestion(u.getEmail(), mod.getId(), from(e1.getId()));
        assertEquals(h1.getId(), s.getCurrentProblemId());
        assertEquals("HARD", s.getDifficulty());
        assertEquals(2, s.getQuestionNumber());
        assertEquals(1, s.getEvaluatedAttempts());

        // Attempt 2: Q2 accepted. Still below 5 attempts -> overall 100% -> HARD.
        officialSubmit(u, h1, Verdict.ACCEPTED);
        s = sequential.nextQuestion(u.getEmail(), mod.getId(), from(h1.getId()));
        assertEquals(h2.getId(), s.getCurrentProblemId());
        assertEquals(3, s.getQuestionNumber());

        // Attempt 3: wrong on Q3. Next must stay locked; 3 attempts, sliding window inactive.
        officialSubmit(u, h2, Verdict.WRONG_ANSWER);
        assertThrows(InvalidRequestException.class,
            () -> sequential.nextQuestion(u.getEmail(), mod.getId(), from(h2.getId())));
        s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(h2.getId(), s.getCurrentProblemId());
        assertFalse(s.getCurrentAccepted());
        assertEquals(3, s.getEvaluatedAttempts());
        assertFalse(s.getSlidingWindowActive());

        // Attempt 4: Q3 accepted. 4 attempts, still below threshold -> overall 75% -> MEDIUM.
        officialSubmit(u, h2, Verdict.ACCEPTED);
        s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(4, s.getEvaluatedAttempts());
        assertEquals(75.0, s.getOverallAccuracy());
        assertFalse(s.getSlidingWindowActive());
        assertEquals("MEDIUM", s.getRecommendedDifficulty());

        // Q4: Python selects an unsolved MEDIUM question.
        s = sequential.nextQuestion(u.getEmail(), mod.getId(), from(h2.getId()));
        assertEquals(m1.getId(), s.getCurrentProblemId());
        assertEquals("MEDIUM", s.getDifficulty());
        assertEquals(4, s.getQuestionNumber());

        // Attempt 5: Q4 accepted. Now 5 attempts: A,A,W,A,A => overall 80%, window [W,A,A] 66.67%.
        officialSubmit(u, m1, Verdict.ACCEPTED);
        s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(m1.getId(), s.getCurrentProblemId());
        assertTrue(s.getCurrentAccepted());
        assertEquals(5, s.getEvaluatedAttempts());
        assertEquals(80.0, s.getOverallAccuracy());
        assertEquals(66.67, s.getRecentAccuracy());
        assertTrue(s.getSlidingWindowActive());
        assertEquals(5, s.getSlidingWindowMinAttempts());
        assertEquals(3, s.getRecentWindowSize());
        assertEquals(3, s.getPossibleWindows()); // n-k+1 = 5-3+1
        assertEquals(3, s.getAttemptsInWindow()); // window has [W, A, A]
        assertEquals("RECENT_SLIDING_WINDOW", s.getDifficultyBasis());
        assertEquals("MEDIUM", s.getRecommendedDifficulty());
        assertTrue(s.getReason().toLowerCase().contains("sliding window"));

        // Test 6: Next reflects the sliding-window MEDIUM recommendation and picks an unsolved medium.
        s = sequential.nextQuestion(u.getEmail(), mod.getId(), from(m1.getId()));
        assertEquals(m2.getId(), s.getCurrentProblemId());
        assertEquals("MEDIUM", s.getDifficulty());
        assertEquals(5, s.getQuestionNumber());
        assertFalse(s.getCurrentAccepted());

        // Test 7: continue beyond five; window moves and overall accuracy is retained separately.
        officialSubmit(u, m2, Verdict.ACCEPTED);
        s = sequential.startOrResume(u.getEmail(), mod.getId());
        assertEquals(6, s.getEvaluatedAttempts());
        assertEquals(83.33, s.getOverallAccuracy()); // 5 accepted / 6
        assertEquals(100.0, s.getRecentAccuracy()); // latest 3 are accepted
        assertEquals(4, s.getPossibleWindows()); // 6-3+1
        assertEquals(3, s.getWindowStartIndex());
        assertEquals(5, s.getWindowEndIndex());
        assertEquals("HARD", s.getRecommendedDifficulty());

        // Python then selects the remaining unsolved HARD question.
        s = sequential.nextQuestion(u.getEmail(), mod.getId(), from(m2.getId()));
        assertEquals(h3.getId(), s.getCurrentProblemId());
        assertEquals("HARD", s.getDifficulty());
    }

    @Test
    void twoUsersInSameModuleReceiveDifferentRecommendationsAndStayIsolated() {
        Module mod = module("SeqPersonalized");
        Problem e1 = problem(mod, "per-easy-one", Difficulty.EASY);
        Problem e2 = problem(mod, "per-easy-two", Difficulty.EASY);
        Problem m1 = problem(mod, "per-medium-one", Difficulty.MEDIUM);
        Problem m2 = problem(mod, "per-medium-two", Difficulty.MEDIUM);
        Problem m3 = problem(mod, "per-medium-three", Difficulty.MEDIUM);
        Problem h1 = problem(mod, "per-hard-one", Difficulty.HARD);
        problem(mod, "per-hard-two", Difficulty.HARD);
        User userA = user("PA"); // 25% history (<5, Easy)
        User userB = user("PB"); // 60% overall, 66.67% recent (Medium)

        // Historical submissions (real evaluated rows) before starting sessions.
        officialSubmit(userA, e1, Verdict.ACCEPTED);
        officialSubmit(userA, e2, Verdict.WRONG_ANSWER);
        officialSubmit(userA, e2, Verdict.WRONG_ANSWER);
        officialSubmit(userA, e2, Verdict.WRONG_ANSWER);

        officialSubmit(userB, e1, Verdict.ACCEPTED);
        officialSubmit(userB, e2, Verdict.WRONG_ANSWER);
        officialSubmit(userB, m1, Verdict.ACCEPTED);
        officialSubmit(userB, h1, Verdict.WRONG_ANSWER);
        officialSubmit(userB, m2, Verdict.ACCEPTED);

        ModuleSessionDTO a = sequential.startOrResume(userA.getEmail(), mod.getId());
        ModuleSessionDTO b = sequential.startOrResume(userB.getEmail(), mod.getId());

        assertEquals("EASY", a.getRecommendedDifficulty());
        assertEquals(e2.getId(), a.getCurrentProblemId()); // e1 solved, e2 still unsolved
        assertEquals("MEDIUM", b.getRecommendedDifficulty());
        assertEquals(m3.getId(), b.getCurrentProblemId()); // unsolved medium, fresh
        assertNotEquals(a.getCurrentProblemId(), b.getCurrentProblemId());
        assertEquals(25.0, a.getOverallAccuracy());
        assertEquals(60.0, b.getOverallAccuracy());

        // User A's later accepted work must not change user B's accuracy or assigned question.
        officialSubmit(userA, e2, Verdict.ACCEPTED);
        ModuleSessionDTO bAgain = sequential.startOrResume(userB.getEmail(), mod.getId());
        assertEquals(m3.getId(), bAgain.getCurrentProblemId());
        assertEquals(60.0, bAgain.getOverallAccuracy());
        assertEquals(5, bAgain.getEvaluatedAttempts());
        assertEquals(66.67, bAgain.getRecentAccuracy());
        assertTrue(bAgain.getSlidingWindowActive());
    }
}
