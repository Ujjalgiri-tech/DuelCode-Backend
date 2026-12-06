package DuelCode_Backend.service;

import DuelCode_Backend.dto.LeaderboardEntry;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.Contest;
import DuelCode_Backend.repository.ContestRepository;
import DuelCode_Backend.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Leaderboard. Ranks users by accepted submissions.
 *
 * <p>Scoring: score = number of DISTINCT problems with an ACCEPTED submission.
 * Consistent tie-breaking: score DESC, then total ACCEPTED count ASC, then
 * earliest lastAcceptedAt ASC, then userId ASC. Contest-specific uses only
 * submissions for that contest within its time window.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardService {

    private final SubmissionRepository submissionRepository;
    private final ContestRepository contestRepository;

    public List<LeaderboardEntry> overallLeaderboard() {
        return rank(submissionRepository.aggregateOverallAccepted());
    }

    public List<LeaderboardEntry> contestLeaderboard(Long contestId) {
        Contest contest = contestRepository.findById(contestId)
            .orElseThrow(() -> new ResourceNotFoundException("Contest not found with id: " + contestId));
        LocalDateTime start = contest.getStartTime();
        LocalDateTime end = contest.getEndTime();
        // include submissions up to contest end
        return rank(submissionRepository.aggregateContestAccepted(contestId, start, end));
    }

    private List<LeaderboardEntry> rank(List<SubmissionRepository.LeaderboardRow> rows) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (SubmissionRepository.LeaderboardRow r : rows) {
            long solved = r.getSolvedCount() == null ? 0 : r.getSolvedCount();
            entries.add(LeaderboardEntry.builder()
                .userId(r.getUserId())
                .username(r.getUsername())
                .fullName(r.getFullName())
                .score(solved)
                .solvedCount(solved)
                .acceptedCount(r.getAcceptedCount() == null ? 0 : r.getAcceptedCount())
                .lastAcceptedAt(r.getLastAcceptedAt())
                .build());
        }
        entries.sort(Comparator
            .comparingLong(LeaderboardEntry::getScore).reversed()
            .thenComparingLong(LeaderboardEntry::getAcceptedCount)
            .thenComparing(e -> e.getLastAcceptedAt() == null ? LocalDateTime.MAX : e.getLastAcceptedAt())
            .thenComparingLong(e -> e.getUserId() == null ? Long.MAX_VALUE : e.getUserId()));
        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setRank(i + 1);
        }
        return entries;
    }
}
