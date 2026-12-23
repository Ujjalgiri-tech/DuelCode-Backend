package DuelCode_backend.service;

import DuelCode_backend.dto.SubmissionRequest;
import DuelCode_backend.exception.ContestException;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.*;
import DuelCode_backend.Enum.*;
import DuelCode_backend.repository.ContestRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * Persists a PENDING submission in its own transaction, validating problem,
 * language, and contest participation, so async evaluation can start only after
 * the row is committed. Separate bean to avoid self-invocation bypassing proxying.
 */
@Service
public class SubmissionPersister {

    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final ContestRepository contestRepository;

    public SubmissionPersister(SubmissionRepository submissionRepository,
                               ProblemRepository problemRepository,
                               UserRepository userRepository,
                               ContestRepository contestRepository) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.contestRepository = contestRepository;
    }

    // REQUIRES_NEW guarantees the PENDING row is committed before the async
    // evaluator is dispatched (the async worker must be able to read it).
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long persistPending(String userEmail, SubmissionRequest request) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));

        Problem problem = problemRepository.findById(request.getProblemId())
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + request.getProblemId()));

        ProgrammingLanguage language = ProgrammingLanguage.fromName(request.getProgrammingLanguage())
            .orElseThrow(() -> new InvalidRequestException("Unsupported programming language: " + request.getProgrammingLanguage()));
        validateLanguageSupported(problem, language);

        Contest contest = null;
        if (request.getContestId() != null) {
            contest = contestRepository.findById(request.getContestId())
                .orElseThrow(() -> new ResourceNotFoundException("Contest not found with id: " + request.getContestId()));
            validateContestParticipation(contest, user, problem);
        }

        Submission submission = Submission.builder()
            .user(user)
            .problem(problem)
            .contest(contest)
            .sourceCode(request.getSourceCode())
            .programmingLanguage(language.canonicalName())
            .judge0Token(null)
            .executionStatus(ExecutionStatus.PENDING)
            .verdict(Verdict.PENDING)
            .submittedAt(LocalDateTime.now())
            .build();

        return submissionRepository.save(submission).getId();
    }

    private void validateLanguageSupported(Problem problem, ProgrammingLanguage language) {
        String supported = problem.getSupportedLanguages();
        if (supported == null || supported.isBlank()) {
            return;
        }
        boolean ok = Arrays.stream(supported.split(","))
            .map(String::trim).filter(s -> !s.isEmpty())
            .anyMatch(s -> s.equalsIgnoreCase(language.canonicalName())
                || s.equalsIgnoreCase(language.getDisplayName())
                || ProgrammingLanguage.fromName(s).map(l -> l == language).orElse(false));
        if (!ok) {
            throw new InvalidRequestException("Language " + language.canonicalName() + " is not supported for this problem");
        }
    }

    private void validateContestParticipation(Contest contest, User user, Problem problem) {
        LocalDateTime now = LocalDateTime.now();
        if (contest.effectiveStatus(now) != ContestStatus.RUNNING) {
            throw new ContestException("Contest is not currently running");
        }
        boolean registered = contest.getParticipants().stream()
            .anyMatch(p -> p.getId() != null && p.getId().equals(user.getId()));
        if (!registered) {
            throw new ContestException("You are not registered for this contest");
        }
        boolean problemInContest = contest.getProblems().stream()
            .anyMatch(p -> p.getId() != null && p.getId().equals(problem.getId()));
        if (!problemInContest) {
            throw new ContestException("Problem is not part of this contest");
        }
    }
}
