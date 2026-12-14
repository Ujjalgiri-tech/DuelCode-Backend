package DuelCode_backend.model;

import DuelCode_backend.Enum.LearningLevel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Adaptive-learning profile for one user. Aggregates are recomputed from the
 * user's real Judge0-evaluated submissions (see AdaptiveLearningService);
 * this table is the persisted snapshot so dashboards/reads stay cheap.
 * Additive table only — no existing records are altered.
 */
@Entity
@Table(name = "user_skill_profiles", uniqueConstraints = {
    @UniqueConstraint(name = "uk_user_skill_profiles_user", columnNames = "user_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSkillProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "overall_level", nullable = false, length = 20)
    @Builder.Default
    private LearningLevel overallLevel = LearningLevel.BEGINNER;

    /** Accepted / completed submissions, 0..1 (0 when no completed submissions). */
    @Column(name = "overall_accuracy")
    @Builder.Default
    private Double overallAccuracy = 0.0;

    /** Passed test cases / total test cases across all completed submissions, 0..1. */
    @Column(name = "test_case_accuracy")
    @Builder.Default
    private Double testCaseAccuracy = 0.0;

    /** Weighted 0..100 skill score (see AdaptiveLearningService scoring). */
    @Column(name = "overall_skill_score")
    @Builder.Default
    private Double overallSkillScore = 0.0;

    @Column(name = "assessment_completed", nullable = false)
    @Builder.Default
    private Boolean assessmentCompleted = false;

    @Column(name = "total_submissions")
    @Builder.Default
    private Integer totalSubmissions = 0;

    @Column(name = "completed_submissions")
    @Builder.Default
    private Integer completedSubmissions = 0;

    @Column(name = "accepted_submissions")
    @Builder.Default
    private Integer acceptedSubmissions = 0;

    @Column(name = "problems_solved")
    @Builder.Default
    private Integer problemsSolved = 0;

    @Column(name = "compilation_errors")
    @Builder.Default
    private Long compilationErrors = 0L;

    @Column(name = "runtime_errors")
    @Builder.Default
    private Long runtimeErrors = 0L;

    @Column(name = "avg_execution_time")
    private Double avgExecutionTime; // seconds, accepted submissions

    @Column(name = "avg_memory_used")
    private Double avgMemoryUsed; // kilobytes, accepted submissions

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.overallLevel == null) this.overallLevel = LearningLevel.BEGINNER;
        if (this.assessmentCompleted == null) this.assessmentCompleted = false;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
