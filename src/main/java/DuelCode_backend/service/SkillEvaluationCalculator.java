package DuelCode_backend.service;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.config.SkillEvaluationProperties;
import DuelCode_backend.dto.SkillRatingDTO;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure sliding-window skill evaluation math (unit-tested in
 * SkillEvaluationCalculatorTest).
 *
 * <p>Model (all values configurable through {@code skills.*}):</p>
 * <ul>
 *   <li><b>Eligibility:</b> official submissions with verdict ACCEPTED,
 *       WRONG_ANSWER, RUNTIME_ERROR, TIME_LIMIT_EXCEEDED or MEMORY_LIMIT_EXCEEDED.
 *       COMPILATION_ERROR, PENDING and INTERNAL_ERROR are excluded from skill
 *       accuracy so compile mistakes are not over-penalized.</li>
 *   <li><b>Per-problem dedup:</b> only the latest eligible attempt per problem
 *       stays in a skill window, so repeated submissions cannot inflate it.</li>
 *   <li><b>Window:</b> per skill, the latest {@code windowSize} (default 20)
 *       deduplicated attempts. The latest {@code recentWindowSize} (default 5)
 *       form the recent window, the rest the historical window.</li>
 *   <li><b>Attempt weight:</b> difficultyWeight (EASY 1.0, MEDIUM 1.5, HARD 2.0)
 *       * recencyWeight where recencyWeight = exp(-lambda * ageDays),
 *       lambda default 0.05.</li>
 *   <li><b>Weighted accuracy</b> = sum(weights of accepted attempts) /
 *       sum(weights of all eligible attempts).</li>
 *   <li><b>Mastery</b> = accuracy * (1 - exp(-n / masteryScale)) * 100,
 *       masteryScale default 6: small samples cannot claim high mastery.</li>
 *   <li><b>Confidence:</b> n &lt; 3 INSUFFICIENT_DATA, &lt; 8 LOW, &lt; 15 MEDIUM,
 *       otherwise HIGH.</li>
 *   <li><b>Trend:</b> with insufficient data -> INSUFFICIENT_DATA; accuracy below
 *       0.50 -> NEEDS_PRACTICE; no historical window -> LEARNING; otherwise
 *       compare recent minus historical weighted accuracy against +/-0.08:
 *       IMPROVING, DECLINING or STABLE.</li>
 * </ul>
 */
@Component
public class SkillEvaluationCalculator {

    /** Canonical skill taxonomy used by DuelCode analytics. */
    public static final List<String> SKILL_TAXONOMY = List.of(
        "Arrays", "Strings", "Hash Maps", "Searching", "Sorting", "Recursion",
        "Mathematics", "Dynamic Programming", "Greedy Algorithms", "Graphs", "Trees",
        "Stacks", "Queues", "Linked Lists", "Two Pointers", "Sliding Window",
        "Binary Search", "Problem Analysis", "Algorithm Optimization"
    );

    /** Verdicts that count as eligible skill attempts. */
    public static final Set<Verdict> ELIGIBLE_VERDICTS = EnumSet.of(
        Verdict.ACCEPTED, Verdict.WRONG_ANSWER, Verdict.RUNTIME_ERROR,
        Verdict.TIME_LIMIT_EXCEEDED, Verdict.MEMORY_LIMIT_EXCEEDED
    );

    private final SkillEvaluationProperties props;

    public SkillEvaluationCalculator(SkillEvaluationProperties props) {
        this.props = props;
    }

    /** One official submission prepared for evaluation. */
    public record AttemptInput(Long problemId,
                               Set<String> skills,
                               Difficulty difficulty,
                               Verdict verdict,
                               Integer passedTestCases,
                               Integer totalTestCases,
                               LocalDateTime submittedAt) {
        public boolean accepted() {
            return verdict == Verdict.ACCEPTED;
        }
    }

    // ------------------------------------------------------------ taxonomy

