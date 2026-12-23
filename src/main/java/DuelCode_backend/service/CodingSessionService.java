package DuelCode_backend.service;

import DuelCode_backend.dto.CodingSessionDTO;
import DuelCode_backend.dto.CodingSessionRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.CodingSession;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.CodingSessionRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Persists one coding session per user+problem. All mutations use the
 * authenticated user's identity; counters and active time only move forward
 * (duplicate syncs never create duplicate rows or lose tracked time).
 */
@Service
@RequiredArgsConstructor
public class CodingSessionService {

    private static final int MAX_ACTIVE_SECONDS = 86_400;

    private final CodingSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;

    @Transactional(readOnly = true)
    public CodingSessionDTO getSession(String email, Long problemId) {
        User user = requireUser(email);
        return sessionRepository.findByUserIdAndProblemId(user.getId(), problemId)
            .map(CodingSessionDTO::from).orElse(null);
    }

    @Transactional
    public CodingSessionDTO sync(String email, CodingSessionRequest request) {
        if (request == null || request.getProblemId() == null) {
            throw new InvalidRequestException("problemId is required.");
        }
        User user = requireUser(email);
        Problem problem = problemRepository.findById(request.getProblemId())
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + request.getProblemId()));
        CodingSession session = sessionRepository.findByUserIdAndProblemId(user.getId(), problem.getId())
            .orElseGet(() -> CodingSession.builder()
                .user(user)
                .problem(problem)
                .startedAt(request.getStartedAt())
                .activeSeconds(0)
                .runCount(0)
                .submitCount(0)
                .pauseSeconds(0)
                .status("NOT_STARTED")
                .build());

        if (request.getStartedAt() != null && session.getStartedAt() == null) {
            session.setStartedAt(request.getStartedAt());
        }
        if (request.getFirstEditAt() != null) {
            session.setFirstEditAt(session.getFirstEditAt() == null
                ? request.getFirstEditAt() : min(session.getFirstEditAt(), request.getFirstEditAt()));
        }
        LocalDateTime last = request.getLastActivityAt() != null
            ? request.getLastActivityAt() : LocalDateTime.now();
        session.setLastActivityAt(session.getLastActivityAt() == null
            ? last : max(session.getLastActivityAt(), last));

        if (request.getActiveSeconds() != null) {
            int requested = Math.max(0, Math.min(MAX_ACTIVE_SECONDS, request.getActiveSeconds()));
            session.setActiveSeconds(Math.max(session.getActiveSeconds() == null ? 0 : session.getActiveSeconds(), requested));
        }
        if (request.getPauseSeconds() != null) {
            int requested = Math.max(0, Math.min(MAX_ACTIVE_SECONDS, request.getPauseSeconds()));
            session.setPauseSeconds(Math.max(session.getPauseSeconds() == null ? 0 : session.getPauseSeconds(), requested));
        }
        if (request.getRunCount() != null) {
            int requested = Math.max(0, Math.min(10_000, request.getRunCount()));
            session.setRunCount(Math.max(session.getRunCount() == null ? 0 : session.getRunCount(), requested));
        }
        if (request.getSubmitCount() != null) {
            int requested = Math.max(0, Math.min(10_000, request.getSubmitCount()));
            session.setSubmitCount(Math.max(session.getSubmitCount() == null ? 0 : session.getSubmitCount(), requested));
        }
        if (request.getPaused() != null) session.setPaused(request.getPaused());
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            session.setStatus(normalizeStatus(request.getStatus(), request.getPaused()));
        }

        return CodingSessionDTO.from(sessionRepository.save(session));
    }

    private String normalizeStatus(String status, Boolean paused) {
        String s = status.trim().toUpperCase();
        if (!s.equals("NOT_STARTED") && !s.equals("ACTIVE") && !s.equals("PAUSED") && !s.equals("COMPLETED")) {
            return Boolean.TRUE.equals(paused) ? "PAUSED" : "ACTIVE";
        }
        return s;
    }

    private User requireUser(String email) {
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }

    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }
}
