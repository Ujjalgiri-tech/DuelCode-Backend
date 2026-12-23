package DuelCode_backend.service;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.config.SkillEvaluationProperties;
import DuelCode_backend.dto.CodingPerformanceDTO;
import DuelCode_backend.dto.SkillOverviewDTO;
import DuelCode_backend.dto.SkillRatingDTO;
import DuelCode_backend.dto.SkillRecommendationDTO;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.CodingSession;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.CodingSessionRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adaptive skill evaluation and analytics service. Every value is calculated
 * from the user's real persisted submissions and coding sessions; nothing is
 * fabricated. Evaluation is recomputed on read, so it always reflects the
 * latest eligible submission without a separate persistence race.
 */
@Service
public class SkillEvaluationService {

    /** Official submissions with a terminal verdict (excludes PENDING / INTERNAL_ERROR). */
    private static final Set<Verdict> OFFICIAL_VERDICTS = EnumSet.of(
        Verdict.ACCEPTED, Verdict.WRONG_ANSWER, Verdict.COMPILATION_ERROR,
        Verdict.RUNTIME_ERROR, Verdict.TIME_LIMIT_EXCEEDED, Verdict.MEMORY_LIMIT_EXCEEDED
    );

    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final CodingSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final SkillEvaluationCalculator calculator;
    private final SkillEvaluationProperties props;

    public SkillEvaluationService(SubmissionRepository submissionRepository,
                                  ProblemRepository problemRepository,
                                  CodingSessionRepository sessionRepository,
                                  UserRepository userRepository,
                                  SkillEvaluationCalculator calculator,
                                  SkillEvaluationProperties props) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.calculator = calculator;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public SkillOverviewDTO overview(String email) {
        return overview(email, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public SkillOverviewDTO overview(String email, LocalDateTime now) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        List<Submission> allSubs = new ArrayList<>(submissionRepository.findByUserId(user.getId()));
        allSubs.sort(Comparator.comparing(Submission::getSubmittedAt,
            Comparator.nullsFirst(LocalDateTime::compareTo)));
        List<Submission> official = allSubs.stream()
            .filter(s -> s.getProblem() != null && s.getVerdict() != null && OFFICIAL_VERDICTS.contains(s.getVerdict()))
            .toList();

        List<SkillEvaluationCalculator.AttemptInput> attempts = official.stream().map(s -> {
            Problem p = s.getProblem();
            Set<String> skills = calculator.normalizeSkills(
                p.getTags(), p.getModule() == null ? null : p.getModule().getName());
            return new SkillEvaluationCalculator.AttemptInput(
                p.getId(), skills, p.getDifficulty(), s.getVerdict(),
                s.getPassedTestCases(), s.getTotalTestCases(), s.getSubmittedAt());
        }).toList();

        List<SkillRatingDTO> skills = calculator.calculateAll(attempts, now);
        CodingPerformanceDTO performance = buildPerformance(allSubs, official, attempts, user, now);
        List<SkillRecommendationDTO> recommendations = buildRecommendations(official, attempts, skills);

        return SkillOverviewDTO.builder()
            .skills(skills)
            .performance(performance)
            .recommendations(recommendations)
            .build();
    }

    @Transactional(readOnly = true)
    public List<SkillRatingDTO> getSkills(String email) {
        return overview(email).getSkills();
    }

    @Transactional(readOnly = true)
    public CodingPerformanceDTO getPerformance(String email) {
        return overview(email).getPerformance();
    }

    @Transactional(readOnly = true)
    public List<SkillRecommendationDTO> getRecommendations(String email) {
        return overview(email).getRecommendations();
    }

    // --------------------------------------------------------- performance

    private CodingPerformanceDTO buildPerformance(List<Submission> allSubs,
                                                  List<Submission> official,
                                                  List<SkillEvaluationCalculator.AttemptInput> attempts,
                                                  User user,
                                                  LocalDateTime now) {
        Set<Long> attemptedProblems = official.stream()
            .map(s -> s.getProblem().getId()).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> solvedProblems = official.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem().getId()).collect(Collectors.toCollection(LinkedHashSet::new));
        long acceptedCount = official.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
        double acceptanceRate = official.isEmpty() ? 0.0 : (acceptedCount * 100.0) / official.size();

        Map<String, Integer> verdictCounts = new LinkedHashMap<>();
        for (Verdict v : Verdict.values()) verdictCounts.put(v.name(), 0);
        for (Submission s : official) verdictCounts.merge(s.getVerdict().name(), 1, Integer::sum);

        List<CodingSession> sessions = sessionRepository.findByUserId(user.getId());
        long totalCodingSeconds = sessions.stream()
            .mapToLong(s -> s.getActiveSeconds() == null ? 0 : s.getActiveSeconds()).sum();
        List<Integer> started = sessions.stream()
            .map(s -> s.getActiveSeconds() == null ? 0 : s.getActiveSeconds())
            .filter(v -> v > 0).toList();
        Double avgActive = started.isEmpty() ? null
            : SkillEvaluationCalculator.round2(started.stream().mapToInt(Integer::intValue).average().orElse(0));
        int totalRuns = sessions.stream().mapToInt(s -> s.getRunCount() == null ? 0 : s.getRunCount()).sum();

        List<Double> acceptedTimes = official.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(Submission::getExecutionTime).filter(Objects::nonNull).toList();
        Double avgExec = acceptedTimes.isEmpty() ? null
            : SkillEvaluationCalculator.round3(acceptedTimes.stream().mapToDouble(Double::doubleValue).average().orElse(0));
        List<Integer> acceptedMem = official.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(Submission::getMemoryUsed).filter(Objects::nonNull).toList();
        Double avgMem = acceptedMem.isEmpty() ? null
            : SkillEvaluationCalculator.round2(acceptedMem.stream().mapToInt(Integer::intValue).average().orElse(0));

        Set<LocalDate> days = official.stream()
            .map(Submission::getSubmittedAt).filter(Objects::nonNull)
            .map(LocalDateTime::toLocalDate).collect(Collectors.toSet());
        int streak = 0;
        LocalDate cursor = LocalDate.now();
        if (!days.contains(cursor)) cursor = cursor.minusDays(1);
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }

