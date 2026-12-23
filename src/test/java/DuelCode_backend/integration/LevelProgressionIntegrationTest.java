package DuelCode_backend.integration;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.LevelDetailDTO;
import DuelCode_backend.dto.LevelMapDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.LevelStatus;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.model.UserLevel;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserLevelRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.LevelService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies the personalized level path on H2: lazy per-user rows, backend
 * lock enforcement, and accepted submissions unlocking the next level.
 */
@SpringBootTest
class LevelProgressionIntegrationTest {

    @Autowired LevelService levelService;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired UserLevelRepository userLevelRepository;
    @MockBean JavaMailSender javaMailSender;

    @Test
    void progressionIsPersonalizedAndValidatedByBackend() {
        Role role = roleRepository.findByName("ROLE_USER")
            .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        User user = userRepository.save(User.builder()
            .email("lvl-" + System.nanoTime() + "@example.com")
            .username("lvl" + System.nanoTime())
            .roles(new HashSet<>(Set.of(role)))
            .build());
        Problem problem = problemRepository.save(Problem.builder()
            .title("LevelQ-" + System.nanoTime())
            .description("d")
            .difficulty(Difficulty.EASY)
            .timeLimit(2)
            .memoryLimit(256)
            .build());

        String email = user.getEmail();

        LevelMapDTO map = levelService.getMap(email);
        assertEquals(10, map.getLevels().size());
        assertEquals(LevelStatus.AVAILABLE, map.getLevels().get(0).getStatus());
        map.getLevels().subList(1, 10).forEach(n -> assertEquals(LevelStatus.LOCKED, n.getStatus()));
        assertEquals(1, map.getCurrentLevelNumber());
        assertNotNull(map.getLevels().get(0).getTitle());
        assertFalse(map.getLevels().get(0).getLearningObjectives().isEmpty());
        assertTrue(map.getLevels().get(0).getXpReward() > 0);

        // Locked levels cannot be started or accessed.
        assertThrows(InvalidRequestException.class, () -> levelService.startLevel(email, 2));
        assertThrows(InvalidRequestException.class, () -> levelService.requireAccessibleLevel(email, 2));
        assertThrows(Exception.class, () -> levelService.startLevel(email, 99));

        LevelDetailDTO started = levelService.startLevel(email, 1);
        assertEquals(LevelStatus.IN_PROGRESS, started.getStatus());
        assertNotNull(started.getQuestionId());
        assertEquals("Level 2 is locked. Complete previous levels first.",
            assertThrows(InvalidRequestException.class, () -> levelService.requireAccessibleLevel(email, 2)).getMessage());

        // Bind level 1 to our problem for deterministic submission evaluation.
        UserLevel level1 = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), 1).orElseThrow();
        level1.setQuestion(problem);
        userLevelRepository.save(level1);

        // Non-accepted verdict keeps the level IN_PROGRESS and does not unlock level 2.
        Submission wrong = Submission.builder()
            .user(user).problem(problem)
            .executionStatus(ExecutionStatus.COMPLETED).verdict(Verdict.WRONG_ANSWER)
            .totalTestCases(2).passedTestCases(0)
            .build();
        levelService.evaluateSubmission(wrong);
        assertEquals("IN_PROGRESS", userLevelRepository.findByUserIdAndLevelNumber(user.getId(), 1).orElseThrow().getLevelStatus());
        assertEquals("LOCKED", userLevelRepository.findByUserIdAndLevelNumber(user.getId(), 2).orElseThrow().getLevelStatus());

        // Accepted verdict completes level 1, awards XP/stars, unlocks level 2.
        Submission accepted = Submission.builder()
            .user(user).problem(problem)
            .executionStatus(ExecutionStatus.COMPLETED).verdict(Verdict.ACCEPTED)
            .totalTestCases(2).passedTestCases(2)
            .build();
        levelService.evaluateSubmission(accepted);

        UserLevel done = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), 1).orElseThrow();
        assertEquals("MASTERED", done.getLevelStatus());
        assertEquals(100, done.getXpEarned());
        assertNotNull(done.getCompletedAt());

        LevelDetailDTO unlocked = levelService.getDetail(email, 2);
        assertEquals(LevelStatus.AVAILABLE, unlocked.getStatus());
        assertNull(unlocked.getUnlockRequirement());

        LevelMapDTO nextMap = levelService.getMap(email);
        assertEquals(LevelStatus.MASTERED, nextMap.getLevels().get(0).getStatus());
        assertEquals(3, nextMap.getLevels().get(0).getStars());
        assertEquals(100, nextMap.getLevels().get(0).getXpEarned());
        assertEquals(LevelStatus.AVAILABLE, nextMap.getLevels().get(1).getStatus());
        assertEquals(2, nextMap.getCurrentLevelNumber());
        assertEquals(LevelStatus.LOCKED, nextMap.getLevels().get(2).getStatus());

        // Existing rows are preserved on later reads (no duplicates).
        assertEquals(10, userLevelRepository.findByUserIdOrderByLevelNumberAsc(user.getId()).size());
    }
}
