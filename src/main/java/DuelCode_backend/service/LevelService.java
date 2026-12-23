package DuelCode_backend.service;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.model.LevelStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.AssessmentStartDTO;
import DuelCode_backend.dto.LevelDetailDTO;
import DuelCode_backend.dto.LevelMapDTO;
import DuelCode_backend.dto.LevelNodeDTO;
import DuelCode_backend.dto.LearningProfileDTO;
import DuelCode_backend.dto.RecommendationDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.model.UserLevel;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.UserLevelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Personalized learning-path service for /api/levels/**.
 *
 * <p>Level content (titles, objectives, difficulty, XP, skills) comes from the
 * DuelCode level catalog below. Progression is stored per user in the existing
 * {@code user_levels} table and is always validated on the backend:
 * <ul>
 *   <li>every user gets the 10 level rows created lazily (existing rows are
 *       never deleted or overwritten),</li>
 *   <li>Level 1 is AVAILABLE for a new user; each next level LOCKED,</li>
 *   <li>a level becomes IN_PROGRESS when started or attempted,</li>
 *   <li>ACCEPTED submissions on the level's assigned question mark it
 *       COMPLETED/MASTERED and unlock the next level,</li>
 *   <li>locked levels cannot be started or run through the API.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class LevelService {

    public static final int TOTAL_LEVELS = 10;

    private final UserLevelRepository userLevelRepository;
    private final ProblemRepository problemRepository;
    private final AdaptiveLearningService learningService;

    /** Static level catalog (original DuelCode content). */
    public record LevelDefinition(
        int number, String title, String description, Difficulty difficulty, int xpReward,
        String moduleName, List<String> objectives, List<String> skills) {}

    private static final List<LevelDefinition> CATALOG = List.of(
        new LevelDefinition(1, "Coding Initiation",
            "Begin your journey with foundational problem solving and discover your starting level.",
            Difficulty.EASY, 100, "Arrays",
            List.of("Read input and produce exact output", "Break a problem into simple steps", "Submit and read a judge verdict"),
            List.of("Basic syntax", "Input/output", "Problem reading")),
        new LevelDefinition(2, "Variables and Data Types",
            "Work with numbers, characters and text using the right data types.",
            Difficulty.EASY, 150, "Strings",
            List.of("Choose suitable data types", "Manipulate strings safely", "Handle edge cases in input"),
            List.of("Variables", "Type conversion", "String basics")),
        new LevelDefinition(3, "Conditional Logic",
            "Make decisions in code with comparisons and branching.",
            Difficulty.EASY, 200, "Searching",
            List.of("Use if/else and switch logic", "Combine conditions with boolean operators", "Test boundary conditions"),
            List.of("Boolean logic", "Comparisons", "Branching")),
        new LevelDefinition(4, "Loops and Iterations",
            "Repeat work efficiently with loops and iteration patterns.",
            Difficulty.EASY, 250, "Sorting",
            List.of("Write controlled loops", "Avoid off-by-one errors", "Trace loop state"),
            List.of("For and while loops", "Counters", "Traversal")),
        new LevelDefinition(5, "Functions and Methods",
            "Structure code into reusable, testable functions.",
            Difficulty.MEDIUM, 300, "Recursion",
            List.of("Design small reusable functions", "Pass and return values correctly", "Reason about scope"),
            List.of("Functions", "Parameters", "Return values")),
        new LevelDefinition(6, "Arrays and Strings",
            "Solve problems over sequences with indexing and two-pointer techniques.",
            Difficulty.MEDIUM, 350, "Two Pointers",
            List.of("Traverse arrays and strings", "Apply two-pointer patterns", "Keep solutions linear when possible"),
            List.of("Arrays", "Strings", "Two pointers")),
        new LevelDefinition(7, "Searching and Sorting",
            "Find values quickly and organise data with classic algorithms.",
            Difficulty.MEDIUM, 400, "Sliding Window",
            List.of("Apply binary search correctly", "Choose sorting strategies", "Analyse time and space cost"),
            List.of("Binary search", "Sorting", "Complexity analysis")),
        new LevelDefinition(8, "Recursion",
            "Break problems into smaller instances and manage call stacks.",
            Difficulty.MEDIUM, 450, "Stack",
            List.of("Identify recursive subproblems", "Define base and recursive cases", "Convert simple recursion to iteration"),
            List.of("Recursion tree", "Base cases", "Call stack")),
        new LevelDefinition(9, "Data Structures",
            "Use linked structures, stacks, queues, trees and graphs to model data.",
            Difficulty.HARD, 500, "Binary Trees",
            List.of("Pick the right data structure", "Traverse trees and graphs", "Combine structures with algorithms"),
            List.of("Linked lists", "Stacks and queues", "Trees and graphs")),
        new LevelDefinition(10, "Algorithm Mastery",
            "Combine techniques to solve challenging optimization problems.",
            Difficulty.HARD, 600, "Dynamic Programming",
            List.of("Model states and transitions", "Optimise with dynamic programming", "Explain solution trade-offs"),
            List.of("Dynamic programming", "Greedy algorithms", "Optimization"))
    );

    public static Optional<LevelDefinition> definition(int number) {
        return CATALOG.stream().filter(d -> d.number() == number).findFirst();
    }

    public static List<LevelDefinition> catalog() {
        return CATALOG;
    }

    // ------------------------------------------------------------------ API

    @Transactional
    public LevelMapDTO getMap(String email) {
        User user = learningService.requireUser(email);
        List<UserLevel> levels = ensureLevels(user);
        reconcileStatuses(levels);

        LearningProfileDTO profile = learningService.getProfile(email);

        LevelMapDTO map = new LevelMapDTO();
        map.setUserId(user.getId());
        map.setOverallLevel(profile != null && profile.getOverallLevel() != null
            ? profile.getOverallLevel().name() : "BEGINNER");
        map.setOverallSkillScore(profile != null && profile.getOverallSkillScore() != null
            ? profile.getOverallSkillScore() : 0.0);
        List<LevelNodeDTO> nodes = new ArrayList<>();
        for (UserLevel ul : levels) {
            LevelDefinition def = definition(ul.getLevelNumber()).orElse(null);
            LevelNodeDTO node = new LevelNodeDTO();
            node.setLevelNumber(ul.getLevelNumber());
            node.setDifficulty(parseDifficulty(ul.getDifficulty(), def));
            node.setStatus(parseStatus(ul.getLevelStatus()));
            node.setQuestionId(ul.getQuestion() != null ? ul.getQuestion().getId() : null);
            node.setRecommendationReason(ul.getRecommendationReason());
            node.setScore(ul.getScore());
            node.setXpEarned(ul.getXpEarned());
            node.setAssignedAt(ul.getAssignedAt());
            node.setCompletedAt(ul.getCompletedAt());
            if (def != null) {
                node.setTitle(def.title());
                node.setDescription(def.description());
                node.setLearningObjectives(def.objectives());
                node.setRequiredSkills(def.skills());
                node.setXpReward(def.xpReward());
                node.setModuleName(def.moduleName());
                node.setAvailableChallenges(countChallenges(def));
            }
            node.setStars(starsFor(ul));
            nodes.add(node);
        }
        nodes.sort(Comparator.comparing(LevelNodeDTO::getLevelNumber));
        map.setLevels(nodes);

        UserLevel current = levels.stream()
            .filter(l -> "AVAILABLE".equalsIgnoreCase(l.getLevelStatus())
                || "IN_PROGRESS".equalsIgnoreCase(l.getLevelStatus()))
            .min(Comparator.comparing(UserLevel::getLevelNumber))
            .orElse(null);
        if (current != null) {
            map.setCurrentLevelNumber(current.getLevelNumber());
            map.setCurrentStatus(current.getLevelStatus());
        } else if (!levels.isEmpty()) {
            UserLevel last = levels.get(levels.size() - 1);
            map.setCurrentLevelNumber(last.getLevelNumber());
            map.setCurrentStatus(last.getLevelStatus());
        }
        return map;
    }

    @Transactional
    public LevelDetailDTO getDetail(String email, int levelNumber) {
        User user = learningService.requireUser(email);
        LevelDefinition def = definition(levelNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));
        List<UserLevel> levels = ensureLevels(user);
        reconcileStatuses(levels);
        UserLevel ul = levels.stream().filter(l -> l.getLevelNumber() == levelNumber).findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));
        return toDetail(ul, def, levels);
    }

    @Transactional
    public LevelDetailDTO startLevel(String email, int levelNumber) {
        User user = learningService.requireUser(email);
        LevelDefinition def = definition(levelNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));
        List<UserLevel> levels = ensureLevels(user);
        reconcileStatuses(levels);
        UserLevel ul = levels.stream().filter(l -> l.getLevelNumber() == levelNumber).findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));

        if ("LOCKED".equalsIgnoreCase(ul.getLevelStatus())) {
            throw new InvalidRequestException(unlockRequirement(levelNumber, levels));
        }
        if (!isCompletedStatus(ul.getLevelStatus())) {
            if (levelNumber == 1 && ul.getQuestion() == null) {
                // Use the existing initial-assessment engine for first-time users.
                try {
                    AssessmentStartDTO started = learningService.startAssessment(email);
                    RecommendationDTO rec = started != null ? started.getRecommendation() : null;
                    if (rec != null && rec.getProblemId() != null) {
                        problemRepository.findById(rec.getProblemId()).ifPresent(ul::setQuestion);
                    }
                } catch (Exception ignored) {
                    // Fall back to the catalog picker below.
                }
            }
            if (ul.getQuestion() == null) {
                Set<Long> used = usedProblemIds(levels);
                Problem picked = pickProblem(def, used);
                ul.setQuestion(picked);
            }
            if ("AVAILABLE".equalsIgnoreCase(ul.getLevelStatus())) {
                ul.setLevelStatus("IN_PROGRESS");
            }
            ul.setAssignedAt(ul.getAssignedAt() == null ? LocalDateTime.now() : ul.getAssignedAt());
            userLevelRepository.save(ul);
        }
        return toDetail(ul, def, levels);
    }

    @Transactional
    public LevelDetailDTO getCurrent(String email) {
        User user = learningService.requireUser(email);
        List<UserLevel> levels = ensureLevels(user);
        reconcileStatuses(levels);
        UserLevel current = levels.stream()
            .filter(l -> "AVAILABLE".equalsIgnoreCase(l.getLevelStatus())
                || "IN_PROGRESS".equalsIgnoreCase(l.getLevelStatus()))
            .min(Comparator.comparing(UserLevel::getLevelNumber))
            .orElse(null);
        if (current == null) {
            LevelDetailDTO empty = new LevelDetailDTO();
            empty.setStatus(LevelStatus.LOCKED);
            return empty;
        }
        LevelDefinition def = definition(current.getLevelNumber()).orElse(null);
        return toDetail(current, def, levels);
    }

    /**
     * Called after a submission is evaluated. Accepted verdicts complete the
     * matching level and unlock the next one; other verdicts mark it IN_PROGRESS.
     * Failures here must never invalidate the submission result.
     */
    @Transactional
    public void evaluateSubmission(Submission submission) {
        if (submission == null || submission.getUser() == null || submission.getProblem() == null) {
            return;
        }
        if (submission.getExecutionStatus() != ExecutionStatus.COMPLETED) {
            return;
        }
        User user = submission.getUser();
        List<UserLevel> levels = ensureLevels(user);
        UserLevel matched = levels.stream()
            .filter(l -> l.getQuestion() != null && Objects.equals(l.getQuestion().getId(), submission.getProblem().getId()))
            .min(Comparator.comparing(UserLevel::getLevelNumber))
            .orElse(null);
        if (matched == null) {
            return;
        }

        boolean accepted = submission.getVerdict() == Verdict.ACCEPTED;
        if (!accepted) {
            if ("AVAILABLE".equalsIgnoreCase(matched.getLevelStatus())) {
                matched.setLevelStatus("IN_PROGRESS");
                userLevelRepository.save(matched);
            }
            return;
        }

        if (isCompletedStatus(matched.getLevelStatus())) {
            return;
        }
        int total = submission.getTotalTestCases() == null ? 0 : submission.getTotalTestCases();
        int passed = submission.getPassedTestCases() == null ? 0 : submission.getPassedTestCases();
        double score = total > 0 ? (passed * 100.0) / total : 100.0;
        score = Math.round(score * 100.0) / 100.0;

        LevelDefinition def = definition(matched.getLevelNumber()).orElse(null);
        matched.setScore(score);
        matched.setLevelStatus(score >= 95.0 ? "MASTERED" : "COMPLETED");
        matched.setXpEarned(def != null ? def.xpReward() : 100);
        matched.setCompletedAt(LocalDateTime.now());
        userLevelRepository.save(matched);

        int nextNumber = matched.getLevelNumber() + 1;
        levels.stream().filter(l -> l.getLevelNumber() == nextNumber).findFirst().ifPresent(next -> {
            if ("LOCKED".equalsIgnoreCase(next.getLevelStatus())) {
                next.setLevelStatus("AVAILABLE");
                next.setRecommendationReason("Unlocked by completing Level " + matched.getLevelNumber());
                userLevelRepository.save(next);
            }
        });
    }

    /** Validates the level is accessible before run/submit operations. */
    @Transactional(readOnly = true)
    public UserLevel requireAccessibleLevel(String email, int levelNumber) {
        User user = learningService.requireUser(email);
        UserLevel ul = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), levelNumber)
            .orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));
        if ("LOCKED".equalsIgnoreCase(ul.getLevelStatus())) {
            throw new InvalidRequestException("Level " + levelNumber + " is locked. Complete previous levels first.");
        }
        return ul;
    }

    // -------------------------------------------------------------- helpers

    private List<UserLevel> ensureLevels(User user) {
        List<UserLevel> existing = new ArrayList<>(userLevelRepository.findByUserIdOrderByLevelNumberAsc(user.getId()));
        boolean changed = false;
        Set<Integer> have = new HashSet<>();
        for (UserLevel ul : existing) {
            have.add(ul.getLevelNumber());
        }
        Set<Long> used = usedProblemIds(existing);
        for (LevelDefinition def : CATALOG) {
            if (have.contains(def.number())) {
                continue;
            }
            Problem picked = pickProblem(def, used);
            if (picked != null) {
                used.add(picked.getId());
            }
            UserLevel created = UserLevel.builder()
                .user(user)
                .levelNumber(def.number())
                .difficulty(def.difficulty().name())
                .levelStatus(def.number() == 1 ? "AVAILABLE" : "LOCKED")
                .question(picked)
                .recommendationReason(def.number() == 1
                    ? "Start here to begin your DuelCode journey"
                    : "Complete Level " + (def.number() - 1) + " to unlock")
                .assignedAt(LocalDateTime.now())
                .xpEarned(0)
                .score(0.0)
                .build();
            existing.add(userLevelRepository.save(created));
            changed = true;
        }
        existing.sort(Comparator.comparing(UserLevel::getLevelNumber));
        if (changed) {
            // Reload no-op; rows are already managed/saved.
        }
        return existing;
    }

    private void reconcileStatuses(List<UserLevel> levels) {
        boolean prevCompleted = false;
        for (UserLevel ul : levels) {
            String status = ul.getLevelStatus() == null ? "LOCKED" : ul.getLevelStatus().toUpperCase();
            String normalized;
            if (isCompletedStatus(status)) {
                normalized = status;
            } else if (ul.getLevelNumber() == 1 || prevCompleted) {
                normalized = "IN_PROGRESS".equals(status) ? "IN_PROGRESS" : "AVAILABLE";
            } else {
                normalized = "LOCKED";
            }
            if (!normalized.equals(status)) {
                ul.setLevelStatus(normalized);
                userLevelRepository.save(ul);
            }
            prevCompleted = isCompletedStatus(normalized);
        }
    }

    private LevelDetailDTO toDetail(UserLevel ul, LevelDefinition def, List<UserLevel> allLevels) {
        LevelDetailDTO detail = new LevelDetailDTO();
        detail.setLevelNumber(ul.getLevelNumber());
        detail.setDifficulty(parseDifficulty(ul.getDifficulty(), def));
        detail.setStatus(parseStatus(ul.getLevelStatus()));
        detail.setQuestionId(ul.getQuestion() != null ? ul.getQuestion().getId() : null);
        detail.setRecommendationReason(ul.getRecommendationReason());
        detail.setScore(ul.getScore());
        detail.setXpEarned(ul.getXpEarned());
        detail.setAssignedAt(ul.getAssignedAt());
        detail.setCompletedAt(ul.getCompletedAt());
        detail.setStars(starsFor(ul));
        if (def != null) {
            detail.setTitle(def.title());
            detail.setDescription(def.description());
            detail.setLearningObjectives(def.objectives());
            detail.setRequiredSkills(def.skills());
            detail.setXpReward(def.xpReward());
            detail.setModuleName(def.moduleName());
            detail.setAvailableChallenges(countChallenges(def));
        }
        if (ul.getQuestion() != null) {
            Problem q = ul.getQuestion();
            detail.setQuestionTitle(q.getTitle());
            detail.setQuestionDifficulty(q.getDifficulty());
            if (q.getModule() != null) {
                detail.setQuestionModuleName(q.getModule().getName());
            }
        }
        if ("LOCKED".equalsIgnoreCase(ul.getLevelStatus())) {
            detail.setUnlockRequirement(unlockRequirement(ul.getLevelNumber(), allLevels));
        }
        LevelDefinition next = definition(ul.getLevelNumber() + 1).orElse(null);
        if (next != null) {
            detail.setNextLevelNumber(next.number());
            detail.setNextLevelTitle(next.title());
        }
        return detail;
    }

    private String unlockRequirement(int levelNumber, List<UserLevel> levels) {
        if (levelNumber <= 1) {
            return "This level is locked.";
        }
        int prev = levelNumber - 1;
        String prevTitle = definition(prev).map(LevelDefinition::title).orElse("Level " + prev);
        boolean prevDone = levels.stream().anyMatch(l -> l.getLevelNumber() == prev && isCompletedStatus(l.getLevelStatus()));
        return prevDone
            ? "Level " + levelNumber + " is being unlocked."
            : "Complete Level " + prev + ": " + prevTitle + " to unlock this level.";
    }

    private Set<Long> usedProblemIds(List<UserLevel> levels) {
        Set<Long> ids = new HashSet<>();
        for (UserLevel ul : levels) {
            if (ul.getQuestion() != null) {
                ids.add(ul.getQuestion().getId());
            }
        }
        return ids;
    }

    private Problem pickProblem(LevelDefinition def, Set<Long> used) {
        List<Problem> active = problemRepository.findByActiveTrue();
        if (active.isEmpty()) {
            return null;
        }
        List<Problem> candidates = active.stream()
            .filter(p -> def.difficulty() == p.getDifficulty())
            .filter(p -> moduleMatches(p, def.moduleName()))
            .filter(p -> !used.contains(p.getId()))
            .sorted(Comparator.comparing(Problem::getId))
            .toList();
        if (candidates.isEmpty()) {
            candidates = active.stream()
                .filter(p -> def.difficulty() == p.getDifficulty())
                .filter(p -> !used.contains(p.getId()))
                .sorted(Comparator.comparing(Problem::getId))
                .toList();
        }
        if (candidates.isEmpty()) {
            candidates = active.stream()
                .filter(p -> !used.contains(p.getId()))
                .sorted(Comparator.comparing(Problem::getId))
                .toList();
        }
        if (candidates.isEmpty()) {
            candidates = active.stream().sorted(Comparator.comparing(Problem::getId)).toList();
        }
        return candidates.isEmpty() ? null : candidates.get(0);
    }

    private int countChallenges(LevelDefinition def) {
        List<Problem> active = problemRepository.findByActiveTrue();
        long exact = active.stream()
            .filter(p -> def.difficulty() == p.getDifficulty())
            .filter(p -> moduleMatches(p, def.moduleName()))
            .count();
        if (exact > 0) {
            return (int) exact;
        }
        return (int) active.stream().filter(p -> def.difficulty() == p.getDifficulty()).count();
    }

    private boolean moduleMatches(Problem p, String moduleName) {
        return p.getModule() != null && p.getModule().getName() != null
            && p.getModule().getName().equalsIgnoreCase(moduleName);
    }

    private Difficulty parseDifficulty(String raw, LevelDefinition def) {
        if (raw != null) {
            try {
                return Difficulty.valueOf(raw.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // fall through
            }
        }
        return def != null ? def.difficulty() : Difficulty.EASY;
    }

    private LevelStatus parseStatus(String raw) {
        if (raw != null) {
            try {
                return LevelStatus.valueOf(raw.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // fall through
            }
        }
        return LevelStatus.LOCKED;
    }

    private boolean isCompletedStatus(String status) {
        return "COMPLETED".equalsIgnoreCase(status) || "MASTERED".equalsIgnoreCase(status);
    }

    private int starsFor(UserLevel ul) {
        if (!isCompletedStatus(ul.getLevelStatus())) {
            return 0;
        }
        if ("MASTERED".equalsIgnoreCase(ul.getLevelStatus())) {
            return 3;
        }
        double score = ul.getScore() == null ? 0.0 : ul.getScore();
        if (score >= 90.0) return 3;
        if (score >= 70.0) return 2;
        return 1;
    }
}