    /** Maps problem tags + module name to canonical skills (never empty). */
    public Set<String> normalizeSkills(Set<String> tags, String moduleName) {
        Set<String> out = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                String mapped = mapToken(tag);
                if (mapped != null) out.add(mapped);
            }
        }
        if (moduleName != null) {
            String mapped = mapToken(moduleName);
            if (mapped != null) out.add(mapped);
        }
        if (out.isEmpty()) out.add("Problem Analysis");
        return out;
    }

    /** Maps a single tag/module/topic token to a canonical skill, or null. */
    public static String mapToken(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String k = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
        if (k.isEmpty()) return null;
        if (k.contains("binarysearch")) return "Binary Search";
        if (k.contains("slidingwindow")) return "Sliding Window";
        if (k.contains("twopointer")) return "Two Pointers";
        if (k.contains("linkedlist")) return "Linked Lists";
        if (k.contains("dynamicprogramming") || k.equals("dp")) return "Dynamic Programming";
        if (k.contains("hashmap") || k.contains("hashtable") || k.contains("hashing") || k.contains("hashset")) return "Hash Maps";
        if (k.contains("greedy")) return "Greedy Algorithms";
        if (k.contains("graph") || k.equals("bfs") || k.equals("dfs") || k.contains("shortestpath")) return "Graphs";
        if (k.contains("tree") || k.contains("bst")) return "Trees";
        if (k.contains("monotonicstack") || k.contains("stack")) return "Stacks";
        if (k.contains("priorityqueue") || k.contains("deque") || k.contains("queue")) return "Queues";
        if (k.contains("recursion") || k.contains("backtracking")) return "Recursion";
        if (k.contains("math") || k.contains("numbertheory") || k.contains("bitmanipulation") || k.equals("bits")) return "Mathematics";
        if (k.contains("optimization") || k.equals("optimisation")) return "Algorithm Optimization";
        if (k.contains("sort")) return "Sorting";
        if (k.contains("search")) return "Searching";
        if (k.contains("string") || k.contains("anagram") || k.contains("palindrome")) return "Strings";
        if (k.contains("array") || k.contains("matrix") || k.contains("prefixsum") || k.contains("subarray")) return "Arrays";
        if (k.contains("problem") && k.contains("analysis")) return "Problem Analysis";
        return null;
    }

    // -------------------------------------------------------------- weights

    public double difficultyWeight(Difficulty d) {
        if (d == null) return props.getDifficultyWeightEasy();
        return switch (d) {
            case EASY -> props.getDifficultyWeightEasy();
            case MEDIUM -> props.getDifficultyWeightMedium();
            case HARD -> props.getDifficultyWeightHard();
        };
    }

    public double recencyWeight(LocalDateTime submittedAt, LocalDateTime now) {
        double lambda = Math.max(0.0, props.getRecencyLambda());
        if (submittedAt == null || now == null || lambda == 0.0) return 1.0;
        double ageDays = Duration.between(submittedAt, now).toMinutes() / 1440.0;
        if (ageDays < 0) ageDays = 0;
        return Math.exp(-lambda * ageDays);
    }

    public double attemptWeight(AttemptInput a, LocalDateTime now) {
        return difficultyWeight(a.difficulty()) * recencyWeight(a.submittedAt(), now);
    }

    // ----------------------------------------------------------- evaluation

    /** Evaluates every skill that appears in the attempts, in taxonomy order. */
    public List<SkillRatingDTO> calculateAll(List<AttemptInput> attempts, LocalDateTime now) {
        if (attempts == null || attempts.isEmpty()) return List.of();
        Map<String, List<AttemptInput>> bySkill = new LinkedHashMap<>();
        for (AttemptInput a : attempts) {
            if (a == null || a.skills() == null) continue;
            for (String skill : a.skills()) {
                bySkill.computeIfAbsent(skill, k -> new ArrayList<>()).add(a);
            }
        }
        List<SkillRatingDTO> out = new ArrayList<>();
        for (String skill : SKILL_TAXONOMY) {
            if (!bySkill.containsKey(skill)) continue;
            SkillRatingDTO r = calculateSkill(skill, bySkill.get(skill), now);
            if (r != null) out.add(r);
        }
        // Any non-taxonomy skill name (defensive)
        for (Map.Entry<String, List<AttemptInput>> e : bySkill.entrySet()) {
            if (SKILL_TAXONOMY.contains(e.getKey())) continue;
            SkillRatingDTO r = calculateSkill(e.getKey(), e.getValue(), now);
            if (r != null) out.add(r);
        }
        return out;
    }

    /** Sliding-window evaluation for one skill. Returns null when no eligible attempt exists. */
    public SkillRatingDTO calculateSkill(String skill, List<AttemptInput> attempts, LocalDateTime now) {
        if (attempts == null || attempts.isEmpty()) return null;

        // 1) Eligible only, newest first, one latest attempt per problem.
        List<AttemptInput> eligible = attempts.stream()
            .filter(a -> a != null && ELIGIBLE_VERDICTS.contains(a.verdict()))
            .sorted(Comparator.comparing(AttemptInput::submittedAt,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Map<Long, AttemptInput> latestPerProblem = new LinkedHashMap<>();
        for (AttemptInput a : eligible) {
            long key = a.problemId() == null ? -(latestPerProblem.size() + 1L) : a.problemId();
            latestPerProblem.putIfAbsent(key, a);
        }
        if (latestPerProblem.isEmpty()) return null;

        // 2) Window (most recent first).
        int windowSize = Math.max(1, props.getWindowSize());
        List<AttemptInput> window = latestPerProblem.values().stream()
            .limit(windowSize)
            .toList();

        int n = window.size();
        int recentSize = Math.max(1, props.getRecentWindowSize());
        List<AttemptInput> recent = window.subList(0, Math.min(recentSize, n));
        List<AttemptInput> historical = n > recentSize ? window.subList(recentSize, n) : List.of();

        double accuracy = weightedAccuracy(window, now);
        Double recentAccuracy = recent.isEmpty() ? null : weightedAccuracy(recent, now);
        Double historicalAccuracy = historical.isEmpty() ? null : weightedAccuracy(historical, now);

        String confidence;
        if (n < props.getConfidenceLowMin()) confidence = "INSUFFICIENT_DATA";
        else if (n < props.getConfidenceMediumMin()) confidence = "LOW";
        else if (n < props.getConfidenceHighMin()) confidence = "MEDIUM";
        else confidence = "HIGH";

        String trend;
        if (n < props.getConfidenceLowMin()) {
            trend = "INSUFFICIENT_DATA";
        } else if (accuracy < props.getNeedsPracticeAccuracy()) {
            trend = "NEEDS_PRACTICE";
        } else if (historicalAccuracy == null || recentAccuracy == null) {
            trend = "LEARNING";
        } else {
            double delta = recentAccuracy - historicalAccuracy;
            if (delta >= props.getImprovingDelta()) trend = "IMPROVING";
            else if (delta <= -props.getImprovingDelta()) trend = "DECLINING";
            else trend = "STABLE";
        }

        double scale = Math.max(0.1, props.getMasteryScale());
        double evidenceFactor = 1.0 - Math.exp(-n / scale);
        double mastery = clamp(accuracy * evidenceFactor * 100.0, 0.0, 100.0);

        return SkillRatingDTO.builder()
            .skill(skill)
            .accuracy(round2(accuracy * 100.0))
            .mastery(round1(mastery))
            .confidence(confidence)
            .trend(trend)
            .sampleCount(n)
            .recentAccuracy(recentAccuracy == null ? null : round2(recentAccuracy * 100.0))
            .historicalAccuracy(historicalAccuracy == null ? null : round2(historicalAccuracy * 100.0))
            .lastEvaluatedAt(now)
            .build();
    }

    /**
     * Weighted accuracy over a list of eligible attempts. A problem that
     * appears more than once is reduced to its latest attempt before weighting.
     */
    public double weightedAccuracy(List<AttemptInput> attempts, LocalDateTime now) {
        if (attempts == null || attempts.isEmpty()) return 0.0;
        List<AttemptInput> dedup = new ArrayList<>();
        Map<Long, AttemptInput> seen = new LinkedHashMap<>();
        for (AttemptInput a : attempts) {
            long key = a.problemId() == null ? -(seen.size() + 1L) : a.problemId();
            seen.putIfAbsent(key, a);
        }
        dedup.addAll(seen.values());

        double total = 0.0;
        double success = 0.0;
        for (AttemptInput a : dedup) {
            double w = attemptWeight(a, now);
            total += w;
            if (a.accepted()) success += w;
        }
        return total <= 0.0 ? 0.0 : success / total;
    }

    /**
     * Overall recent accuracy (percent) over up to {@code recentWindowSize}
     * latest deduplicated eligible problem attempts. Used for the dashboard's
     * "recent accuracy" metric.
     */
    public Double overallRecentAccuracy(List<AttemptInput> attempts, LocalDateTime now) {
        if (attempts == null || attempts.isEmpty()) return null;
        List<AttemptInput> eligible = attempts.stream()
            .filter(a -> a != null && ELIGIBLE_VERDICTS.contains(a.verdict()))
            .sorted(Comparator.comparing(AttemptInput::submittedAt,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        Map<Long, AttemptInput> latest = new LinkedHashMap<>();
        for (AttemptInput a : eligible) {
            long key = a.problemId() == null ? -(latest.size() + 1L) : a.problemId();
            latest.putIfAbsent(key, a);
        }
        if (latest.isEmpty()) return null;
        int recentSize = Math.max(1, props.getRecentWindowSize());
        List<AttemptInput> recent = latest.values().stream().limit(recentSize).toList();
        long accepted = recent.stream().filter(AttemptInput::accepted).count();
        return round2(accepted * 100.0 / recent.size());
    }

    public static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    public static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
