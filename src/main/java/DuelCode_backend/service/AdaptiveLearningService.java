package DuelCode_backend.service;

import DuelCode_backend.Enum.*;
import DuelCode_backend.config.AdaptiveLearningProperties;
import DuelCode_backend.dto.*;
import DuelCode_backend.exception.AdaptiveEngineException;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.*;
import DuelCode_backend.model.Module;
import DuelCode_backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Adaptive learning engine (transparent, deterministic, rule-based â€” NOT a
 * trained ML model; see docs/adaptive-learning.md for the Python decision).
 *
 * Every input is a real Judge0-evaluated Submission row already persisted by
 * SubmissionProcessor (verdict, passed/total test cases, execution time,
 * memory, compilation output). The engine:
 *  1. snapshots each completed submission as a LearningAttempt (idempotent),
 *  2. recomputes UserSkillProfile + per-module TopicSkill aggregates,
 *  3. derives the overall LearningLevel from the weighted skill score,
 *     capped by evidence requirements so one lucky submission cannot jump
 *     a user to EXPERT,
 *  4. as an initial assessment, walks a new user through EASY-first questions
 *     adjusting difficulty from their actual answers ('assessmentQuestionCount'
 *     completed attempts, then the profile is marked assessment-complete),
 *  5. otherwise picks the next question by weighted candidate scoring over
 *     topic need (weakest / unexplored / efficiency-focus), difficulty fit
 *     for the measured level and recent form, and novelty (solved problems
 *     are excluded; repeatedly-failed problems are deprioritised, never
 *     endlessly re-served).
 *
 * All thresholds/weights come from AdaptiveLearningProperties.
 * Execution-time comparisons use the problem's configured time limit ratio
 * only â€” no Big-O complexity is inferred from Judge0 wall-clock time.
 */
@Service
@RequiredArgsConstructor
public class AdaptiveLearningService {

    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;
    private final ModuleRepository moduleRepository;
    private final SubmissionRepository submissionRepository;
    private final UserSkillProfileRepository profileRepository;
    private final TopicSkillRepository topicSkillRepository;
    private final LearningSessionRepository sessionRepository;
    private final LearningAttemptRepository attemptRepository;
    private final QuestionRecommendationRepository recommendationRepository;
    private final ModuleLearningSessionRepository moduleSessionRepository;
    private final AdaptiveLearningProperties props;
    private final PythonAdaptiveLearningClient pythonAdaptiveLearningClient;

    private static final Set<Verdict> COMPLETED_VERDICTS = EnumSet.of(
        Verdict.ACCEPTED, Verdict.WRONG_ANSWER, Verdict.COMPILATION_ERROR,
        Verdict.RUNTIME_ERROR, Verdict.TIME_LIMIT_EXCEEDED, Verdict.MEMORY_LIMIT_EXCEEDED);

    /** Same evaluated set the Python engine counts for accuracy. */
    private static final Set<Verdict> EVALUATED_VERDICTS = EnumSet.of(
        Verdict.ACCEPTED, Verdict.WRONG_ANSWER, Verdict.COMPILATION_ERROR,
        Verdict.RUNTIME_ERROR, Verdict.TIME_LIMIT_EXCEEDED, Verdict.MEMORY_LIMIT_EXCEEDED,
        Verdict.PRESENTATION_ERROR);

    // ------------------------------------------------------------------ users

