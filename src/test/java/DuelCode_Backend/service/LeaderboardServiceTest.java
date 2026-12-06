package DuelCode_Backend.service;

import DuelCode_Backend.model.Contest;
import DuelCode_Backend.Enum.ContestStatus;
import DuelCode_Backend.repository.ContestRepository;
import DuelCode_Backend.repository.SubmissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock ContestRepository contestRepository;

    private LeaderboardService service() { return new LeaderboardService(submissionRepository, contestRepository); }

    private SubmissionRepository.LeaderboardRow row(long userId, String name, long solved, long accepted, LocalDateTime last) {
        return new SubmissionRepository.LeaderboardRow() {
            public Long getUserId() { return userId; }
            public String getUsername() { return name; }
            public String getFullName() { return name; }
            public Long getSolvedCount() { return solved; }
            public Long getAcceptedCount() { return accepted; }
            public LocalDateTime getLastAcceptedAt() { return last; }
        };
    }

    @Test
    void overallRanksByScoreDescThenAcceptedAscThenTimeThenId() {
        LocalDateTime t = LocalDateTime.of(2024,1,1,0,0);
        when(submissionRepository.aggregateOverallAccepted()).thenReturn(List.of(
            row(2, "b", 3, 5, t),
            row(1, "a", 3, 4, t.plusHours(1)),   // same score, fewer accepted -> higher
            row(3, "c", 5, 10, t),                 // highest score -> first
            row(4, "d", 3, 4, t),                  // same as user1 solved+accepted, earlier time -> higher
            row(5, "e", 1, 1, t)
        ));
        var board = service().overallLeaderboard();
        assertEquals(5, board.size());
        assertEquals(3L, board.get(0).getUserId()); // c score5
        // tie score=3 accepted=4: user4 (t) before user1 (t+1)
        assertEquals(4L, board.get(1).getUserId());
        assertEquals(1L, board.get(2).getUserId());
        assertEquals(2L, board.get(3).getUserId()); // score3 accepted5
        assertEquals(5L, board.get(4).getUserId());
        assertEquals(1, board.get(0).getRank());
        assertEquals(5, board.get(4).getRank());
        assertEquals(board.get(0).getScore(), board.get(0).getSolvedCount());
    }

    @Test
    void contestLeaderboardUsesContestWindow() {
        Contest c = Contest.builder().id(1L).startTime(LocalDateTime.of(2024,1,1,0,0)).endTime(LocalDateTime.of(2024,1,1,3,0))
            .status(ContestStatus.ENDED).build();
        when(contestRepository.findById(1L)).thenReturn(Optional.of(c));
        when(submissionRepository.aggregateContestAccepted(eq(1L), eq(c.getStartTime()), eq(c.getEndTime())))
            .thenReturn(List.of(row(1, "a", 2, 2, c.getStartTime().plusMinutes(10))));
        var board = service().contestLeaderboard(1L);
        assertEquals(1, board.size());
        assertEquals(2L, board.get(0).getScore());
    }

    @Test
    void contestNotFound() {
        when(contestRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(DuelCode_Backend.exception.ResourceNotFoundException.class, () -> service().contestLeaderboard(99L));
    }

    @Test
    void emptyBoard() {
        when(submissionRepository.aggregateOverallAccepted()).thenReturn(List.of());
        assertTrue(service().overallLeaderboard().isEmpty());
    }
}
