package DuelCode_Backend.service;

import DuelCode_Backend.dto.ContestDTO;
import DuelCode_Backend.dto.ContestRequest;
import DuelCode_Backend.exception.ContestException;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.*;
import DuelCode_Backend.Enum.*;
import DuelCode_Backend.repository.ContestRepository;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContestService {

    private final ContestRepository contestRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;

    public Page<ContestDTO> getContests(Pageable pageable) {
        return contestRepository.findAll(pageable).map(ContestDTO::from);
    }

    public Page<ContestDTO> getContestsByStatus(ContestStatus status, Pageable pageable) {
        return contestRepository.findByStatus(status, pageable).map(ContestDTO::from);
    }

    public ContestDTO getContest(Long id) {
        return ContestDTO.from(findEntity(id));
    }

    public Contest findEntity(Long id) {
        return contestRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Contest not found with id: " + id));
    }

    @Transactional
    public ContestDTO createContest(ContestRequest request, String createdByEmail) {
        validateTimes(request.getStartTime(), request.getEndTime());
        User createdBy = createdByEmail == null ? null
            : userRepository.findByEmail(createdByEmail).orElse(null);

        Contest contest = Contest.builder()
            .title(request.getTitle())
            .description(request.getDescription())
            .startTime(request.getStartTime())
            .endTime(request.getEndTime())
            .status(ContestStatus.UPCOMING)
            .createdBy(createdBy)
            .problems(new HashSet<>(resolveProblems(request.getProblemIds())))
            .participants(new HashSet<>())
            .build();
        Contest saved = contestRepository.save(contest);
        return ContestDTO.from(saved);
    }

    @Transactional
    public ContestDTO updateContest(Long id, ContestRequest request) {
        Contest contest = findEntity(id);
        validateTimes(request.getStartTime(), request.getEndTime());
        contest.setTitle(request.getTitle());
        contest.setDescription(request.getDescription());
        contest.setStartTime(request.getStartTime());
        contest.setEndTime(request.getEndTime());
        if (request.getProblemIds() != null) {
            contest.setProblems(new HashSet<>(resolveProblems(request.getProblemIds())));
        }
        return ContestDTO.from(contestRepository.save(contest));
    }

    @Transactional
    public ContestDTO updateStatus(Long id, ContestStatus status) {
        Contest contest = findEntity(id);
        contest.setStatus(status);
        return ContestDTO.from(contestRepository.save(contest));
    }

    @Transactional
    public void deleteContest(Long id) {
        if (!contestRepository.existsById(id)) {
            throw new ResourceNotFoundException("Contest not found with id: " + id);
        }
        contestRepository.deleteById(id);
    }

    /** Register current user for a contest (participation). */
    @Transactional
    public ContestDTO register(Long contestId, String userEmail) {
        Contest contest = findEntity(contestId);
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));

        if (contest.effectiveStatus(LocalDateTime.now()) == ContestStatus.CANCELLED
            || contest.getStatus() == ContestStatus.CANCELLED) {
            throw new ContestException("Contest is cancelled");
        }
        if (contest.effectiveStatus(LocalDateTime.now()) == ContestStatus.ENDED) {
            throw new ContestException("Contest has ended; registration is closed");
        }
        // already registered -> idempotent
        boolean already = contest.getParticipants().stream()
            .anyMatch(p -> p.getId() != null && p.getId().equals(user.getId()));
        if (!already) {
            contest.getParticipants().add(user);
            contest = contestRepository.save(contest);
        }
        return ContestDTO.from(contest);
    }

    /** Unregister current user. */
    @Transactional
    public ContestDTO unregister(Long contestId, String userEmail) {
        Contest contest = findEntity(contestId);
        User user = userRepository.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        contest.getParticipants().removeIf(p -> p.getId() != null && p.getId().equals(user.getId()));
        return ContestDTO.from(contestRepository.save(contest));
    }

    public boolean isRegistered(Long contestId, Long userId) {
        Contest contest = findEntity(contestId);
        return contest.getParticipants().stream().anyMatch(p -> p.getId() != null && p.getId().equals(userId));
    }

    public List<User> getParticipants(Long contestId) {
        return List.copyOf(findEntity(contestId).getParticipants());
    }

    private void validateTimes(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new ContestException("endTime must be after startTime");
        }
    }

    private List<Problem> resolveProblems(List<Long> problemIds) {
        if (problemIds == null || problemIds.isEmpty()) {
            return List.of();
        }
        List<Problem> problems = problemRepository.findAllById(problemIds);
        if (problems.size() != problemIds.size()) {
            throw new ResourceNotFoundException("One or more problems not found: " + problemIds);
        }
        return problems;
    }
}
