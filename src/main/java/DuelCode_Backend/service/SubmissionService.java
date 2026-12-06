package DuelCode_Backend.service;

import DuelCode_Backend.dto.SubmissionDTO;
import DuelCode_Backend.dto.SubmissionRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.Enum.ExecutionStatus;
import DuelCode_Backend.Enum.Verdict;
import DuelCode_Backend.model.Submission;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.SubmissionRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final SubmissionPersister submissionPersister;
    private final SubmissionProcessor submissionProcessor;

    /**
     * Submit source code. Validates problem/language/contest; saves PENDING;
     * kicks off ASYNCHRONOUS Judge0 evaluation. Returns immediately.
     * Execution results are NOT trusted from the frontend.
     */
    public SubmissionDTO submit(String userEmail, SubmissionRequest request) {
        Long submissionId = submissionPersister.persistPending(userEmail, request);
        submissionProcessor.processAsync(submissionId);
        Submission saved = submissionRepository.findById(submissionId)
            .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + submissionId));
        return SubmissionDTO.from(saved, true);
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