    public User requireUser(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private boolean isCompleted(Submission s) {
        return s.getVerdict() != null && COMPLETED_VERDICTS.contains(s.getVerdict());
    }

    private double testAccuracy(Submission s) {
        int total = s.getTotalTestCases() == null ? 0 : s.getTotalTestCases();
        int passed = s.getPassedTestCases() == null ? 0 : s.getPassedTestCases();
        if (total <= 0) return s.getVerdict() == Verdict.ACCEPTED ? 1.0 : 0.0;
        return (double) passed / total;
    }

    private Double timeRatio(Submission s) {
        if (s.getExecutionTime() == null || s.getProblem() == null) return null;
        Integer limit = s.getProblem().getTimeLimit();
        if (limit == null || limit <= 0) return null;
        return s.getExecutionTime() / limit;
    }

    public List<Submission> userSubmissions(Long userId) {
        return submissionRepository.findByUserId(userId).stream()
            .sorted(Comparator.comparing(Submission::getSubmittedAt,
                Comparator.nullsFirst(LocalDateTime::compareTo)))
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------- recompute

    /**
     * Idempotently rebuilds attempts, profile and topic skills from the
     * user's Judge0 submissions. Safe to call on every read: existing
     * submissions are never modified, only derived rows are (re)created.
     */
    @Transactional
    public UserSkillProfile recompute(User user) {
        List<Submission> subs = userSubmissions(user.getId());

        // 1) LearningAttempt snapshots (attempt number per problem, in order).
        Map<Long, Integer> attemptsPerProblem = new HashMap<>();
        for (Submission s : subs) {
            if (!isCompleted(s) || s.getProblem() == null) continue;
            int n = attemptsPerProblem.merge(s.getProblem().getId(), 1, Integer::sum);
            if (!attemptRepository.existsBySubmissionId(s.getId())) {
                attemptRepository.save(LearningAttempt.builder()
                    .user(user)
                    .problem(s.getProblem())
                    .submission(s)
                    .session(attributeSession(user, s))
                    .accuracy(testAccuracy(s))
                    .attempts(n)
                    .executionTime(s.getExecutionTime())
                    .memoryUsed(s.getMemoryUsed())
                    .verdict(s.getVerdict())
                    .createdAt(s.getSubmittedAt() != null ? s.getSubmittedAt() : LocalDateTime.now())
                    .build());
            }
        }

        // 2) Recommendation lifecycle from judged submissions (generic and module-scoped).
        for (Submission s : subs) {
            if (!isCompleted(s) || s.getProblem() == null) continue;
            recommendationRepository
                .findByUserIdAndProblemIdAndStatusOrderByCreatedAtDesc(
                    user.getId(), s.getProblem().getId(), RecommendationStatus.PENDING)
                .forEach(r -> {
                    if (s.getVerdict() == Verdict.ACCEPTED) {
                        r.setStatus(RecommendationStatus.COMPLETED);
                        r.setCompletedAt(LocalDateTime.now());
                    } else {
                        r.setStatus(RecommendationStatus.ATTEMPTED);
                    }
                    recommendationRepository.save(r);
                });
        }

        // 3) Aggregates over completed submissions only (PENDING/INTERNAL excluded).
        List<Submission> done = subs.stream().filter(this::isCompleted).collect(Collectors.toList());
        long accepted = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
        long ce = done.stream().filter(s -> s.getVerdict() == Verdict.COMPILATION_ERROR).count();
        long re = done.stream().filter(s -> s.getVerdict() == Verdict.RUNTIME_ERROR
            || s.getVerdict() == Verdict.TIME_LIMIT_EXCEEDED
            || s.getVerdict() == Verdict.MEMORY_LIMIT_EXCEEDED).count();
        long passedTests = done.stream().mapToLong(s -> s.getPassedTestCases() == null ? 0 : s.getPassedTestCases()).sum();
        long totalTests = done.stream().mapToLong(s -> s.getTotalTestCases() == null ? 0 : s.getTotalTestCases()).sum();
        double testCaseAccuracy = totalTests > 0 ? (double) passedTests / totalTests : 0.0;
        double acceptRate = done.isEmpty() ? 0.0 : (double) accepted / done.size();
        double errorRate = done.isEmpty() ? 0.0 : (double) (ce + re) / done.size();

        Set<Long> solvedIds = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem().getId()).collect(Collectors.toSet());
        long hardSolved = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED
                && s.getProblem().getDifficulty() == Difficulty.HARD)
            .map(s -> s.getProblem().getId()).distinct().count();
        double difficultyComponent = solvedIds.isEmpty() ? 0.0 : done.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .collect(Collectors.groupingBy(s -> s.getProblem().getId()))
            .keySet().stream()
            .mapToInt(pid -> done.stream()
                .filter(s -> s.getVerdict() == Verdict.ACCEPTED && s.getProblem().getId().equals(pid))
                .findFirst().map(s -> difficultyOrdinal(s.getProblem().getDifficulty())).orElse(1))
            .average().orElse(0.0) / 3.0;

        double score = clamp(
            props.getWeightTestCaseAccuracy() * testCaseAccuracy
            + props.getWeightAcceptanceRate() * acceptRate
            + props.getWeightDifficultySolved() * difficultyComponent
            + props.getWeightErrorAvoidance() * (1.0 - errorRate));

        LearningLevel level = levelFor(score, done.size(), (int) hardSolved);

        UserSkillProfile profile = profileRepository.findByUserId(user.getId())
            .orElseGet(() -> UserSkillProfile.builder().user(user).build());
        profile.setOverallLevel(level);
        profile.setOverallAccuracy(acceptRate);
        profile.setTestCaseAccuracy(testCaseAccuracy);
        profile.setOverallSkillScore(round2(score));
        profile.setTotalSubmissions(subs.size());
        profile.setCompletedSubmissions(done.size());
        profile.setAcceptedSubmissions((int) accepted);
        profile.setProblemsSolved(solvedIds.size());
        profile.setCompilationErrors(ce);
        profile.setRuntimeErrors(re);
        profile.setAvgExecutionTime(avg(done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(Submission::getExecutionTime).filter(Objects::nonNull).collect(Collectors.toList())));
        profile.setAvgMemoryUsed(avgDouble(done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(Submission::getMemoryUsed).filter(Objects::nonNull).collect(Collectors.toList())));

        // Assessment completion: enough attempts attributed to the session.
        LearningSession assessment = sessionRepository
            .findByUserIdAndAssessmentTypeAndSessionStatus(user.getId(),
                AssessmentType.INITIAL_ASSESSMENT, LearningSessionStatus.ACTIVE)
            .orElse(null);
        if (assessment != null) {
            long inSession = attemptRepository.countBySessionId(assessment.getId());
            if (inSession >= props.getAssessmentQuestionCount()) {
                assessment.setSessionStatus(LearningSessionStatus.COMPLETED);
                assessment.setCompletedAt(LocalDateTime.now());
                sessionRepository.save(assessment);
                profile.setAssessmentCompleted(true);
            }
        } else if (sessionRepository.existsByUserIdAndAssessmentType(user.getId(), AssessmentType.INITIAL_ASSESSMENT)) {
            profile.setAssessmentCompleted(true);
        }
        profile = profileRepository.save(profile);

        // 4) Topic skills (rebuilt wholesale from submissions; <= #modules rows).
        topicSkillRepository.deleteByUserId(user.getId());
        topicSkillRepository.flush();
        Map<Long, List<Submission>> byModule = done.stream()
            .filter(s -> s.getProblem().getModule() != null)
            .collect(Collectors.groupingBy(s -> s.getProblem().getModule().getId()));
        for (Map.Entry<Long, List<Submission>> e : byModule.entrySet()) {
            List<Submission> ms = e.getValue();
            Module module = ms.get(0).getProblem().getModule();
            long mAccepted = ms.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
            long mPassed = ms.stream().mapToLong(s -> s.getPassedTestCases() == null ? 0 : s.getPassedTestCases()).sum();
            long mTotal = ms.stream().mapToLong(s -> s.getTotalTestCases() == null ? 0 : s.getTotalTestCases()).sum();
            double mTestAcc = mTotal > 0 ? (double) mPassed / mTotal : 0.0;
            double mAccept = ms.isEmpty() ? 0.0 : (double) mAccepted / ms.size();
            long mCe = ms.stream().filter(s -> s.getVerdict() == Verdict.COMPILATION_ERROR).count();
            long mRe = ms.stream().filter(s -> s.getVerdict() == Verdict.RUNTIME_ERROR
                || s.getVerdict() == Verdict.TIME_LIMIT_EXCEEDED
                || s.getVerdict() == Verdict.MEMORY_LIMIT_EXCEEDED).count();
            long mErr = ms.isEmpty() ? 0 : mCe + mRe;
            double mErrRate = ms.isEmpty() ? 0.0 : (double) mErr / ms.size();
            Set<Long> mSolved = ms.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                .map(s -> s.getProblem().getId()).collect(Collectors.toSet());
            Set<Long> mAttempted = ms.stream().map(s -> s.getProblem().getId()).collect(Collectors.toSet());
            double mDiff = mSolved.isEmpty() ? 0.0 : ms.stream()
                .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                .collect(Collectors.groupingBy(s -> s.getProblem().getId()))
                .keySet().stream()
                .mapToInt(pid -> ms.stream()
                    .filter(s -> s.getVerdict() == Verdict.ACCEPTED && s.getProblem().getId().equals(pid))
                    .findFirst().map(s -> difficultyOrdinal(s.getProblem().getDifficulty())).orElse(1))
                .average().orElse(0.0) / 3.0;
            double mScore = clamp(
                props.getWeightTestCaseAccuracy() * mTestAcc
                + props.getWeightAcceptanceRate() * mAccept
                + props.getWeightDifficultySolved() * mDiff
                + props.getWeightErrorAvoidance() * (1.0 - mErrRate));
            topicSkillRepository.save(TopicSkill.builder()
                .user(user)
                .module(module)
                .skillScore(round2(mScore))
                .accuracy(mAccept)
                .currentLevel(TopicSkill.levelName(mScore))
                .questionsAttempted(mAttempted.size())
                .questionsSolved(mSolved.size())
                .totalSubmissions(ms.size())
                .compilationErrors(mCe)
                .runtimeErrors(mRe)
                .avgExecutionTime(avg(ms.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                    .map(Submission::getExecutionTime).filter(Objects::nonNull).collect(Collectors.toList())))
                .avgMemoryUsed(avgDouble(ms.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                    .map(Submission::getMemoryUsed).filter(Objects::nonNull).collect(Collectors.toList())))
                .build());
        }
        return profile;
    }

    private LearningSession attributeSession(User user, Submission s) {
        if (s.getProblem() == null) return null;
        Optional<QuestionRecommendation> pending = recommendationRepository
            .findByUserIdAndProblemIdAndStatusOrderByCreatedAtDesc(
                user.getId(), s.getProblem().getId(), RecommendationStatus.PENDING)
            .stream().filter(r -> r.getSession() != null).findFirst();
        if (pending.isPresent()) return pending.get().getSession();
        LearningSession active = sessionRepository
            .findFirstByUserIdAndSessionStatusOrderByStartedAtDesc(user.getId(), LearningSessionStatus.ACTIVE)
            .orElse(null);
        if (active != null && s.getSubmittedAt() != null && active.getStartedAt() != null
                && !s.getSubmittedAt().isBefore(active.getStartedAt())) {
            return active;
        }
        return null;
    }