        List<CodingPerformanceDTO.DifficultyStat> diffStats = new ArrayList<>();
        for (Difficulty d : Difficulty.values()) {
            List<Submission> ds = official.stream()
                .filter(s -> s.getProblem().getDifficulty() == d).toList();
            long acc = ds.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
            diffStats.add(CodingPerformanceDTO.DifficultyStat.builder()
                .difficulty(d.name())
                .attemptedProblems((int) ds.stream().map(s -> s.getProblem().getId()).distinct().count())
                .solvedProblems((int) ds.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                    .map(s -> s.getProblem().getId()).distinct().count())
                .submissions(ds.size())
                .accepted((int) acc)
                .acceptanceRate(ds.isEmpty() ? 0.0
                    : SkillEvaluationCalculator.round2(acc * 100.0 / ds.size()))
                .build());
        }

        Map<String, List<Submission>> byLang = official.stream()
            .collect(Collectors.groupingBy(s -> s.getProgrammingLanguage() == null
                ? "UNKNOWN" : s.getProgrammingLanguage(),
                LinkedHashMap::new, Collectors.toList()));
        List<CodingPerformanceDTO.LanguageStat> langStats = new ArrayList<>();
        for (Map.Entry<String, List<Submission>> e : byLang.entrySet()) {
            List<Submission> ls = e.getValue();
            long acc = ls.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
            List<Double> times = ls.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                .map(Submission::getExecutionTime).filter(Objects::nonNull).toList();
            List<Integer> mems = ls.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                .map(Submission::getMemoryUsed).filter(Objects::nonNull).toList();
            langStats.add(CodingPerformanceDTO.LanguageStat.builder()
                .language(e.getKey())
                .submissions(ls.size())
                .accepted((int) acc)
                .acceptanceRate(ls.isEmpty() ? 0.0
                    : SkillEvaluationCalculator.round2(acc * 100.0 / ls.size()))
                .avgExecutionTimeSeconds(times.isEmpty() ? null
                    : SkillEvaluationCalculator.round3(times.stream().mapToDouble(Double::doubleValue).average().orElse(0)))
                .avgMemoryUsedKb(mems.isEmpty() ? null
                    : SkillEvaluationCalculator.round2(mems.stream().mapToInt(Integer::intValue).average().orElse(0)))
                .build());
        }
        langStats.sort(Comparator.comparing(CodingPerformanceDTO.LanguageStat::getSubmissions,
            Comparator.nullsLast(Comparator.reverseOrder())));

