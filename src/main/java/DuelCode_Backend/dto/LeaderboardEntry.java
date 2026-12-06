package DuelCode_Backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A ranked leaderboard row. Ranking: score DESC, then total accepted
 * submissions ASC, then earliest lastAcceptedAt ASC, then userId ASC.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardEntry {

    private int rank;
    private Long userId;
    private String username;
    private String fullName;
    private long score;             // number of distinct problems solved (ACCEPTED)
    private long solvedCount;       // alias of score
    private long acceptedCount;     // total ACCEPTED submissions
    private LocalDateTime lastAcceptedAt;
}