    /** Entry point called by SubmissionProcessor after Judge0 results persist. */
    @Transactional
    public void recordSubmission(Submission submission) {
        if (submission == null || submission.getUser() == null || submission.getProblem() == null) return;
        if (!isCompleted(submission)) return; // PENDING/INTERNAL carry no user signal
        // The caller may pass a detached submission whose user/problem are lazy
        // proxies from a closed session. Resolve managed entities by id inside
        // this transaction before touching associations.
        Long userId = submission.getUser().getId();
        Long problemId = submission.getProblem().getId();
        User user = userId == null ? null : userRepository.findById(userId).orElse(null);
        Problem problem = problemId == null ? null : problemRepository.findById(problemId).orElse(null);
        if (user == null || problem == null) return;
        recompute(user);
        // Official ACCEPTED unlocks the session; a failed official submission clears
        // a Run-only unlock so Next stays locked until a correct attempt succeeds.
        if (problem.getModule() != null) {
            moduleSessionRepository.findByUserIdAndModuleIdForUpdate(
                    user.getId(), problem.getModule().getId())
                .filter(s -> s.getCurrentProblem() != null
                    && s.getCurrentProblem().getId().equals(problem.getId()))
                .filter(s -> submission.getSubmittedAt() == null
                    || s.getCurrentAssignedAt() == null
                    || !submission.getSubmittedAt().isBefore(s.getCurrentAssignedAt()))
                .ifPresent(s -> {
                    if (submission.getVerdict() == Verdict.ACCEPTED) {
                        if (!s.isCurrentAccepted()) {
                            s.setCurrentAccepted(true);
                            s.setCurrentRunVerified(false);
                            moduleSessionRepository.save(s);
                        }
                    } else if (s.isCurrentRunVerified() && !s.isCurrentAccepted()) {
                        s.setCurrentRunVerified(false);
                        moduleSessionRepository.save(s);
                    }
                });
        }
    }

    // --------------------------------------------------------------- scoring

    static double clamp(double v) { return Math.max(0.0, Math.min(100.0, v)); }
    static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    static int difficultyOrdinal(Difficulty d) {
        if (d == null) return 1;
        return switch (d) { case EASY -> 1; case MEDIUM -> 2; case HARD -> 3; };
    }

    static Difficulty difficultyByOrdinal(int o) {
        return switch (Math.max(1, Math.min(3, o))) { case 1 -> Difficulty.EASY; case 2 -> Difficulty.MEDIUM; default -> Difficulty.HARD; };
    }

    /** Level from score, but evidence-capped: thin history cannot claim high levels. */
    LearningLevel levelFor(double score, int completedSubmissions, int distinctHardSolved) {
        LearningLevel level;
        if (score >= props.getLevelExpertMinScore()) level = LearningLevel.EXPERT;
        else if (score >= props.getLevelAdvancedMinScore()) level = LearningLevel.ADVANCED;
        else if (score >= props.getLevelIntermediateMinScore()) level = LearningLevel.INTERMEDIATE;
        else if (score >= props.getLevelBasicMinScore()) level = LearningLevel.BASIC;
        else level = LearningLevel.BEGINNER;

        if (completedSubmissions < props.getMinSubmissionsForLevel()) return LearningLevel.BEGINNER;
        if (level == LearningLevel.EXPERT
                && (distinctHardSolved < props.getMinHardSolvedForExpert()
                    || completedSubmissions < props.getMinSubmissionsForExpert())) {
            return LearningLevel.ADVANCED;
        }
        if ((level == LearningLevel.ADVANCED || level == LearningLevel.EXPERT)
                && completedSubmissions < props.getMinSubmissionsForAdvanced()) {
            return LearningLevel.INTERMEDIATE;
        }
        return level;
    }

    // ---------------------------------------------------------------- reads

    @Transactional
    public LearningProfileDTO getProfile(String email) {
        User user = requireUser(email);
        return LearningProfileDTO.from(recompute(user));
    }

    @Transactional
    public List<TopicSkillDTO> getTopics(String email) {
        User user = requireUser(email);
        recompute(user);
        Map<Long, TopicSkill> byModule = topicSkillRepository.findByUserId(user.getId()).stream()
            .collect(Collectors.toMap(t -> t.getModule().getId(), t -> t, (a, b) -> a));
        List<TopicSkillDTO> out = new ArrayList<>();
        for (Module m : moduleRepository.findAll()) {
            TopicSkill t = byModule.get(m.getId());
            if (t != null) {
                out.add(TopicSkillDTO.from(t));
            } else {
                out.add(TopicSkillDTO.builder()
                    .moduleId(m.getId()).moduleName(m.getName())
                    .skillScore(0.0).accuracy(0.0).testCaseAccuracy(0.0)
                    .currentLevel(LearningLevel.BEGINNER.name())
                    .questionsAttempted(0).questionsSolved(0).totalSubmissions(0)
                    .compilationErrors(0L).runtimeErrors(0L)
                    .build());
            }
        }
        out.sort(Comparator.comparing(TopicSkillDTO::getSkillScore, Comparator.nullsLast(Double::compareTo)));
        return out;
    }

    @Transactional
    public ProgressDTO getProgress(String email) {
        User user = requireUser(email);
        UserSkillProfile profile = recompute(user);
        List<Submission> subs = userSubmissions(user.getId());
        List<Submission> done = subs.stream().filter(this::isCompleted).collect(Collectors.toList());

        List<TopicSkillDTO> topics = getTopicsInternal(user);
        List<TopicSkillDTO> attempted = topics.stream()
            .filter(t -> t.getQuestionsAttempted() != null && t.getQuestionsAttempted() > 0)
            .collect(Collectors.toList());
        List<TopicSkillDTO> weakest = attempted.stream()
            .sorted(Comparator.comparing(TopicSkillDTO::getSkillScore, Comparator.nullsLast(Double::compareTo)))
            .limit(5).collect(Collectors.toList());
        List<TopicSkillDTO> strongest = attempted.stream()
            .sorted(Comparator.comparing(TopicSkillDTO::getSkillScore, Comparator.nullsLast(Double::compareTo)).reversed())
            .limit(5).collect(Collectors.toList());

        // Difficulty stats
        List<ProgressDTO.DifficultyStat> diffStats = new ArrayList<>();
        for (Difficulty d : Difficulty.values()) {
            List<Submission> ds = done.stream().filter(s -> s.getProblem().getDifficulty() == d).collect(Collectors.toList());
            long acc = ds.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
            long passed = ds.stream().mapToLong(s -> s.getPassedTestCases() == null ? 0 : s.getPassedTestCases()).sum();
            long tot = ds.stream().mapToLong(s -> s.getTotalTestCases() == null ? 0 : s.getTotalTestCases()).sum();
            diffStats.add(ProgressDTO.DifficultyStat.builder()
                .difficulty(d.name())
                .totalSubmissions(ds.size())
                .completedSubmissions(ds.size())
                .acceptedSubmissions(acc)
                .distinctSolved(ds.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
                    .map(s -> s.getProblem().getId()).distinct().count())
                .accuracy(ds.isEmpty() ? 0.0 : (double) acc / ds.size())
                .testCaseAccuracy(tot > 0 ? (double) passed / tot : 0.0)
                .build());
        }

        // Streak + active days
        Set<LocalDate> days = done.stream().map(s -> s.getSubmittedAt().toLocalDate()).collect(Collectors.toSet());
        int streak = 0;
        LocalDate cursor = LocalDate.now();
        if (!days.contains(cursor)) cursor = cursor.minusDays(1);
        while (days.contains(cursor)) { streak++; cursor = cursor.minusDays(1); }

        // Timeline (per day, ascending)
        Map<LocalDate, List<Submission>> byDay = done.stream()
            .collect(Collectors.groupingBy(s -> s.getSubmittedAt().toLocalDate(), TreeMap::new, Collectors.toList()));
        List<ProgressDTO.TimelinePoint> timeline = new ArrayList<>();
        for (Map.Entry<LocalDate, List<Submission>> e : byDay.entrySet()) {
            long acc = e.getValue().stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
            List<Double> ratios = e.getValue().stream().map(this::timeRatio).filter(Objects::nonNull).collect(Collectors.toList());
            timeline.add(ProgressDTO.TimelinePoint.builder()
                .date(e.getKey().toString())
                .submissions(e.getValue().size())
                .accepted(acc)
                .solved(acc)
                .accuracy(e.getValue().isEmpty() ? 0.0 : (double) acc / e.getValue().size())
                .avgExecutionTime(avg(e.getValue().stream().map(Submission::getExecutionTime)
                    .filter(Objects::nonNull).collect(Collectors.toList())))
                .avgTimeRatio(ratios.isEmpty() ? null : round2(ratios.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)))
                .build());
        }

