package DuelCode_backend.service;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.config.SkillEvaluationProperties;
import DuelCode_backend.dto.SkillRatingDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillEvaluationCalculatorTest {

    private SkillEvaluationProperties props;
    private SkillEvaluationCalculator calc;
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 22, 12, 0, 0);

    @BeforeEach
    void setUp() {
        props = new SkillEvaluationProperties();
        calc = new SkillEvaluationCalculator(props);
    }

    private SkillEvaluationCalculator.AttemptInput attempt(long problemId, String skill, Difficulty d,
                                                           Verdict v, int daysAgo) {
        return new SkillEvaluationCalculator.AttemptInput(problemId, Set.of(skill), d, v,
            1, 1, now.minusDays(daysAgo));
    }

    @Test
    void zeroAttemptsProduceNoRatings() {
        assertTrue(calc.calculateAll(List.of(), now).isEmpty());
        assertNull(calc.calculateSkill("Arrays", List.of(), now));
        assertNull(calc.overallRecentAccuracy(List.of(), now));
    }

    @Test
    void oneAttemptIsInsufficientDataAndMasteryIsLow() {
        SkillRatingDTO r = calc.calculateSkill("Arrays",
            List.of(attempt(1, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 0)), now);

        assertNotNull(r);
        assertEquals("Arrays", r.getSkill());
        assertEquals(100.0, r.getAccuracy());
        assertEquals("INSUFFICIENT_DATA", r.getConfidence());
        assertEquals("INSUFFICIENT_DATA", r.getTrend());
        assertEquals(1, r.getSampleCount());
        assertEquals(100.0, r.getRecentAccuracy());
        assertNull(r.getHistoricalAccuracy());
        // 100 * (1 - e^(-1/6)) = 15.35 -> 15.4 (small sample cannot claim mastery)
        assertEquals(15.4, r.getMastery(), 0.15);
    }

    @Test
    void repeatedSubmissionsOfSameProblemAreDeduplicatedToLatest() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = new ArrayList<>();
        // 5 failed attempts on problem 1, then a later accepted attempt on problem 1.
        for (int i = 1; i <= 5; i++) {
            attempts.add(attempt(1, "Arrays", Difficulty.EASY, Verdict.WRONG_ANSWER, 10 - i));
        }
        attempts.add(attempt(1, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 1));

        SkillRatingDTO r = calc.calculateSkill("Arrays", attempts, now);
        assertEquals(1, r.getSampleCount(), "only latest attempt per problem counts");
        assertEquals(100.0, r.getAccuracy());
        assertEquals("INSUFFICIENT_DATA", r.getConfidence());
    }

    @Test
    void onlyFailedAttemptsGiveNeedsPractice() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Strings", Difficulty.EASY, Verdict.WRONG_ANSWER, 5),
            attempt(2, "Strings", Difficulty.EASY, Verdict.RUNTIME_ERROR, 4),
            attempt(3, "Strings", Difficulty.EASY, Verdict.TIME_LIMIT_EXCEEDED, 3));

        SkillRatingDTO r = calc.calculateSkill("Strings", attempts, now);
        assertEquals(0.0, r.getAccuracy());
        assertEquals("LOW", r.getConfidence());
        assertEquals("NEEDS_PRACTICE", r.getTrend());
        assertEquals(3, r.getSampleCount());
    }

    @Test
    void compilationErrorsAreExcludedFromSkillAccuracy() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Sorting", Difficulty.EASY, Verdict.COMPILATION_ERROR, 3),
            attempt(2, "Sorting", Difficulty.EASY, Verdict.ACCEPTED, 2),
            attempt(3, "Sorting", Difficulty.EASY, Verdict.ACCEPTED, 1));

        SkillRatingDTO r = calc.calculateSkill("Sorting", attempts, now);
        assertEquals(2, r.getSampleCount());
        assertEquals(100.0, r.getAccuracy());
    }

    @Test
    void onlySuccessfulAttemptsAreStableWithEnoughHistory() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            attempts.add(attempt(i, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 20 - i));
        }
        SkillRatingDTO r = calc.calculateSkill("Arrays", attempts, now);
        assertEquals(100.0, r.getAccuracy());
        assertEquals("MEDIUM", r.getConfidence());
        assertEquals("STABLE", r.getTrend());
        assertEquals(10, r.getSampleCount());
        assertEquals(100.0, r.getRecentAccuracy());
        assertEquals(100.0, r.getHistoricalAccuracy());
    }

    @Test
    void confidenceThresholdsAreConfigurableAndApplied() {
        assertEquals("INSUFFICIENT_DATA", confidenceFor(2));
        assertEquals("LOW", confidenceFor(3));
        assertEquals("MEDIUM", confidenceFor(8));
        assertEquals("HIGH", confidenceFor(15));
    }

    private String confidenceFor(int n) {
        List<SkillEvaluationCalculator.AttemptInput> attempts = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            attempts.add(attempt(i, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 30 - i));
        }
        return calc.calculateSkill("Arrays", attempts, now).getConfidence();
    }

    @Test
    void multipleSkillsPerProblemAreEachEvaluated() {
        SkillEvaluationCalculator.AttemptInput multi = new SkillEvaluationCalculator.AttemptInput(
            1L, Set.of("Arrays", "Two Pointers"), Difficulty.MEDIUM, Verdict.ACCEPTED, 1, 1, now.minusDays(1));
        List<SkillRatingDTO> ratings = calc.calculateAll(List.of(multi), now);
        assertEquals(2, ratings.size());
        assertEquals(Set.of("Arrays", "Two Pointers"),
            Set.of(ratings.get(0).getSkill(), ratings.get(1).getSkill()));
    }

    @Test
    void oldAttemptsFallOutsideTheWindow() {
        props.setWindowSize(20);
        List<SkillEvaluationCalculator.AttemptInput> attempts = new ArrayList<>();
        // 5 old accepted problems, then 20 newer failed problems.
        for (int i = 1; i <= 5; i++) {
            attempts.add(attempt(i, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 100 - i));
        }
        for (int i = 6; i <= 25; i++) {
            attempts.add(attempt(i, "Arrays", Difficulty.EASY, Verdict.WRONG_ANSWER, 50 - i));
        }
        SkillRatingDTO r = calc.calculateSkill("Arrays", attempts, now);
        assertEquals(20, r.getSampleCount());
        assertEquals(0.0, r.getAccuracy(), "old accepted attempts are outside the 20-attempt window");

        props.setWindowSize(30);
        SkillRatingDTO wider = calc.calculateSkill("Arrays", attempts, now);
        assertEquals(25, wider.getSampleCount());
        assertTrue(wider.getAccuracy() > 0.0);
    }

    @Test
    void recencyWeightMakesOldAcceptedAttemptCountLess() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Graphs", Difficulty.EASY, Verdict.ACCEPTED, 200),
            attempt(2, "Graphs", Difficulty.EASY, Verdict.WRONG_ANSWER, 0));
        double accuracy = calc.calculateSkill("Graphs", attempts, now).getAccuracy();
        // Old weight = exp(-0.05*200) ≈ 0.000045, recent failed weight = 1 → accuracy ≈ 0.0045%
        assertTrue(accuracy < 1.0);
        assertTrue(calc.recencyWeight(now.minusDays(10), now) < calc.recencyWeight(now.minusDays(1), now));
    }

    @Test
    void difficultyWeightGivesHarderAttemptsMoreWeight() {
        assertEquals(1.0, calc.difficultyWeight(Difficulty.EASY));
        assertEquals(1.5, calc.difficultyWeight(Difficulty.MEDIUM));
        assertEquals(2.0, calc.difficultyWeight(Difficulty.HARD));

        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Trees", Difficulty.HARD, Verdict.ACCEPTED, 0),
            attempt(2, "Trees", Difficulty.EASY, Verdict.WRONG_ANSWER, 0));
        // 2.0 / (2.0 + 1.0) = 66.67%
        assertEquals(66.67, calc.calculateSkill("Trees", attempts, now).getAccuracy());
    }

    @Test
    void trendDetectsImprovingAndDeclining() {
        props.setConfidenceLowMin(3);
        props.setRecencyLambda(0.0);
        // historical (older 5): failed; recent (latest 5): accepted -> improving
        List<SkillEvaluationCalculator.AttemptInput> improving = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            improving.add(attempt(i, "Recursion", Difficulty.EASY, Verdict.WRONG_ANSWER, 20 - i));
        }
        for (int i = 6; i <= 10; i++) {
            improving.add(attempt(i, "Recursion", Difficulty.EASY, Verdict.ACCEPTED, 10 - (i - 6)));
        }
        SkillRatingDTO up = calc.calculateSkill("Recursion", improving, now);
        // Equal-sized recent/historical windows with lambda=0 give a weighted accuracy of 50%.
        assertEquals(50.0, up.getAccuracy());
        assertEquals(100.0, up.getRecentAccuracy());
        assertEquals(0.0, up.getHistoricalAccuracy());
        assertEquals("IMPROVING", up.getTrend());

        List<SkillEvaluationCalculator.AttemptInput> declining = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            declining.add(attempt(i, "Recursion", Difficulty.EASY, Verdict.ACCEPTED, 20 - i));
        }
        for (int i = 6; i <= 10; i++) {
            declining.add(attempt(i, "Recursion", Difficulty.EASY, Verdict.WRONG_ANSWER, 10 - (i - 6)));
        }
        SkillRatingDTO down = calc.calculateSkill("Recursion", declining, now);
        assertEquals(50.0, down.getAccuracy());
        assertEquals("DECLINING", down.getTrend());
    }

    @Test
    void overallRecentAccuracyUsesDeduplicatedRecentProblems() {
        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 5),
            attempt(2, "Arrays", Difficulty.EASY, Verdict.WRONG_ANSWER, 4),
            attempt(2, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 1), // latest for problem 2
            attempt(3, "Arrays", Difficulty.EASY, Verdict.WRONG_ANSWER, 2));
        // problems 2 (accepted) and 3 (failed), 1 is historical but still within recent 5 → 2/3 accepted
        assertEquals(66.67, calc.overallRecentAccuracy(attempts, now));
    }

    @Test
    void skillTaxonomyMappingHandlesTagsAndFallback() {
        assertEquals("Hash Maps", SkillEvaluationCalculator.mapToken("hash-map"));
        assertEquals("Dynamic Programming", SkillEvaluationCalculator.mapToken("dp"));
        assertEquals("Binary Search", SkillEvaluationCalculator.mapToken("binary-search"));
        assertEquals("Two Pointers", SkillEvaluationCalculator.mapToken("two pointers"));
        assertEquals("Graphs", SkillEvaluationCalculator.mapToken("graphs"));
        assertEquals("Linked Lists", SkillEvaluationCalculator.mapToken("linked-list"));
        assertEquals(Set.of("Arrays", "Sorting"),
            calc.normalizeSkills(Set.of("arrays", "sorting"), null));
        assertEquals(Set.of("Problem Analysis"), calc.normalizeSkills(Set.of(), null));
        assertEquals(Set.of("Arrays"), calc.normalizeSkills(Set.of("unknown-tag"), "Arrays"));
    }

    @Test
    void mathematicallyDefinedWeightingIsDeterministic() {
        props.setRecencyLambda(0.0);
        props.setDifficultyWeightEasy(1.0);
        props.setDifficultyWeightMedium(2.0);
        props.setDifficultyWeightHard(3.0);
        List<SkillEvaluationCalculator.AttemptInput> attempts = List.of(
            attempt(1, "Arrays", Difficulty.EASY, Verdict.ACCEPTED, 0),
            attempt(2, "Arrays", Difficulty.MEDIUM, Verdict.WRONG_ANSWER, 0),
            attempt(3, "Arrays", Difficulty.HARD, Verdict.ACCEPTED, 0));
        // success weights = 1 + 3 = 4; total = 1 + 2 + 3 = 6 → 66.67%
        assertEquals(66.67, calc.calculateSkill("Arrays", attempts, now).getAccuracy());
    }
}
