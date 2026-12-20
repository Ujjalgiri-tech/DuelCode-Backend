package DuelCode_backend.model;

import DuelCode_backend.Enum.Verdict;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Evaluation record for a user's level completion.
 * Stores the scoring breakdown and final verdict.
 */
@Entity
@Table(name = "level_evaluations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "level_id", nullable = false)
    private UserLevel level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id")
    private Submission submission;

    /** Correctness component of the score (0.0 - 1.0) */
    @Column(name = "correctness_score")
    private Double correctnessScore;

    /** Optimization component of the score (0.0 - 1.0) */
    @Column(name = "optimization_score")
    private Double optimizationScore;

    /** Attempts component of the score (0.0 - 1.0) */
    @Column(name = "attempts_score")
    private Double attemptsScore;

    /** Solving time component of the score (0.0 - 1.0) */
    @Column(name = "solving_time_score")
    private Double solvingTimeScore;

    /** Recent performance (sliding window) component (0.0 - 1.0) */
    @Column(name = "recent_performance_score")
    private Double recentPerformanceScore;

    /** Final composite score (0.0 - 100.0) */
    @Column(name = "final_score")
    private Double finalScore;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Verdict verdict;

    @Column(name = "execution_time_seconds")
    private Double executionTimeSeconds;

    @Column(name = "memory_used_kb")
    private Integer memoryUsedKb;

    @Column(name = "passed_test_cases")
    private Integer passedTestCases;

    @Column(name = "total_test_cases")
    private Integer totalTestCases;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "evaluated_at")
    private LocalDateTime evaluatedAt;

    @PrePersist
    @PreUpdate
    protected void onWrite() {
        this.evaluatedAt = LocalDateTime.now();
        if (this.submittedAt == null) {
            this.submittedAt = LocalDateTime.now();
        }
    }
}