package DuelCode_backend.service;

import DuelCode_backend.Enum.LearningSessionStatus;
import DuelCode_backend.Enum.RecommendationStatus;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.CodeRunRequest;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.dto.ModuleSessionDTO;
import DuelCode_backend.dto.NextQuestionRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.Module;
import DuelCode_backend.model.ModuleLearningSession;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.QuestionRecommendation;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.TestCase;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ModuleLearningSessionRepository;
import DuelCode_backend.repository.ModuleRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.QuestionRecommendationRepository;
import DuelCode_backend.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AI-controlled sequential learning sessions.
 *
 * The backend owns the current question, question number, accepted state and
 * the latest adaptive metrics. A question is assigned only by the existing
 * Python engine (through AdaptiveLearningService.evaluateModuleEngine).
 * Advancing is allowed only after the current question has an official
 * ACCEPTED submission; duplicate/stale advance requests return the current
 * session unchanged.
 */
@Service
@RequiredArgsConstructor
public class SequentialLearningService {

    private final AdaptiveLearningService adaptiveLearningService;
    private final ModuleRepository moduleRepository;
    private final ProblemRepository problemRepository;
    private final ModuleLearningSessionRepository sessionRepository;
    private final QuestionRecommendationRepository recommendationRepository;
    private final TestCaseRepository testCaseRepository;

