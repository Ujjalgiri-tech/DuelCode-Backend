package DuelCode_Backend.model;

import DuelCode_Backend.Enum.Verdict;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Per-test-case result of a submission. Internal record; API DTOs must NEVER
 * expose hidden test inputs or expected outputs. {@code sample} marks visible
 * (public) test cases. Actual output captured for diagnostics is not returned
 * for hidden cases.
 */
@Entity
@Table(name = "submission_results", indexes = {
    @Index(name = "idx_submission_results_submission", columnList = "submission_id"),
    @Index(name = "idx_submission_results_test_case", columnList = "test_case_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private Submission submission;

    /** Test case id (nullable for safety if the test case was removed). */
    @Column(name = "test_case_id")
    private Long testCaseId;

    /** 1-based ordinal among executed test cases. */
    @Column(name = "test_index", nullable = false)
    @Builder.Default
    private Integer testIndex = 0;

    /** Whether this test case is a public sample. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean sample = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean passed = false;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    @Builder.Default
    private Verdict verdict = Verdict.PENDING;

    /** Captured program output (not exposed for hidden cases via API). */
    @Column(name = "actual_output", columnDefinition = "TEXT")
    private String actualOutput;

    @Column(name = "execution_time")
    private Double executionTime; // seconds

    @Column(name = "memory_used")
    private Integer memoryUsed; // kilobytes

    @Column(length = 2000)
    private String message;
}