        List<Double> acceptedRatios = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(this::timeRatio).filter(Objects::nonNull).collect(Collectors.toList());

        List<ProgressDTO.RecentSubmission> recent = subs.stream()
            .sorted(Comparator.comparing(Submission::getSubmittedAt, Comparator.nullsLast(LocalDateTime::compareTo)).reversed())
            .limit(10)
            .map(s -> ProgressDTO.RecentSubmission.builder()
                .submissionId(s.getId())
                .problemId(s.getProblem() == null ? null : s.getProblem().getId())
                .problemTitle(s.getProblem() == null ? null : s.getProblem().getTitle())
                .moduleName(s.getProblem() == null || s.getProblem().getModule() == null ? null : s.getProblem().getModule().getName())
                .difficulty(s.getProblem() == null ? null : String.valueOf(s.getProblem().getDifficulty()))
                .verdict(s.getVerdict() == null ? null : s.getVerdict().name())
                .programmingLanguage(s.getProgrammingLanguage())
                .passedTestCases(s.getPassedTestCases())
                .totalTestCases(s.getTotalTestCases())
                .executionTime(s.getExecutionTime())
                .memoryUsed(s.getMemoryUsed())
                .submittedAt(s.getSubmittedAt() == null ? null : s.getSubmittedAt().toString())
                .build())
            .collect(Collectors.toList());