        return CodingPerformanceDTO.builder()
            .totalProblemsAttempted(attemptedProblems.size())
            .uniqueProblemsSolved(solvedProblems.size())
            .acceptanceRate(SkillEvaluationCalculator.round2(acceptanceRate))
            .recentAccuracy(calculator.overallRecentAccuracy(attempts, now))
            .totalOfficialSubmissions(official.size())
            .acceptedSubmissions((int) acceptedCount)
            .verdictCounts(verdictCounts)
            .totalCodingTimeSeconds(totalCodingSeconds)
            .avgActiveSolvingTimeSeconds(avgActive)
            .totalRunAttempts(totalRuns)
            .avgExecutionTimeSeconds(avgExec)
            .avgMemoryUsedKb(avgMem)
            .activeDays(days.size())
            .currentStreakDays(streak)
            .sessionsTracked(sessions.size())
            .difficultyStats(diffStats)
            .languageStats(langStats)
            .build();
    }

    // ------------------------------------------------------- recommendations

    private List<SkillRecommendationDTO> buildRecommendations(
            List<Submission> official,
            List<SkillEvaluationCalculator.AttemptInput> attempts,
            List<SkillRatingDTO> skills) {
        List<Problem> active = problemRepository.findByActiveTrue();
        if (active.isEmpty()) return List.of();
        Set<Long> solved = official.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem().getId()).collect(Collectors.toSet());
        List<Problem> unsolved = active.stream()
            .filter(p -> !solved.contains(p.getId()))
            .sorted(Comparator.comparing(Problem::getId))
            .toList();
        if (unsolved.isEmpty()) return List.of();

        Map<Long, Set<String>> problemSkills = new LinkedHashMap<>();
        for (Problem p : active) {
            problemSkills.put(p.getId(), calculator.normalizeSkills(
                p.getTags(), p.getModule() == null ? null : p.getModule().getName()));
        }

        List<SkillRecommendationDTO> out = new ArrayList<>();
        Set<Long> usedProblems = new HashSet<>();
        int max = Math.max(1, props.getMaxRecommendations());

        boolean hasEligibleHistory = attempts.stream()
            .anyMatch(a -> a.verdict() != null && SkillEvaluationCalculator.ELIGIBLE_VERDICTS.contains(a.verdict()));

        if (!hasEligibleHistory) {
            Problem pick = unsolved.stream()
                .filter(p -> p.getDifficulty() == Difficulty.EASY)
                .findFirst()
                .orElse(unsolved.get(0));
            String skill = problemSkills.get(pick.getId()).stream()
                .filter(s -> !"Problem Analysis".equals(s)).findFirst().orElse("Problem Analysis");
            out.add(SkillRecommendationDTO.builder()
                .problemId(pick.getId())
                .title(pick.getTitle())
                .difficulty(pick.getDifficulty())
                .skill(skill)
                .mastery(0.0)
                .accuracy(0.0)
                .reason("No eligible skill history yet. Complete this foundational "
                    + pick.getDifficulty() + " question so DuelCode can measure your skills from real submissions.")
                .objective("Build a baseline in " + skill + " before adaptive difficulty starts.")
                .build());
            return out;
        }

        List<SkillRatingDTO> weakest = skills.stream()
            .filter(s -> s.getSampleCount() != null && s.getSampleCount() > 0)
            .sorted(Comparator.comparing(SkillRatingDTO::getMastery, Comparator.nullsFirst(Double::compareTo))
                .thenComparing(SkillRatingDTO::getAccuracy, Comparator.nullsFirst(Double::compareTo))
                .thenComparing(SkillRatingDTO::getSkill))
            .toList();

        for (SkillRatingDTO rating : weakest) {
            if (out.size() >= max) break;
            String skill = rating.getSkill();
            Difficulty target = targetDifficulty(rating);
            Problem pick = unsolved.stream()
                .filter(p -> !usedProblems.contains(p.getId()))
                .filter(p -> problemSkills.getOrDefault(p.getId(), Set.of()).contains(skill))
                .sorted(Comparator
                    .comparingInt((Problem p) -> Math.abs(difficultyOrdinal(p.getDifficulty()) - difficultyOrdinal(target)))
                    .thenComparingInt(p -> difficultyOrdinal(p.getDifficulty()))
                    .thenComparing(Problem::getId))
                .findFirst()
                .orElse(null);
            if (pick == null) continue;
            usedProblems.add(pick.getId());
            out.add(SkillRecommendationDTO.builder()
                .problemId(pick.getId())
                .title(pick.getTitle())
                .difficulty(pick.getDifficulty())
                .skill(skill)
                .mastery(rating.getMastery())
                .accuracy(rating.getAccuracy())
                .reason(String.format(Locale.ROOT,
                    "%s accuracy is %.0f%% (mastery %.0f/100, %s confidence). A %s %s question targets this skill next.",
                    skill, rating.getAccuracy() == null ? 0.0 : rating.getAccuracy(),
                    rating.getMastery() == null ? 0.0 : rating.getMastery(),
                    String.valueOf(rating.getConfidence()).toLowerCase(Locale.ROOT),
                    pick.getDifficulty(), skill))
                .objective("Raise " + skill + " mastery from "
                    + Math.round(rating.getMastery() == null ? 0.0 : rating.getMastery())
                    + " toward " + nextMasteryTarget(rating) + " with targeted practice.")
                .build());
        }

        if (out.isEmpty()) {
            Problem pick = unsolved.stream()
                .filter(p -> p.getDifficulty() == Difficulty.EASY)
                .findFirst().orElse(unsolved.get(0));
            String skill = problemSkills.get(pick.getId()).iterator().next();
            out.add(SkillRecommendationDTO.builder()
                .problemId(pick.getId())
                .title(pick.getTitle())
                .difficulty(pick.getDifficulty())
                .skill(skill)
                .mastery(0.0)
                .accuracy(0.0)
                .reason("Your measured skills are stable. This unsolved " + pick.getDifficulty()
                    + " problem adds variety and tests " + skill + ".")
                .objective("Apply your current skills to a new " + skill + " problem.")
                .build());
        }
        return out;
    }

    private Difficulty targetDifficulty(SkillRatingDTO rating) {
        double mastery = rating.getMastery() == null ? 0.0 : rating.getMastery();
        boolean strongEvidence = "MEDIUM".equals(rating.getConfidence()) || "HIGH".equals(rating.getConfidence());
        if (strongEvidence && mastery >= 70.0) return Difficulty.HARD;
        if (mastery >= 45.0) return Difficulty.MEDIUM;
        return Difficulty.EASY;
    }

    private int nextMasteryTarget(SkillRatingDTO rating) {
        double mastery = rating.getMastery() == null ? 0.0 : rating.getMastery();
        if (mastery >= 70.0) return 85;
        if (mastery >= 45.0) return 70;
        return 45;
    }

    private int difficultyOrdinal(Difficulty d) {
        if (d == null) return 1;
        return switch (d) {
            case EASY -> 1;
            case MEDIUM -> 2;
            case HARD -> 3;
        };
    }

    /** Exposed for future paged analytics; kept small and bounded. */
    @Transactional(readOnly = true)
    public Page<Submission> recentOfficialSubmissions(String email, int limit) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        int size = Math.max(1, Math.min(limit, 100));
        return submissionRepository.findByUserId(user.getId(),
            PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "submittedAt")));
    }
}