    /** Starts a new session or resumes the existing one for this user + module. */
    @Transactional
    public ModuleSessionDTO startOrResume(String email, Long moduleId) {
        if (moduleId == null) throw new InvalidRequestException("Module id is required");
        User user = adaptiveLearningService.requireUser(email);
        Module module = moduleRepository.findById(moduleId)
            .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));

        ModuleLearningSession session = sessionRepository.findByUserIdAndModuleIdForUpdate(user.getId(), moduleId)
            .orElse(null);
        if (session == null) {
            return startNewSession(user, module);
        }

        boolean active = session.getSessionStatus() == LearningSessionStatus.ACTIVE;
        Problem current = session.getCurrentProblem() == null ? null
            : problemRepository.findById(session.getCurrentProblem().getId())
                .filter(p -> Boolean.TRUE.equals(p.getActive())).orElse(null);

        if (active && current != null) {
            // Metrics refresh only: never replace or reveal the assigned question on resume.
            AdaptiveLearningService.ModuleEngineDecision metrics =
                adaptiveLearningService.evaluateModuleEngine(user, module, current.getId());
            if (Boolean.TRUE.equals(asBoolean(metrics.decision().get("module_completed")))
                    && session.isCurrentAccepted()) {
                markCompleted(session);
            }
            return buildDto(session, module, current, metrics.decision());
        }

        // No active assigned question, or the module was completed. Re-evaluate with Python;
        // only assign a new question when an unsolved active question exists.
        AdaptiveLearningService.ModuleEngineDecision result =
            adaptiveLearningService.evaluateModuleEngine(user, module,
                current == null ? null : current.getId());
        Problem chosen = result.chosen();
        if (chosen != null) {
            if (session.getSessionStatus() == LearningSessionStatus.COMPLETED) {
                session.setQuestionNumber(session.getQuestionNumber() + 1);
                session.setSessionStatus(LearningSessionStatus.ACTIVE);
                session.setCompletedAt(null);
            } else if (session.getQuestionNumber() <= 0) {
                session.setQuestionNumber(1);
            }
            assign(session, user, module, chosen, result.decision());
            return buildDto(session, module, chosen, result.decision());
        }

        if (Boolean.TRUE.equals(asBoolean(result.decision().get("module_completed")))) {
            markCompleted(session);
        }
        session = sessionRepository.save(session);
        return buildDto(session, module, session.getCurrentProblem(), result.decision());
    }

    private ModuleSessionDTO startNewSession(User user, Module module) {
        AdaptiveLearningService.ModuleEngineDecision result =
            adaptiveLearningService.evaluateModuleEngine(user, module, null);
        Problem chosen = result.chosen();
        boolean completed = Boolean.TRUE.equals(asBoolean(result.decision().get("module_completed")));

        ModuleLearningSession session = ModuleLearningSession.builder()
            .user(user)
            .module(module)
            .sessionStatus(completed ? LearningSessionStatus.COMPLETED : LearningSessionStatus.ACTIVE)
            .questionNumber(1)
            .currentAccepted(false)
            .currentRunVerified(false)
            .startedAt(LocalDateTime.now())
            .build();
        if (completed) session.setCompletedAt(LocalDateTime.now());
        session = sessionRepository.save(session);

        if (chosen != null) {
            assign(session, user, module, chosen, result.decision());
            return buildDto(session, module, chosen, result.decision());
        }
        return buildDto(session, module, null, result.decision());
    }

    /** Advances the session only when the current question has an official accepted submission. */
    @Transactional
    public ModuleSessionDTO nextQuestion(String email, Long moduleId, NextQuestionRequest request) {
        if (moduleId == null) throw new InvalidRequestException("Module id is required");
        User user = adaptiveLearningService.requireUser(email);
        Module module = moduleRepository.findById(moduleId)
            .orElseThrow(() -> new ResourceNotFoundException("Module not found: " + moduleId));

        ModuleLearningSession session = sessionRepository.findByUserIdAndModuleIdForUpdate(user.getId(), moduleId)
            .orElseThrow(() -> new InvalidRequestException(
                "Start this module before requesting the next question."));
        Problem current = session.getCurrentProblem();
        if (current == null) {
            throw new InvalidRequestException("There is no current question to advance from.");
        }
        Long requestedId = request == null ? null : request.getCurrentProblemId();

        // A repeated/stale advance request must not assign another question or load another user's state.
        if (requestedId != null && !requestedId.equals(current.getId())) {
            if (recommendationRepository.existsByUserIdAndModuleIdAndProblemId(user.getId(), moduleId, requestedId)) {
                return startOrResume(email, moduleId);
            }
            throw new InvalidRequestException("The current question does not match this learning session.");
        }

        if (session.getSessionStatus() == LearningSessionStatus.COMPLETED) {
            AdaptiveLearningService.ModuleEngineDecision doneMetrics =
                adaptiveLearningService.evaluateModuleEngine(user, module, current.getId());
            return buildDto(session, module, current, doneMetrics.decision());
        }

        boolean officialAccepted = hasOfficialAcceptedSince(user, current, session.getCurrentAssignedAt());
        boolean unlocked = session.isCurrentAccepted() || session.isCurrentRunVerified() || officialAccepted;
        if (!unlocked) {
            throw new InvalidRequestException("Submit an accepted solution or run your code with the correct output to unlock your next challenge.");
        }
        if (!session.isCurrentAccepted() && officialAccepted) {
            session.setCurrentAccepted(true);
            session.setCurrentRunVerified(false);
            session = sessionRepository.save(session);
        }

        // Exclude the current question so Next always moves forward, even when it
        // was unlocked by a verified Run instead of an official accepted submission.
        AdaptiveLearningService.ModuleEngineDecision result =
            adaptiveLearningService.evaluateModuleEngine(user, module, current.getId(), current.getId());
        Problem chosen = result.chosen();
        if (chosen == null) {
            if (Boolean.TRUE.equals(asBoolean(result.decision().get("module_completed")))) {
                markCompleted(session);
            }
            session = sessionRepository.save(session);
            return buildDto(session, module, current, result.decision());
        }

        session.setQuestionNumber(session.getQuestionNumber() + 1);
        assign(session, user, module, chosen, result.decision());
        return buildDto(session, module, chosen, result.decision());
    }

    /**
     * Checks a custom Run against the problem's public sample test cases. A correct
     * output for a sample input unlocks Next for the active session, without
     * recording an official submission or changing evaluated accuracy.
     */
    @Transactional
    public void verifyRunOutput(String email, CodeRunRequest request, CodeRunResponse response) {
        if (request == null || response == null || request.getProblemId() == null) return;
        if (!response.isSuccess()) return;

        List<TestCase> samples = testCaseRepository.findByProblemIdAndIsSampleTrue(request.getProblemId());
        Boolean matches = matchSampleExpected(samples, request.getInput(), response.getStdout());
        response.setMatchesExpectedOutput(matches);
        if (!Boolean.TRUE.equals(matches)) return;

        User user;
        try {
            user = adaptiveLearningService.requireUser(email);
        } catch (RuntimeException e) {
            return;
        }
        Problem problem = problemRepository.findById(request.getProblemId()).orElse(null);
        if (problem == null || problem.getModule() == null) return;
        sessionRepository.findByUserIdAndModuleIdForUpdate(user.getId(), problem.getModule().getId())
            .filter(s -> s.getCurrentProblem() != null
                && s.getCurrentProblem().getId().equals(problem.getId()))
            .filter(s -> s.getSessionStatus() == LearningSessionStatus.ACTIVE)
            .ifPresent(s -> {
                if (!s.isCurrentAccepted() && !s.isCurrentRunVerified()) {
                    s.setCurrentRunVerified(true);
                    sessionRepository.save(s);
                }
            });
    }

    private Boolean matchSampleExpected(List<TestCase> samples, String input, String stdout) {
        if (samples == null || samples.isEmpty()) return null;
        String normalizedInput = normalizeRunText(input);
        String normalizedOutput = normalizeRunText(stdout);
        boolean inputMatched = false;
        for (TestCase tc : samples) {
            if (!normalizedInput.equals(normalizeRunText(tc.getInput()))) continue;
            inputMatched = true;
            if (normalizedOutput.equals(normalizeRunText(tc.getExpectedOutput()))) return true;
        }
        return inputMatched ? false : null;
    }

    private String normalizeRunText(String value) {
        if (value == null) return "";
        String[] lines = value.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            sb.append(lines[i].stripTrailing());
        }
        return sb.toString().strip();
    }

    private boolean hasOfficialAcceptedSince(User user, Problem problem, LocalDateTime assignedAt) {
        return adaptiveLearningService.userSubmissions(user.getId()).stream()
            .filter(s -> s.getProblem() != null && s.getProblem().getId().equals(problem.getId()))
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .filter(s -> s.getExecutionStatus() == DuelCode_backend.Enum.ExecutionStatus.COMPLETED)
            .anyMatch(s -> assignedAt == null || s.getSubmittedAt() == null || !s.getSubmittedAt().isBefore(assignedAt));
    }

    private void markCompleted(ModuleLearningSession session) {
        session.setSessionStatus(LearningSessionStatus.COMPLETED);
        if (session.getCompletedAt() == null) session.setCompletedAt(LocalDateTime.now());
    }

    private void assign(ModuleLearningSession session, User user, Module module,
                        Problem chosen, Map<String, Object> decision) {
        supersedePending(user.getId(), module.getId());
        String reason = asString(decision.get("reason"));
        if (reason == null || reason.isBlank()) {
            reason = "Selected from your measured performance in " + module.getName() + ".";
        }
        recommendationRepository.save(QuestionRecommendation.builder()
            .user(user)
            .problem(chosen)
            .moduleId(module.getId())
            .recommendationReason(reason)
            .recommendationScore(asDouble(decision.get("overall_accuracy")))
            .skillBeingEvaluated(module.getName())
            .difficulty(chosen.getDifficulty())
            .status(RecommendationStatus.PENDING)
            .build());
        session.setCurrentProblem(chosen);
        session.setCurrentAccepted(false);
        session.setCurrentRunVerified(false);
        session.setCurrentAssignedAt(LocalDateTime.now());
        session.setSessionStatus(LearningSessionStatus.ACTIVE);
        session.setCompletedAt(null);
        if (session.getQuestionNumber() <= 0) session.setQuestionNumber(1);
        sessionRepository.save(session);
    }

    private void supersedePending(Long userId, Long moduleId) {
        recommendationRepository.findByUserIdAndModuleIdAndStatus(userId, moduleId, RecommendationStatus.PENDING)
            .forEach(old -> {
                old.setStatus(RecommendationStatus.SUPERSEDED);
                recommendationRepository.save(old);
            });
    }

    private ModuleSessionDTO buildDto(ModuleLearningSession session, Module module,
                                      Problem current, Map<String, Object> decision) {
        ModuleMetadata.Meta meta = ModuleMetadata.forModule(module.getName(), module.getDescription());
        boolean allSolved = Boolean.TRUE.equals(asBoolean(decision.get("module_completed")));
        boolean hasProblem = current != null && session.getCurrentProblem() != null
            && Objects.equals(current.getId(), session.getCurrentProblem().getId());
        boolean currentAccepted = hasProblem && session.isCurrentAccepted();
        boolean runVerified = hasProblem && session.isCurrentRunVerified() && !currentAccepted;
        boolean unlocked = currentAccepted || runVerified;
        boolean moduleCompleted = allSolved;
        String recommended = asString(decision.get("recommended_difficulty"));
        String explanation = buildExplanation(module, current, decision, unlocked, allSolved, hasProblem);

        return ModuleSessionDTO.builder()
            .sessionId(session.getId())
            .moduleId(module.getId())
            .moduleName(module.getName())
            .moduleDisplayName(meta.displayName())
            .moduleDescription(meta.description())
            .moduleIcon(meta.icon())
            .moduleTone(meta.tone())
            .sessionStatus(session.getSessionStatus().name())
            .questionNumber(session.getQuestionNumber())
            .currentProblemId(hasProblem ? current.getId() : null)
            .title(hasProblem ? current.getTitle() : null)
            .difficulty(hasProblem && current.getDifficulty() != null ? current.getDifficulty().name() : null)
            .timeLimit(hasProblem ? current.getTimeLimit() : null)
            .memoryLimit(hasProblem ? current.getMemoryLimit() : null)
            .supportedLanguages(hasProblem ? current.getSupportedLanguages() : null)
            .currentAccepted(currentAccepted)
            .runVerified(runVerified)
            .canAdvance(unlocked && !moduleCompleted)
            .moduleCompleted(moduleCompleted)
            .message(moduleCompleted || !hasProblem ? asString(decision.get("reason")) : null)
            .engine(asString(decision.get("engine")))
            .overallAccuracy(asDouble(decision.get("overall_accuracy")))
            .recentAccuracy(asDouble(decision.get("recent_accuracy")))
            .recentWindowSize(asInt(decision.get("recent_window_size")))
            .attemptsInWindow(asInt(decision.get("attempts_in_window")))
            .acceptedInWindow(asInt(decision.get("accepted_in_window")))
            .evaluatedAttempts(asInt(decision.get("evaluated_attempts")))
            .acceptedAttempts(asInt(decision.get("accepted_attempts")))
            .recommendedDifficulty(recommended)
            .difficultyBasis(asString(decision.get("difficulty_basis")))
            .difficultyMetricAccuracy(asDouble(decision.get("difficulty_metric_accuracy")))
            .slidingWindowActive(asBoolean(decision.get("sliding_window_active")))
            .slidingWindowMinAttempts(asInt(decision.get("sliding_window_min_attempts")))
            .possibleWindows(asInt(decision.get("possible_windows")))
            .windowStartIndex(asInt(decision.get("window_start_index")))
            .windowEndIndex(asInt(decision.get("window_end_index")))
            .reason(explanation)
            .totalQuestions(asInt(decision.get("total_questions")))
            .solvedQuestions(asInt(decision.get("solved_questions")))
            .build();
    }

    private String buildExplanation(Module module, Problem current, Map<String, Object> decision,
                                    boolean currentAccepted, boolean allSolved, boolean hasProblem) {
        if (allSolved) {
            String reason = asString(decision.get("reason"));
            return reason != null ? reason : "You have solved every available question in this module.";
        }
        if (!hasProblem) {
            String reason = asString(decision.get("reason"));
            return reason != null ? reason : "No active questions are available in this module right now.";
        }
        Double overall = asDouble(decision.get("overall_accuracy"));
        Double recent = asDouble(decision.get("recent_accuracy"));
        Integer evaluated = asInt(decision.get("evaluated_attempts"));
        Integer attemptsInWindow = asInt(decision.get("attempts_in_window"));
        Integer threshold = asInt(decision.get("sliding_window_min_attempts"));
        String recommended = asString(decision.get("recommended_difficulty"));
        boolean slidingActive = Boolean.TRUE.equals(asBoolean(decision.get("sliding_window_active")));
        String moduleLabel = ModuleMetadata.forModule(module.getName(), module.getDescription()).displayName();

        String currentDifficulty = current != null && current.getDifficulty() != null
            ? current.getDifficulty().name() : null;
        String nextPhrase = currentAccepted
            ? "Your next challenge will target " + recommended + " difficulty."
            : (currentDifficulty != null
                ? "Your current question is " + currentDifficulty + " difficulty."
                : "");
        if (overall == null) {
            return "You have no evaluated attempts in " + moduleLabel
                + " yet, so DuelCode starts you with an Easy question to establish a baseline. "
                + "The sliding window starts after " + (threshold == null ? 5 : threshold) + " evaluated attempts.";
        }
        if (slidingActive && recent != null) {
            return String.format(
                "Your recent accuracy is %.2f%% over the last %d evaluated attempt(s) in the sliding window, "
                    + "which maps to %s difficulty. Overall accuracy is %.2f%% across %d evaluated attempt(s). %s",
                recent, attemptsInWindow == null ? 0 : attemptsInWindow, recommended,
                overall, evaluated == null ? 0 : evaluated, nextPhrase);
        }
        return String.format(
            "Your overall accuracy is %.2f%% across %d evaluated attempt(s), which maps to %s difficulty. "
                + "The sliding window starts after %d evaluated attempts. %s",
            overall, evaluated == null ? 0 : evaluated, recommended,
            threshold == null ? 5 : threshold, nextPhrase);
    }

    private String asString(Object value) { return value == null ? null : String.valueOf(value); }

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
}
