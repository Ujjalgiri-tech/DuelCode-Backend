package DuelCode_backend.model;

import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.ExecutionStatus;
import DuelCode_backend.Enum.LearningLevel;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "submissions", indexes = {
    @Index(name = "idx_submissions_user", columnList = "user_id"),
    @Index(name = "idx_submissions_problem", columnList = "problem_id"),
    @Index(name = "idx_submissions_verdict", columnList = "verdict"),
    @Index(name = "idx_submissions_contest", columnList = "contest_id"),
    @Index(name = "idx_submissions_submitted_at", columnList = "submitted_at"),
    @Index(name = "idx_submissions_user_submitted", columnList = "user_id, submitted_at"),
    @Index(name = "idx_submissions_problem_verdict", columnList = "problem_id, verdict")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user; // userId

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Problem problem; // problemId

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contest_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Contest contest; // optional contest context

    @Column(name = "source_code", nullable = false, columnDefinition = "TEXT")
    private String sourceCode;

    @Column(name = "programming_language", nullable = false, length = 50)
    private String programmingLanguage;

    /** Judge0 numeric language id used at execution time (resolved at runtime). */
    @Column(name = "judge0_language_id")
    private Integer judge0LanguageId;

    @Column(name = "judge0_token", length = 255)
    private String judge0Token;

    @Enumerated(EnumType.STRING)
    @Column(name = "execution_status", nullable = false, length = 30)
    @Builder.Default
    private ExecutionStatus executionStatus = ExecutionStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Verdict verdict = Verdict.PENDING;

    @Column(name = "passed_test_cases")
    @Builder.Default
    private Integer passedTestCases = 0;

    @Column(name = "total_test_cases")
    @Builder.Default
    private Integer totalTestCases = 0;

    /** Captured compile output (not hidden test data). */
    @Column(name = "compilation_output", columnDefinition = "TEXT")
    private String compilationOutput;

    /** Captured stderr (not hidden test data). */
    @Column(columnDefinition = "TEXT")
    private String stderr;

    @Column(name = "execution_time")
    private Double executionTime; // seconds

    @Column(name = "memory_used")
    private Integer memoryUsed; // kilobytes

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        if (this.submittedAt == null) {
            this.submittedAt = LocalDateTime.now();
        }
        if (this.passedTestCases == null) this.passedTestCases = 0;
        if (this.totalTestCases == null) this.totalTestCases = 0;
    }
}