        return ProgressDTO.builder()
            .profile(LearningProfileDTO.from(profile))
            .topics(topics)
            .weakestTopics(weakest)
            .strongestTopics(strongest)
            .difficultyStats(diffStats)
            .currentStreakDays(streak)
            .activeDays(days.size())
            .compilationErrors(done.stream().filter(s -> s.getVerdict() == Verdict.COMPILATION_ERROR).count())
            .runtimeErrors(done.stream().filter(s -> s.getVerdict() == Verdict.RUNTIME_ERROR).count())
            .wrongAnswers(done.stream().filter(s -> s.getVerdict() == Verdict.WRONG_ANSWER).count())
            .timeLimitExceeded(done.stream().filter(s -> s.getVerdict() == Verdict.TIME_LIMIT_EXCEEDED).count())
            .memoryLimitExceeded(done.stream().filter(s -> s.getVerdict() == Verdict.MEMORY_LIMIT_EXCEEDED).count())
            .avgTimeRatioAccepted(acceptedRatios.isEmpty() ? null
                : round2(acceptedRatios.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)))
            .timeline(timeline)
            .recentSubmissions(recent)
            .build();
    }

    private List<TopicSkillDTO> getTopicsInternal(User user) {
        Map<Long, TopicSkill> byModule = topicSkillRepository.findByUserId(user.getId()).stream()
            .collect(Collectors.toMap(t -> t.getModule().getId(), t -> t, (a, b) -> a));
        List<TopicSkillDTO> out = new ArrayList<>();
        for (Module m : moduleRepository.findAll()) {
            TopicSkill t = byModule.get(m.getId());
            if (t != null) out.add(TopicSkillDTO.from(t));
            else out.add(TopicSkillDTO.builder()
                .moduleId(m.getId()).moduleName(m.getName()).skillScore(0.0).accuracy(0.0)
                .currentLevel(LearningLevel.BEGINNER.name()).questionsAttempted(0)
                .questionsSolved(0).totalSubmissions(0).compilationErrors(0L).runtimeErrors(0L).build());
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<LearningAttemptDTO> getHistory(String email, int limit) {
        User user = requireUser(email);
        int n = Math.max(1, Math.min(limit <= 0 ? 20 : limit, 100));
        return attemptRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, n))
            .stream().map(LearningAttemptDTO::from).collect(Collectors.toList());
    }

    // ------------------------------------------------------- recommendations

    @Transactional
    public AssessmentStartDTO startAssessment(String email) {
        User user = requireUser(email);
        UserSkillProfile profile = recompute(user);
        LearningSession session = sessionRepository
            .findByUserIdAndAssessmentTypeAndSessionStatus(user.getId(),
                AssessmentType.INITIAL_ASSESSMENT, LearningSessionStatus.ACTIVE)
            .orElseGet(() -> {
                LearningSession s = LearningSession.builder()
                    .user(user)
                    .assessmentType(AssessmentType.INITIAL_ASSESSMENT)
                    .sessionStatus(LearningSessionStatus.ACTIVE)
                    .startedAt(LocalDateTime.now())
                    .build();
                return sessionRepository.save(s);
            });
        RecommendationDTO rec = nextInternal(user, session, profile);
        return AssessmentStartDTO.builder()
            .session(sessionDto(session))
            .recommendation(rec)
            .profile(LearningProfileDTO.from(profile))
            .build();
    }

    @Transactional
    public RecommendationDTO nextRecommendation(String email) {
        User user = requireUser(email);
        UserSkillProfile profile = recompute(user);
        Optional<LearningSession> assessment = sessionRepository
            .findByUserIdAndAssessmentTypeAndSessionStatus(user.getId(),
                AssessmentType.INITIAL_ASSESSMENT, LearningSessionStatus.ACTIVE);
        if (assessment.isPresent()) {
            return nextInternal(user, assessment.get(), profile);
        }
        LearningSession session = sessionRepository
            .findFirstByUserIdAndSessionStatusOrderByStartedAtDesc(user.getId(), LearningSessionStatus.ACTIVE)
            .orElseGet(() -> sessionRepository.save(LearningSession.builder()
                .user(user)
                .assessmentType(AssessmentType.ADAPTIVE_LEARNING)
                .sessionStatus(LearningSessionStatus.ACTIVE)
                .startedAt(LocalDateTime.now())
                .build()));
        return nextInternal(user, session, profile);
    }

    private RecommendationDTO nextInternal(User user, LearningSession session, UserSkillProfile profile) {
        // Stable: an existing PENDING recommendation for this session is returned as-is.
        Optional<QuestionRecommendation> pending = recommendationRepository
            .findTopByUserIdAndModuleIdIsNullAndStatusOrderByCreatedAtDesc(user.getId(), RecommendationStatus.PENDING);
        if (pending.isPresent()) {
            QuestionRecommendation r = pending.get();
            boolean assessmentMode = session.getAssessmentType() == AssessmentType.INITIAL_ASSESSMENT;
            long inSession = session.getId() == null ? 0 : attemptRepository.countBySessionId(session.getId());
            return RecommendationDTO.from(r, session.getAssessmentType(),
                assessmentMode ? (int) inSession + 1 : null,
                assessmentMode ? props.getAssessmentQuestionCount() : null, assessmentMode);
        }
        QuestionRecommendation created = generate(user, session, profile);
        if (created == null) return null;
        boolean assessmentMode = session.getAssessmentType() == AssessmentType.INITIAL_ASSESSMENT;
        long inSession = attemptRepository.countBySessionId(session.getId());
        return RecommendationDTO.from(created, session.getAssessmentType(),
            assessmentMode ? (int) inSession + 1 : null,
            assessmentMode ? props.getAssessmentQuestionCount() : null, assessmentMode);
    }

    @Transactional
    public RecommendationDTO skipRecommendation(String email, Long recommendationId) {
        User user = requireUser(email);
        QuestionRecommendation target;
        if (recommendationId != null) {
            target = recommendationRepository.findById(recommendationId)
                .orElseThrow(() -> new ResourceNotFoundException("Recommendation not found: " + recommendationId));
            if (!target.getUser().getId().equals(user.getId())) {
                throw new InvalidRequestException("Recommendation does not belong to the current user");
            }
        } else {
            target = recommendationRepository
                .findTopByUserIdAndModuleIdIsNullAndStatusOrderByCreatedAtDesc(user.getId(), RecommendationStatus.PENDING)
                .orElse(null);
        }
        if (target != null && target.getStatus() == RecommendationStatus.PENDING) {
            target.setStatus(RecommendationStatus.SKIPPED);
            recommendationRepository.save(target);
        }
        return nextRecommendation(email);
    }

    private LearningSessionDTO sessionDto(LearningSession s) {
        long attempts = s.getId() == null ? 0 : attemptRepository.countBySessionId(s.getId());
        int target = s.getAssessmentType() == AssessmentType.INITIAL_ASSESSMENT
            ? props.getAssessmentQuestionCount() : 0;
        return LearningSessionDTO.from(s, attempts, target);
    }

    @Transactional(readOnly = true)
    public LearningSessionDTO getActiveSession(String email) {
        User user = requireUser(email);
        return sessionRepository.findFirstByUserIdAndSessionStatusOrderByStartedAtDesc(
                user.getId(), LearningSessionStatus.ACTIVE)
            .map(s -> sessionDto(s)).orElse(null);
    }

    // ------------------------------------------- module-scoped Python adaptive

    private final Map<String, Object> moduleRecommendationLocks = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Module-scoped recommendation path. Python receives only this user's
     * evaluated attempts for this module and that module's active questions,
     * computes overall/recent accuracy and difficulty (below 40 EASY,
     * 40-80 MEDIUM, above 80 HARD), and selects one real unsolved question.
     * Java validates the returned ID and persists the recommendation.
     */
    public record ModuleEngineDecision(Map<String, Object> decision, Problem chosen) {}

    /**
     * Runs the existing Python engine for one user + one module. Java validates
     * any chosen problem against the module's active unsolved questions.
     */
    @Transactional
    public ModuleEngineDecision evaluateModuleEngine(User user, Module module, Long lastRecommendedProblemId) {
        return evaluateModuleEngine(user, module, lastRecommendedProblemId, null);
    }

    /**
     * Runs the Python engine for one user + module and optionally excludes the
     * current question from the next selection.
     */
    @Transactional
    public ModuleEngineDecision evaluateModuleEngine(User user, Module module, Long lastRecommendedProblemId,
                                                    Long excludedProblemId) {
        recompute(user);
        Long moduleId = module.getId();
        List<Problem> active = problemRepository.findByModuleId(moduleId).stream()
            .filter(p -> Boolean.TRUE.equals(p.getActive()))
            .sorted(Comparator.comparing(Problem::getId))
            .collect(Collectors.toList());
        List<Submission> moduleSubs = userSubmissions(user.getId()).stream()
            .filter(s -> s.getProblem() != null && s.getProblem().getModule() != null
                && moduleId.equals(s.getProblem().getModule().getId()))
            .collect(Collectors.toList());
        Set<Long> solved = moduleSubs.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem().getId()).collect(Collectors.toSet());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("module_name", module.getName());
        payload.put("recent_window_size", pythonAdaptiveLearningClient.getRecentWindowSize());
        payload.put("sliding_window_min_attempts", pythonAdaptiveLearningClient.getSlidingWindowMinAttempts());
        if (lastRecommendedProblemId != null) payload.put("last_recommended_problem_id", lastRecommendedProblemId);
        if (excludedProblemId != null) payload.put("excluded_problem_ids", List.of(excludedProblemId));
        List<Map<String, Object>> attempts = new ArrayList<>();
        for (Submission s : moduleSubs) {
            if (s.getVerdict() == null || !EVALUATED_VERDICTS.contains(s.getVerdict())) continue;
            Map<String, Object> a = new LinkedHashMap<>();
            a.put("problem_id", s.getProblem().getId());
            a.put("verdict", s.getVerdict().name());
            if (s.getSubmittedAt() != null) a.put("submitted_at", s.getSubmittedAt().toString());
            attempts.add(a);
        }
        payload.put("attempts", attempts);
        List<Map<String, Object>> candidates = new ArrayList<>();
        for (Problem p : active) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("problem_id", p.getId());
            c.put("title", p.getTitle());
            c.put("difficulty", p.getDifficulty() == null ? "EASY" : p.getDifficulty().name());
            c.put("solved", solved.contains(p.getId()));
            candidates.add(c);
        }
        payload.put("candidates", candidates);

        Map<String, Object> decision = pythonAdaptiveLearningClient.decide(payload);
        Long chosenId = asLong(decision.get("selected_problem_id"));
        String pySelectedDifficulty = asString(decision.get("selected_difficulty"));
        Problem chosen = null;
        if (chosenId != null) {
            chosen = active.stream().filter(p -> p.getId().equals(chosenId)).findFirst()
                .orElseThrow(() -> new AdaptiveEngineException("Python engine chose a question outside the module"));
            if (solved.contains(chosen.getId())) {
                throw new AdaptiveEngineException("Python engine chose an already-solved question");
            }
            if (excludedProblemId != null && excludedProblemId.equals(chosen.getId())) {
                throw new AdaptiveEngineException("Python engine chose an excluded current question");
            }
            if (pySelectedDifficulty != null && chosen.getDifficulty() != null
                    && !chosen.getDifficulty().name().equalsIgnoreCase(pySelectedDifficulty)) {
                throw new AdaptiveEngineException("Python engine difficulty did not match the question");
            }
        }
        return new ModuleEngineDecision(decision, chosen);
    }

    @Transactional
    public ModuleRecommendationDTO getModuleRecommendation(String email, Long moduleId, boolean refresh) {
        if (moduleId == null) throw new InvalidRequestException("Module id is required");
        User user = requireUser(email);
        Module module = moduleRepository.findById(moduleId)
            .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));
        Object lock = moduleRecommendationLocks.computeIfAbsent("module-rec:" + user.getId() + ":" + moduleId, k -> new Object());
        synchronized (lock) {
            recompute(user);
            Optional<QuestionRecommendation> pendingOpt = recommendationRepository
                .findTopByUserIdAndModuleIdAndStatusOrderByCreatedAtDesc(
                    user.getId(), moduleId, RecommendationStatus.PENDING);
            Long pendingProblemId = pendingOpt.map(r -> r.getProblem() == null ? null : r.getProblem().getId()).orElse(null);
            Long lastRecommended = (refresh || pendingOpt.isEmpty()) ? pendingProblemId : null;

            ModuleEngineDecision result = evaluateModuleEngine(user, module, lastRecommended);
            Map<String, Object> decision = result.decision();
            Problem chosen = result.chosen();
            Long chosenId = chosen == null ? null : chosen.getId();
            String pySelectedDifficulty = asString(decision.get("selected_difficulty"));

            // When an unrefreshed PENDING recommendation is still the engine's pick, keep it stable.
            if (pendingOpt.isPresent() && !refresh && pendingProblemId != null && pendingProblemId.equals(chosenId)) {
                Problem existing = chosen;
                QuestionRecommendation rec = pendingOpt.get();
                if (existing != null && existing.getDifficulty() != null
                        && existing.getDifficulty().name().equalsIgnoreCase(pySelectedDifficulty)) {
                    return buildModuleDto(module, decision, existing, rec);
                }
            }

            supersedeModulePending(user.getId(), moduleId);
            if (chosen == null) {
                // Module completed or no active questions: no fake ID is persisted.
                return buildModuleDto(module, decision, null, null);
            }
            String reason = asString(decision.get("reason"));
            if (reason == null || reason.isBlank()) reason = "Selected from your measured performance in " + module.getName() + ".";

            LearningSession activeSession = sessionRepository
                .findFirstByUserIdAndSessionStatusOrderByStartedAtDesc(user.getId(), LearningSessionStatus.ACTIVE)
                .orElse(null);
            QuestionRecommendation saved = recommendationRepository.save(QuestionRecommendation.builder()
                .user(user)
                .problem(chosen)
                .session(activeSession)
                .moduleId(moduleId)
                .recommendationReason(reason)
                .recommendationScore(asDouble(decision.get("overall_accuracy")))
                .skillBeingEvaluated(module.getName())
                .difficulty(chosen.getDifficulty())
                .status(RecommendationStatus.PENDING)
                .build());
            return buildModuleDto(module, decision, chosen, saved);
        }
    }

    private void supersedeModulePending(Long userId, Long moduleId) {
        recommendationRepository.findByUserIdAndModuleIdAndStatus(userId, moduleId, RecommendationStatus.PENDING)
            .forEach(old -> { old.setStatus(RecommendationStatus.SUPERSEDED); recommendationRepository.save(old); });
    }

    private ModuleRecommendationDTO buildModuleDto(Module module, Map<String, Object> decision,
                                                   Problem problem, QuestionRecommendation rec) {
        ModuleMetadata.Meta meta = ModuleMetadata.forModule(module.getName(), module.getDescription());
        String reason = rec != null && rec.getRecommendationReason() != null && !rec.getRecommendationReason().isBlank()
            ? rec.getRecommendationReason() : asString(decision.get("reason"));
        return ModuleRecommendationDTO.builder()
            .moduleId(module.getId())
            .moduleName(module.getName())
            .moduleDisplayName(meta.displayName())
            .moduleDescription(meta.description())
            .engine(asString(decision.get("engine")))
            .overallAccuracy(asDouble(decision.get("overall_accuracy")))
            .recentAccuracy(asDouble(decision.get("recent_accuracy")))
            .recentWindowSize(asInt(decision.get("recent_window_size")))
            .attemptsInWindow(asInt(decision.get("attempts_in_window")))
            .acceptedInWindow(asInt(decision.get("accepted_in_window")))
            .evaluatedAttempts(asInt(decision.get("evaluated_attempts")))
            .acceptedAttempts(asInt(decision.get("accepted_attempts")))
            .recommendedDifficulty(asString(decision.get("recommended_difficulty")))
            .difficultyBasis(asString(decision.get("difficulty_basis")))
            .difficultyMetricAccuracy(asDouble(decision.get("difficulty_metric_accuracy")))
            .slidingWindowActive(asBoolean(decision.get("sliding_window_active")))
            .slidingWindowMinAttempts(asInt(decision.get("sliding_window_min_attempts")))
            .possibleWindows(asInt(decision.get("possible_windows")))
            .windowStartIndex(asInt(decision.get("window_start_index")))
            .windowEndIndex(asInt(decision.get("window_end_index")))
            .reason(reason)
            .fallbackUsed(asBoolean(decision.get("fallback_used")))
            .moduleCompleted(asBoolean(decision.get("module_completed")))
            .recommendationId(rec == null ? null : rec.getId())
            .problemId(problem == null ? null : problem.getId())
            .title(problem == null ? null : problem.getTitle())
            .slug(problem == null ? null : problem.getSlug())
            .description(problem == null ? null : problem.getDescription())
            .difficulty(problem == null || problem.getDifficulty() == null ? null : problem.getDifficulty().name())
            .timeLimit(problem == null ? null : problem.getTimeLimit())
            .memoryLimit(problem == null ? null : problem.getMemoryLimit())
            .supportedLanguages(problem == null ? null : problem.getSupportedLanguages())
            .totalQuestions(asInt(decision.get("total_questions")))
            .solvedQuestions(asInt(decision.get("solved_questions")))
            .createdAt(rec == null ? null : rec.getCreatedAt())
            .build();
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long asLong(Object value) {
        if (value instanceof Number n) return n.longValue();
        if (value == null) return null;
        try { return Long.valueOf(String.valueOf(value)); } catch (NumberFormatException e) { return null; }
    }

    private Integer asInt(Object value) {
        if (value instanceof Number n) return n.intValue();
        if (value == null) return null;
        try { return Integer.valueOf(String.valueOf(value)); } catch (NumberFormatException e) { return null; }
    }

    private Double asDouble(Object value) {
        if (value instanceof Number n) return n.doubleValue();
        if (value == null) return null;
        try { return Double.valueOf(String.valueOf(value)); } catch (NumberFormatException e) { return null; }
    }

    private Boolean asBoolean(Object value) {
        if (value instanceof Boolean b) return b;
        return value == null ? null : Boolean.valueOf(String.valueOf(value));
    }

    // ------------------------------------------------------------- generation

    private QuestionRecommendation generate(User user, LearningSession session, UserSkillProfile profile) {
        boolean assessmentMode = session.getAssessmentType() == AssessmentType.INITIAL_ASSESSMENT;
        List<Submission> subs = userSubmissions(user.getId());
        List<Submission> done = subs.stream().filter(this::isCompleted).collect(Collectors.toList());

        Set<Long> solvedIds = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem().getId()).collect(Collectors.toSet());
        Map<Long, Long> attemptsPerProblem = done.stream()
            .collect(Collectors.groupingBy(s -> s.getProblem().getId(), Collectors.counting()));
        Map<Long, Long> failedPerProblem = done.stream().filter(s -> s.getVerdict() != Verdict.ACCEPTED)
            .collect(Collectors.groupingBy(s -> s.getProblem().getId(), Collectors.counting()));

        List<Problem> pool = problemRepository.findByActiveTrue().stream()
            .filter(p -> !solvedIds.contains(p.getId()))
            .collect(Collectors.toList());
        if (assessmentMode) {
            Set<Long> inSession = attemptRepository.findBySessionIdOrderByCreatedAtAsc(session.getId()).stream()
                .map(a -> a.getProblem().getId()).collect(Collectors.toSet());
            pool = pool.stream().filter(p -> !inSession.contains(p.getId())).collect(Collectors.toList());
        }
        if (pool.isEmpty()) return null;

        Map<Long, TopicSkill> topicByModule = topicSkillRepository.findByUserId(user.getId()).stream()
            .collect(Collectors.toMap(t -> t.getModule().getId(), t -> t, (a, b) -> a));

        GeneratedPick pick = assessmentMode
            ? pickAssessment(user, session, pool, topicByModule, attemptsPerProblem, failedPerProblem, done)
            : pickAdaptive(user, session, profile, pool, topicByModule, attemptsPerProblem, failedPerProblem, done);
        if (pick == null) return null;

        Problem problem = pick.problem();

        // Supersede any older generic PENDING (module-scoped ones are managed separately).
        recommendationRepository.findByUserIdAndModuleIdIsNullAndStatus(user.getId(), RecommendationStatus.PENDING)
            .forEach(old -> { old.setStatus(RecommendationStatus.SUPERSEDED); recommendationRepository.save(old); });

        return recommendationRepository.save(QuestionRecommendation.builder()
            .user(user)
            .problem(problem)
            .session(session)
            .recommendationReason(pick.reason())
            .recommendationScore(pick.score())
            .skillBeingEvaluated(problem.getModule() == null ? null : problem.getModule().getName())
            .difficulty(problem.getDifficulty())
            .status(RecommendationStatus.PENDING)
            .build());
    }

    private record GeneratedPick(Problem problem, String reason, double score) {}

    private Difficulty baseDifficultyFor(LearningLevel level) {
        if (level == null) return Difficulty.EASY;
        return switch (level) {
            case BEGINNER, BASIC -> Difficulty.EASY;
            case INTERMEDIATE -> Difficulty.MEDIUM;
            case ADVANCED -> Difficulty.MEDIUM;
            case EXPERT -> Difficulty.HARD;
        };
    }

    private double recentAcceptanceRate(List<Submission> done) {
        if (done.isEmpty()) return 0.0;
        int from = Math.max(0, done.size() - props.getRecentWindowSize());
        List<Submission> recent = done.subList(from, done.size());
        long acc = recent.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
        return (double) acc / recent.size();
    }

    private Difficulty adjustDifficulty(Difficulty base, double recentRate, boolean allowStepUp) {
        int ord = difficultyOrdinal(base);
        if (recentRate >= props.getStepUpAcceptanceRate() && allowStepUp) ord++;
        else if (recentRate <= props.getStepDownAcceptanceRate() && !recentRateEqualsDefault(recentRate)) ord--;
        return difficultyByOrdinal(ord);
    }

    // Recent rate 0 with too little evidence handled by caller; here: only step down with evidence (>=2 runs).
    private boolean recentRateEqualsDefault(double r) { return false; }

    private GeneratedPick pickAssessment(User user, LearningSession session, List<Problem> pool,
                                         Map<Long, TopicSkill> topicByModule,
                                         Map<Long, Long> attemptsPerProblem,
                                         Map<Long, Long> failedPerProblem,
                                         List<Submission> done) {
        List<LearningAttempt> sessionAttempts = attemptRepository.findBySessionIdOrderByCreatedAtAsc(session.getId());
        int step = sessionAttempts.size() + 1;
        int total = props.getAssessmentQuestionCount();

        // Adaptive difficulty inside the assessment from the last up-to-3 answers.
        Difficulty target = Difficulty.EASY;
        if (!sessionAttempts.isEmpty()) {
            List<LearningAttempt> last = sessionAttempts.subList(
                Math.max(0, sessionAttempts.size() - 3), sessionAttempts.size());
            long acc = last.stream().filter(a -> a.getVerdict() == Verdict.ACCEPTED).count();
            if (acc == last.size()) target = Difficulty.MEDIUM;
            else if (acc == 0 && last.size() >= 2) target = Difficulty.EASY;
            else target = last.get(last.size() - 1).getProblem().getDifficulty();
        }
        final Difficulty finalTarget = target;

        // Module coverage: prefer the module touched least in this session.
        Map<Long, Long> moduleUse = new HashMap<>();
        sessionAttempts.forEach(a -> {
            if (a.getProblem().getModule() != null) moduleUse.merge(a.getProblem().getModule().getId(), 1L, Long::sum);
        });
        List<Module> modules = moduleRepository.findAll();
        modules.sort(Comparator.comparingLong((Module m) -> moduleUse.getOrDefault(m.getId(), 0L))
            .thenComparing(Module::getId));

        for (Module m : modules) {
            Optional<Problem> hit = pool.stream()
                .filter(p -> p.getModule() != null && p.getModule().getId().equals(m.getId()))
                .filter(p -> p.getDifficulty() == finalTarget)
                .min(Comparator.comparing(p -> attemptsPerProblem.getOrDefault(p.getId(), 0L) * 10
                    + failedPerProblem.getOrDefault(p.getId(), 0L) * 3 + p.getId() % 7));
            if (hit.isPresent()) {
                String reason = step == 1
                    ? "Initial assessment question 1 of " + total + ". New learners start with an EASY "
                        + m.getName() + " question so we can establish a fair baseline from real Judge0 results."
                    : "Initial assessment question " + step + " of " + total + ". Based on your "
                        + sessionAttempts.size() + " assessment answer(s) so far, the target difficulty is "
                        + target + " and this question samples " + m.getName() + ".";
                return new GeneratedPick(hit.get(), reason, 100.0 - step);
            }
        }
        // Fallbacks: any problem at target difficulty, then easiest available.
        Optional<Problem> any = pool.stream().filter(p -> p.getDifficulty() == finalTarget).findFirst()
            .or(() -> pool.stream().min(Comparator.comparingInt(p -> difficultyOrdinal(p.getDifficulty()))));
        return any.map(p -> new GeneratedPick(p,
            "Initial assessment question " + step + " of " + total + " at " + finalTarget + " difficulty.", 50.0))
            .orElse(null);
    }

    private GeneratedPick pickAdaptive(User user, LearningSession session, UserSkillProfile profile,
                                       List<Problem> pool, Map<Long, TopicSkill> topicByModule,
                                       Map<Long, Long> attemptsPerProblem,
                                       Map<Long, Long> failedPerProblem,
                                       List<Submission> done) {
        double recentRate = recentAcceptanceRate(done);
        boolean hasEvidence = done.size() >= 2;
        double overallAcc = profile.getOverallAccuracy() == null ? 0.0 : profile.getOverallAccuracy();
        LearningLevel level = profile.getOverallLevel();

        // Efficiency signal: accurate but slow relative to problem time limits.
        List<Double> acceptedRatios = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(this::timeRatio).filter(Objects::nonNull).collect(Collectors.toList());
        double avgRatio = acceptedRatios.isEmpty() ? 0.0
            : acceptedRatios.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        boolean optimizationFocus = overallAcc >= props.getOptimizationAccuracyThreshold()
            && avgRatio > props.getSlowExecutionTimeRatio();

        // Weakest attempted topic (evidence >= 1 problem, accuracy below threshold).
        TopicSkill weakest = topicByModule.values().stream()
            .filter(t -> t.getQuestionsAttempted() != null && t.getQuestionsAttempted() > 0)
            .filter(t -> (t.getAccuracy() == null ? 0.0 : t.getAccuracy()) < props.getWeakTopicAccuracyThreshold())
            .min(Comparator.comparing(TopicSkill::getAccuracy, Comparator.nullsFirst(Double::compareTo))
                .thenComparing(TopicSkill::getSkillScore, Comparator.nullsFirst(Double::compareTo)))
            .orElse(null);
        TopicSkill strongest = topicByModule.values().stream()
            .filter(t -> t.getQuestionsAttempted() != null && t.getQuestionsAttempted() > 0)
            .max(Comparator.comparing(TopicSkill::getSkillScore, Comparator.nullsLast(Double::compareTo)))
            .orElse(null);

        // Module priority list.
        List<Long> priority = new ArrayList<>();
        String mode;
        if (optimizationFocus && strongest != null) {
            priority.add(strongest.getModule().getId());
            mode = "OPTIMIZATION";
        } else if (weakest != null) {
            priority.add(weakest.getModule().getId());
            mode = "WEAK_TOPIC";
        } else {
            mode = "EXPLORATION";
        }
        // Then least-attempted modules (introduce new topics / variety), then weakest, then strongest.
        moduleRepository.findAll().stream()
            .sorted(Comparator.comparingInt((Module m) -> {
                TopicSkill t = topicByModule.get(m.getId());
                return t == null ? 0 : (t.getQuestionsAttempted() == null ? 0 : t.getQuestionsAttempted());
            }).thenComparing(Module::getId))
            .forEach(m -> { if (!priority.contains(m.getId())) priority.add(m.getId()); });
        if (weakest != null && !priority.contains(weakest.getModule().getId())) priority.add(weakest.getModule().getId());
        if (strongest != null && !priority.contains(strongest.getModule().getId())) priority.add(strongest.getModule().getId());

        Difficulty base = baseDifficultyFor(level);
        Difficulty target;
        if ("WEAK_TOPIC".equals(mode)) {
            // Remediation: never above base, step down when recent form is poor.
            target = (hasEvidence && recentRate <= props.getStepDownAcceptanceRate())
                ? difficultyByOrdinal(Math.max(1, difficultyOrdinal(base) - 1)) : base;
        } else if (hasEvidence) {
            target = adjustDifficulty(base, recentRate, true);
        } else {
            target = base;
        }

        for (Long moduleId : priority) {
            List<Problem> inModule = pool.stream()
                .filter(p -> p.getModule() != null && p.getModule().getId().equals(moduleId))
                .collect(Collectors.toList());
            if (inModule.isEmpty()) continue;
            Problem best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (Problem p : inModule) {
                double s = candidateScore(p, target, attemptsPerProblem, failedPerProblem, moduleId);
                if (s > bestScore || (s == bestScore && best != null && p.getId() < best.getId())) {
                    bestScore = s; best = p;
                }
            }
            if (best != null) {
                String reason = buildReason(mode, best, target, weakest, strongest, profile,
                    overallAcc, avgRatio, recentRate, hasEvidence, done.size());
                return new GeneratedPick(best, reason, round2(bestScore));
            }
        }
        return null;
    }

    private double candidateScore(Problem p, Difficulty target,
                                  Map<Long, Long> attemptsPerProblem,
                                  Map<Long, Long> failedPerProblem, Long targetModuleId) {
        double score = 50.0; // in target module
        int dist = Math.abs(difficultyOrdinal(p.getDifficulty()) - difficultyOrdinal(target));
        score += dist == 0 ? 30.0 : dist == 1 ? 12.0 : 0.0;
        long attempts = attemptsPerProblem.getOrDefault(p.getId(), 0L);
        long failed = failedPerProblem.getOrDefault(p.getId(), 0L);
        if (attempts == 0) score += 15.0;
        else if (attempts <= props.getMaxAttemptsBeforeDeprioritise()) score += 5.0;
        else score -= 20.0;
        score -= failed * 2.0;
        return score;
    }

    private String buildReason(String mode, Problem problem, Difficulty target,
                               TopicSkill weakest, TopicSkill strongest, UserSkillProfile profile,
                               double overallAcc, double avgRatio, double recentRate,
                               boolean hasEvidence, int completedCount) {
        String moduleName = problem.getModule() == null ? "this topic" : problem.getModule().getName();
        int pct = (int) Math.round(overallAcc * 100);
        return switch (mode) {
            case "OPTIMIZATION" -> "Your overall accuracy is " + pct + "% across " + completedCount
                + " completed submissions, but your accepted solutions use on average "
                + Math.round(avgRatio * 100) + "% of the problems' time limits. Your next question is a "
                + target + " " + moduleName + " problem that tests execution efficiency, not just correctness. "
                + "Skill being evaluated: " + moduleName + " optimization.";
            case "WEAK_TOPIC" -> {
                double wAcc = weakest == null || weakest.getAccuracy() == null ? 0.0 : weakest.getAccuracy();
                long wTotal = weakest == null || weakest.getTotalSubmissions() == null ? 0 : weakest.getTotalSubmissions();
                yield "This targets your weakest measured topic, " + moduleName + ": "
                    + Math.round(wAcc * 100) + "% acceptance over " + wTotal
                    + " completed attempt(s). Overall accuracy is " + pct + "%. A " + target
                    + " question here builds the foundation before difficulty increases. "
                    + "Skill being evaluated: " + moduleName + ".";
            }
            default -> {
                String levelText = profile.getOverallLevel() == null ? "BEGINNER" : profile.getOverallLevel().name();
                String recentText = hasEvidence
                    ? " Your recent acceptance rate is " + Math.round(recentRate * 100) + "%."
                    : " We have limited history yet, so this starts at a manageable level.";
                yield "Based on your measured performance (level " + levelText + ", "
                    + pct + "% overall accuracy across " + completedCount + " completed submission(s)), "
                    + "we picked a " + target + " " + moduleName + " question next." + recentText
                    + " Skill being evaluated: " + moduleName + ".";
            }
        };
    }

    // ------------------------------------------------------------------ misc

    private Double avg(List<Double> values) {
        if (values == null || values.isEmpty()) return null;
        return round2(values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
    }

    private Double avgDouble(List<Integer> values) {
        if (values == null || values.isEmpty()) return null;
        return round2(values.stream().mapToDouble(Integer::doubleValue).average().orElse(0.0));
    }

    /** Legacy contract used by RecommendationService (/api/recommendations/next). */
    @Transactional
    public Optional<Problem> nextProblem(String email) {
        RecommendationDTO rec = nextRecommendation(email);
        if (rec == null || rec.getProblemId() == null) return Optional.empty();
        return problemRepository.findById(rec.getProblemId());
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public AdminLearningOverviewDTO getAdminOverview() {
        List<UserSkillProfile> profiles = profileRepository.findAll();
        double avgScore = profiles.isEmpty() ? 0.0 : profiles.stream()
            .mapToDouble(p -> p.getOverallSkillScore() == null ? 0.0 : p.getOverallSkillScore())
            .average().orElse(0.0);
        Map<String, Long> levelDist = profiles.stream()
            .collect(Collectors.groupingBy(p -> String.valueOf(p.getOverallLevel()), Collectors.counting()));

        List<Submission> all = submissionRepository.findAll();
        List<Submission> done = all.stream().filter(this::isCompleted).collect(Collectors.toList());

        // Weakest topics overall (acceptance rate, needs >=1 completed attempt).
        Map<Long, List<Submission>> byModule = done.stream()
            .filter(s -> s.getProblem().getModule() != null)
            .collect(Collectors.groupingBy(s -> s.getProblem().getModule().getId()));
        List<TopicSkillDTO> weakestTopics = byModule.entrySet().stream()
            .map(e -> {
                long acc = e.getValue().stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
                return TopicSkillDTO.builder()
                    .moduleId(e.getKey())
                    .moduleName(e.getValue().get(0).getProblem().getModule().getName())
                    .accuracy(e.getValue().isEmpty() ? 0.0 : (double) acc / e.getValue().size())
                    .totalSubmissions(e.getValue().size())
                    .questionsAttempted((int) e.getValue().stream().map(s -> s.getProblem().getId()).distinct().count())
                    .build();
            })
            .sorted(Comparator.comparing(TopicSkillDTO::getAccuracy))
            .limit(5).collect(Collectors.toList());

        // Weakest problems overall.
        Map<Long, List<Submission>> byProblem = done.stream()
            .collect(Collectors.groupingBy(s -> s.getProblem().getId()));
        List<AdminLearningOverviewDTO.ProblemPerformance> weakestProblems = byProblem.entrySet().stream()
            .map(e -> {
                long acc = e.getValue().stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
                Problem p = e.getValue().get(0).getProblem();
                return AdminLearningOverviewDTO.ProblemPerformance.builder()
                    .problemId(e.getKey()).title(p.getTitle())
                    .moduleName(p.getModule() == null ? null : p.getModule().getName())
                    .difficulty(p.getDifficulty() == null ? null : p.getDifficulty().name())
                    .submissions(e.getValue().size()).accepted(acc)
                    .acceptanceRate(e.getValue().isEmpty() ? 0.0 : (double) acc / e.getValue().size())
                    .build();
            })
            .sorted(Comparator.comparingDouble(AdminLearningOverviewDTO.ProblemPerformance::getAcceptanceRate))
            .limit(10).collect(Collectors.toList());

        return AdminLearningOverviewDTO.builder()
            .usersWithProfile(profiles.size())
            .assessmentsCompleted(profileRepository.countByAssessmentCompleted(true))
            .totalRecommendations(recommendationRepository.count())
            .pendingRecommendations(recommendationRepository.countByStatus(RecommendationStatus.PENDING))
            .averageSkillScore(round2(avgScore))
            .levelDistribution(levelDist)
            .compilationErrors(done.stream().filter(s -> s.getVerdict() == Verdict.COMPILATION_ERROR).count())
            .runtimeErrors(done.stream().filter(s -> s.getVerdict() == Verdict.RUNTIME_ERROR).count())
            .judge0InternalErrors(all.stream().filter(s -> s.getVerdict() == Verdict.INTERNAL_ERROR).count())
            .totalSubmissions(all.size())
            .acceptedSubmissions(done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count())
            .weakestTopicsOverall(weakestTopics)
            .weakestProblems(weakestProblems)
            .build();
    }
}

