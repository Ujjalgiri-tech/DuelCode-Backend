package DuelCode_backend.model;

import DuelCode_backend.Enum.Verdict;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * One Judge0-evaluated attempt snapshot linked to its Submission. Created by
 * AdaptiveLearningService when a submission finishes evaluation; unique on
 * submission_id so recomputation never duplicates an attempt. This is a
 * derived learning record — the authoritative execution data stays in
 * submissions/submission_results and is never overwritten.
 */
@Entity
@Table(name = "learning_attempts", uniqueConstraints = {
    @UniqueConstraint(name = "uk_learning_attempts_submission", columnNames = "submission_id")
}, indexes = {
    @Index(name = "idx_learning_attempts_user", columnList = "user_id"),
    @Index(name = "idx_learning_attempts_problem", columnList = "problem_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false, unique = true)
    private Submission submission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private LearningSession session;

    /** Passed test cases / total test cases for this submission, 0..1. */
    @Column(nullable = false)
    @Builder.Default
    private Double accuracy = 0.0;

    /** Attempt number for this problem (1-based, in submission order). */
    @Column(nullable = false)
    @Builder.Default
    private Integer attempts = 1;

    @Column(name = "execution_time")
    private Double executionTime; // seconds

    @Column(name = "memory_used")
    private Integer memoryUsed; // kilobytes

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Verdict verdict;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
