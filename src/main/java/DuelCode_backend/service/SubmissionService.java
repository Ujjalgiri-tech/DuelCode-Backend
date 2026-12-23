package DuelCode_backend.service;

import DuelCode_backend.dto.SubmissionDTO;
import DuelCode_backend.dto.SubmissionRequest;
import DuelCode_backend.dto.SubmitSolutionRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.ProgrammingLanguage;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.SubmissionResultRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.judge0.service.Judge0Service;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final SubmissionPersister submissionPersister;
    private final SubmissionProcessor submissionProcessor;
    // --- for synchronous submission (POST /api/code/submit) ---
    private final ProblemRepository problemRepository;
    private final TestCaseRepository testCaseRepository;
    private final SubmissionResultRepository submissionResultRepository;
    private final Judge0Service judge0Service;
    private final LanguageService languageService;
    private final ExecutionRateLimiter rateLimiter;
    private final LevelService levelService;

    /**
     * Submit source code. Validates problem/language/contest; saves PENDING;
     * kicks off ASYNCHRONOUS Judge0 evaluation. Returns immediately.
     * Execution results are NOT trusted from the frontend.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public SubmissionDTO submit(String userEmail, SubmissionRequest request) {
        rateLimiter.checkAndRecord(userEmail);
        Long submissionId = submissionPersister.persistPending(userEmail, request);
        submissionProcessor.processAsync(submissionId);
        Submission saved = submissionRepository.findById(submissionId)
            .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + submissionId));
        return SubmissionDTO.from(saved, true);
    }


    @Transactional
    public SubmissionDTO submitSolution(String userEmail, SubmitSolutionRequest request) {
        if (request == null) throw new InvalidRequestException("Request body is required");
        if (request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("sourceCode is required");
        }
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        Problem problem = problemRepository.findById(request.getQuestionId())
            .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + request.getQuestionId()));
        if (!Boolean.TRUE.equals(problem.getActive())) {
            throw new InvalidRequestException("Question is not active: " + request.getQuestionId());
        }

        ProgrammingLanguage language = resolveLanguage(request, problem);

        Submission submission = Submission.builder()
            .user(user)
            .problem(problem)
            .sourceCode(request.getSourceCode())
            .programmingLanguage(language.canonicalName())
            .executionStatus(ExecutionStatus.PENDING)
            .verdict(Verdict.PENDING)
            .passedTestCases(0)
            .totalTestCases(0)
            .submittedAt(LocalDateTime.now())
            .build();
        submission = submissionRepository.save(submission);

        try {
            SubmissionProcessor.applyEvaluation(submission, judge0Service, testCaseRepository,
                languageService, submissionResultRepository);
        } catch (DuelCode_backend.exception.Judge0Exception | DuelCode_backend.exception.CodeExecutionException e) {
            // Judge0 unavailable / evaluation could not complete -> Internal Error result, still recorded.
            submission.setVerdict(Verdict.INTERNAL_ERROR);
            submission.setExecutionStatus(ExecutionStatus.FAILED);
        } catch (RuntimeException e) {
            submission.setVerdict(Verdict.INTERNAL_ERROR);
            submission.setExecutionStatus(ExecutionStatus.FAILED);
        }
        submission = submissionRepository.save(submission);
        try {
            levelService.evaluateSubmission(submission);
        } catch (Exception ignored) {
            // Level progression is derived data; never fail the submission result.
        }
        return SubmissionDTO.from(submission, true);
    }

    private ProgrammingLanguage resolveLanguage(SubmitSolutionRequest request, Problem problem) {
        ProgrammingLanguage language = languageService.requireSupportedLanguage(
            request.getLanguageId(), request.getProgrammingLanguage());
        validateLanguageSupported(problem, language);
        return language;
    }

    private void validateLanguageSupported(Problem problem, ProgrammingLanguage language) {
        String supported = problem.getSupportedLanguages();
        if (supported == null || supported.isBlank()) return;
        boolean ok = Arrays.stream(supported.split(","))
            .map(String::trim).filter(s -> !s.isEmpty())
            .anyMatch(s -> s.equalsIgnoreCase(language.canonicalName())
                || s.equalsIgnoreCase(language.getDisplayName())
                || ProgrammingLanguage.fromName(s).map(l -> l == language).orElse(false));
        if (!ok) throw new InvalidRequestException("Language " + language.canonicalName() + " is not supported for this problem");
    }

    public Page<SubmissionDTO> getSubmissionHistory(String userEmail, Pageable pageable) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        return submissionRepository.findByUserId(user.getId(), pageable).map(s -> SubmissionDTO.from(s, true));
    }

    public Page<SubmissionDTO> getUserSubmissions(Long userId, Pageable pageable, boolean isAdmin, String requesterEmail) {
        if (!isAdmin) {
            User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + requesterEmail));
            if (!requester.getId().equals(userId)) {
                throw new AccessDeniedException("Cannot view another user's submissions");
            }
        }
        return submissionRepository.findByUserId(userId, pageable).map(s -> SubmissionDTO.from(s, true));
    }

    public SubmissionDTO getSubmission(Long id, String requesterEmail, boolean isAdmin) {
        Submission s = submissionRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + id));
        if (!isAdmin) {
            if (requesterEmail == null || s.getUser() == null || !requesterEmail.equalsIgnoreCase(s.getUser().getEmail())) {
                throw new AccessDeniedException("Cannot view another user's submission");
            }
        }
        return SubmissionDTO.from(s, true);
    }

    public Page<SubmissionDTO> getProblemSubmissions(Long problemId, Pageable pageable, boolean isAdmin) {
        if (!isAdmin) {
            throw new AccessDeniedException("Admin only");
        }
        return submissionRepository.findByProblemId(problemId, pageable).map(s -> SubmissionDTO.from(s, true));
    }

    /** Current user's accepted submissions (distinct problems solved). */
    public java.util.List<SubmissionDTO> getSolved(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        return submissionRepository.findByUserIdAndVerdict(user.getId(), Verdict.ACCEPTED).stream()
            .map(s -> SubmissionDTO.from(s, true)).toList();
    }
}
