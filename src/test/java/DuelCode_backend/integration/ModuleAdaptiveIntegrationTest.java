package DuelCode_backend.integration;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.ModuleCardDTO;
import DuelCode_backend.dto.ModuleDetailDTO;
import DuelCode_backend.dto.ModuleRecommendationDTO;
import DuelCode_backend.model.Module;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ModuleRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.AdaptiveLearningService;
import DuelCode_backend.service.ModuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end module-scoped adaptive recommendation against H2 and the real
 * Python engine (DuelCode_AI&Data/adaptive_engine.py).
 *
 * Verifies the required accuracy boundaries (25/40/60/80/81), per-user and
 * per-module isolation, fallback, module completion and real DB counts.
 */
@SpringBootTest
class ModuleAdaptiveIntegrationTest {

    @Autowired AdaptiveLearningService adaptive;
    @Autowired ModuleService moduleService;
    @Autowired ModuleRepository moduleRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired UserRepository userRepository;

    private int seq = 1;

    private String uniq(String prefix) {
        return prefix + System.nanoTime();
    }

    private Module module(String name) {
        return moduleRepository.save(Module.builder().name(name + "-" + System.nanoTime()).build());
    }

    private Problem problem(Module module, String label, Difficulty difficulty) {
        String suffix = System.nanoTime() + "-" + (seq++);
        return problemRepository.save(Problem.builder()
            .title(label + " " + suffix)
            .slug(("it-" + label + "-" + suffix).toLowerCase().replaceAll("[^a-z0-9-]", "-"))
            .description("Integration test question " + label)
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
        String base = ("u" + label + suffix).replaceAll("[^A-Za-z0-9]", "");
        String username = base.substring(0, Math.min(10, base.length()));
        return userRepository.save(User.builder()
            .username(username)
            .fullName(label)
            .email(label.toLowerCase() + "-" + System.nanoTime() + "@example.com")
            .emailVerified(true)
            .accountStatus(AccountStatus.ACTIVE)
            .password("$2a$hashed")
            .build());
    }

    private void submit(User user, Problem problem, Verdict verdict) {
        LocalDateTime when = LocalDateTime.now().minusMinutes(1000).plusSeconds(seq++);
        submissionRepository.save(Submission.builder()
            .user(user)
            .problem(problem)
            .sourceCode("print(1)")
            .programmingLanguage("PYTHON")
            .executionStatus(ExecutionStatus.COMPLETED)
            .verdict(verdict)
            .passedTestCases(verdict == Verdict.ACCEPTED ? 5 : 0)
            .totalTestCases(5)
            .submittedAt(when)
            .build());
    }

    private void accept(User user, Problem problem, int times) {
        for (int i = 0; i < times; i++) submit(user, problem, Verdict.ACCEPTED);
    }

    private void reject(User user, Problem problem, int times) {
        for (int i = 0; i < times; i++) submit(user, problem, Verdict.WRONG_ANSWER);
    }

    @Test
    void moduleScopedRecommendationsArePersonalizedByAccuracyAndIsolated() {
        Module arrays = module("ArraysTest");
        Problem e1 = problem(arrays, "easy-one", Difficulty.EASY);
        Problem e2 = problem(arrays, "easy-two", Difficulty.EASY);
        Problem m1 = problem(arrays, "medium-one", Difficulty.MEDIUM);
        Problem m2 = problem(arrays, "medium-two", Difficulty.MEDIUM);
        Problem m3 = problem(arrays, "medium-three", Difficulty.MEDIUM);
        Problem h1 = problem(arrays, "hard-one", Difficulty.HARD);
        Problem h2 = problem(arrays, "hard-two", Difficulty.HARD);

        User userA = user("A"); // 25% -> EASY
        accept(userA, e1, 1);
        reject(userA, e2, 3);

        User userB = user("B"); // 60% overall, recent window 66.67% -> MEDIUM after 5 attempts
        accept(userB, e1, 1);
        reject(userB, e2, 1);
        accept(userB, m1, 1);
        reject(userB, h1, 1);
        accept(userB, m2, 1);

        User userC = user("C"); // 90% overall, latest 3 accepted -> HARD after 5+ attempts
        reject(userC, e2, 1);
        accept(userC, e1, 3);
        accept(userC, m1, 3);
        accept(userC, h1, 3);

        User userD = user("D"); // 40% overall, recent window 66.67% -> MEDIUM
        reject(userD, e2, 1);
        reject(userD, m2, 1);
        accept(userD, e1, 1);
        reject(userD, h1, 1);
        accept(userD, m1, 1);

        User userE = user("E"); // 80% overall, recent window 66.67% -> MEDIUM
        accept(userE, e1, 2);
        accept(userE, m1, 1);
        accept(userE, h1, 1);
        reject(userE, e2, 1);

        User userF = user("F"); // 81% overall, latest 3 accepted -> HARD
        reject(userF, e2, 19);
        accept(userF, e1, 81);

        ModuleRecommendationDTO a = adaptive.getModuleRecommendation(userA.getEmail(), arrays.getId(), false);
        assertEquals("python-rules", a.getEngine());
        assertEquals(25.0, a.getOverallAccuracy());
        assertEquals("EASY", a.getRecommendedDifficulty());
        assertEquals(e2.getId(), a.getProblemId());
        assertEquals(arrays.getId(), a.getModuleId());

        ModuleRecommendationDTO b = adaptive.getModuleRecommendation(userB.getEmail(), arrays.getId(), false);
        assertEquals(60.0, b.getOverallAccuracy());
        assertEquals("MEDIUM", b.getRecommendedDifficulty());
        assertEquals(m3.getId(), b.getProblemId());

        ModuleRecommendationDTO c = adaptive.getModuleRecommendation(userC.getEmail(), arrays.getId(), false);
        assertEquals(90.0, c.getOverallAccuracy());
        assertEquals("HARD", c.getRecommendedDifficulty());
        assertEquals(h2.getId(), c.getProblemId());

        ModuleRecommendationDTO d = adaptive.getModuleRecommendation(userD.getEmail(), arrays.getId(), false);
        assertEquals(40.0, d.getOverallAccuracy());
        assertEquals("MEDIUM", d.getRecommendedDifficulty());
        // M2 was attempted (wrong), so the fresh unsolved M3 is tried before repeating it.
        assertEquals(m3.getId(), d.getProblemId());

        ModuleRecommendationDTO e = adaptive.getModuleRecommendation(userE.getEmail(), arrays.getId(), false);
        assertEquals(80.0, e.getOverallAccuracy());
        assertEquals("MEDIUM", e.getRecommendedDifficulty());
        assertEquals(m2.getId(), e.getProblemId());

        ModuleRecommendationDTO f = adaptive.getModuleRecommendation(userF.getEmail(), arrays.getId(), false);
        assertEquals(81.0, f.getOverallAccuracy());
        assertEquals("HARD", f.getRecommendedDifficulty());
        assertEquals(h1.getId(), f.getProblemId());

        // Same module, different users -> different next questions.
        assertNotEquals(a.getProblemId(), b.getProblemId());
        assertNotEquals(b.getProblemId(), c.getProblemId());
        assertEquals(m2.getId(), e.getProblemId());
        assertNotEquals(d.getProblemId(), e.getProblemId());

        // A different user's submissions must never change user A's accuracy/recommendation.
        ModuleRecommendationDTO aAgain = adaptive.getModuleRecommendation(userA.getEmail(), arrays.getId(), false);
        assertEquals(25.0, aAgain.getOverallAccuracy());
        assertEquals(e2.getId(), aAgain.getProblemId());

        // A different module never leaks performance or questions from Arrays.
        Module queue = module("QueueTest");
        Problem q1 = problem(queue, "queue-easy", Difficulty.EASY);
        ModuleRecommendationDTO aQueue = adaptive.getModuleRecommendation(userA.getEmail(), queue.getId(), false);
        assertNull(aQueue.getOverallAccuracy());
        assertEquals("EASY", aQueue.getRecommendedDifficulty());
        assertEquals(q1.getId(), aQueue.getProblemId());
        assertNotEquals(e2.getId(), aQueue.getProblemId());

        // Card + detail counts come from the database and this user's own progress.
        List<ModuleCardDTO> cards = moduleService.listCards(userA.getEmail());
        ModuleCardDTO cardA = cards.stream().filter(x -> x.getId().equals(arrays.getId())).findFirst().orElseThrow();
        assertEquals(7, cardA.getTotalQuestions());
        assertEquals(2, cardA.getEasyCount());
        assertEquals(3, cardA.getMediumCount());
        assertEquals(2, cardA.getHardCount());
        assertEquals(1, cardA.getSolvedCount());
        assertEquals(14, cardA.getProgressPercent());

        ModuleDetailDTO detail = moduleService.getModuleDetail(userA.getEmail(), arrays.getId());
        assertEquals(2, detail.getEasyQuestions().size());
        assertEquals(3, detail.getMediumQuestions().size());
        assertEquals(2, detail.getHardQuestions().size());
        assertTrue(detail.getEasyQuestions().stream().anyMatch(q -> q.getId().equals(e1.getId()) && Boolean.TRUE.equals(q.getSolved())));
        assertTrue(detail.getEasyQuestions().stream().anyMatch(q -> q.getId().equals(e2.getId()) && Boolean.FALSE.equals(q.getSolved())));
        assertTrue(detail.getMediumQuestions().stream().noneMatch(q -> q.getId().equals(e1.getId())));
    }

    @Test
    void fallbackAndCompletedModuleAreHandledWithoutInvalidIds() {
        Module mod = module("FallbackTest");
        Problem e1 = problem(mod, "fb-easy-one", Difficulty.EASY);
        Problem e2 = problem(mod, "fb-easy-two", Difficulty.EASY);
        Problem m1 = problem(mod, "fb-medium-one", Difficulty.MEDIUM);
        Problem m2 = problem(mod, "fb-medium-two", Difficulty.MEDIUM);
        Problem h1 = problem(mod, "fb-hard-one", Difficulty.HARD);
        Problem h2 = problem(mod, "fb-hard-two", Difficulty.HARD);
        User u = user("G");

        // >80% accuracy (recent window 100%) but both hard questions solved -> fallback to an unsolved medium.
        reject(u, e1, 1);
        accept(u, h1, 4);
        accept(u, h2, 4);
        accept(u, m1, 2);
        ModuleRecommendationDTO fallback = adaptive.getModuleRecommendation(u.getEmail(), mod.getId(), false);
        assertEquals(90.91, fallback.getOverallAccuracy());
        assertEquals("HARD", fallback.getRecommendedDifficulty());
        assertTrue(Boolean.TRUE.equals(fallback.getFallbackUsed()));
        assertEquals("MEDIUM", fallback.getDifficulty());
        assertEquals(m2.getId(), fallback.getProblemId());

        // Solve every remaining question -> module completed, no invalid/fake ID, no crash.
        accept(u, e1, 1);
        accept(u, e2, 1);
        accept(u, m2, 1);
        ModuleRecommendationDTO done = adaptive.getModuleRecommendation(u.getEmail(), mod.getId(), true);
        assertTrue(Boolean.TRUE.equals(done.getModuleCompleted()));
        assertNull(done.getProblemId());
        assertTrue(done.getReason().contains("solved every available question"));
    }
}
