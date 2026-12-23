package DuelCode_backend.repository;

import DuelCode_backend.model.Submission;
import DuelCode_backend.Enum.Verdict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Page<Submission> findByUserId(Long userId, Pageable pageable);

    List<Submission> findByUserId(Long userId);

    Page<Submission> findByProblemId(Long problemId, Pageable pageable);

    Page<Submission> findByUserIdAndProblemId(Long userId, Long problemId, Pageable pageable);

    Page<Submission> findByContestId(Long contestId, Pageable pageable);

    List<Submission> findByContestId(Long contestId);

    boolean existsByUserIdAndProblemIdAndVerdict(Long userId, Long problemId, Verdict verdict);

    List<Submission> findByUserIdAndVerdict(Long userId, Verdict verdict);

    long countByVerdict(Verdict verdict);

    // --- Leaderboard aggregation (efficient GROUP BY queries) ---

    interface LeaderboardRow {
        Long getUserId();
        String getUsername();
        String getFullName();
        Long getSolvedCount();
        Long getAcceptedCount();
        LocalDateTime getLastAcceptedAt();
    }

    @Query("""
        SELECT s.user.id AS userId,
               s.user.username AS username,
               s.user.fullName AS fullName,
               COUNT(DISTINCT s.problem.id) AS solvedCount,
               COUNT(s.id) AS acceptedCount,
               MAX(s.submittedAt) AS lastAcceptedAt
        FROM Submission s
        WHERE s.verdict = DuelCode_backend.Enum.Verdict.ACCEPTED
        GROUP BY s.user.id, s.user.username, s.user.fullName
        """)
    List<LeaderboardRow> aggregateOverallAccepted();

    @Query("""
        SELECT s.user.id AS userId,
               s.user.username AS username,
               s.user.fullName AS fullName,
               COUNT(DISTINCT s.problem.id) AS solvedCount,
               COUNT(s.id) AS acceptedCount,
               MAX(s.submittedAt) AS lastAcceptedAt
        FROM Submission s
        WHERE s.verdict = DuelCode_backend.Enum.Verdict.ACCEPTED
          AND s.contest.id = :contestId
          AND s.submittedAt BETWEEN :start AND :end
        GROUP BY s.user.id, s.user.username, s.user.fullName
        """)
    List<LeaderboardRow> aggregateContestAccepted(@Param("contestId") Long contestId,
                                                  @Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end);
}
