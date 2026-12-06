package DuelCode_Backend.model;

import DuelCode_Backend.Enum.*;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A test case for a problem. Public sample test cases ({@code isSample=true}) may
 * be shown to users; hidden test cases ({@code isSample=false}) are NEVER exposed
 * through public problem APIs and are used only by the backend during evaluation.
 */
@Entity
@Table(name = "test_cases", indexes = {
    @Index(name = "idx_test_cases_problem_id", columnList = "problem_id"),
    @Index(name = "idx_test_cases_problem_sample", columnList = "problem_id, is_sample")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(columnDefinition = "TEXT")
    private String input;

    @Column(columnDefinition = "TEXT")
    private String expectedOutput;

    @Column(name = "is_sample", nullable = false)
    private boolean isSample;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
