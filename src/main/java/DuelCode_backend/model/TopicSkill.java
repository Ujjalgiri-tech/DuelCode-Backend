package DuelCode_backend.model;

import DuelCode_backend.Enum.LearningLevel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Per-topic (Module) skill snapshot for one user, recomputed from real
 * Judge0-evaluated submissions in that module.
 */
@Entity
@Table(name = "topic_skills", uniqueConstraints = {
    @UniqueConstraint(name = "uk_topic_skills_user_module", columnNames = {"user_id", "module_id"})
}, indexes = {
    @Index(name = "idx_topic_skills_module", columnList = "module_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TopicSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    /** Weighted 0..100 skill score within this topic. */
    @Column(name = "skill_score")
    @Builder.Default
    private Double skillScore = 0.0;

    /** Accepted / completed submissions in topic, 0..1. */
    @Column(name = "accuracy")
    @Builder.Default
    private Double accuracy = 0.0;

    @Column(name = "current_level", length = 20)
    private String currentLevel;

    /** Distinct problems attempted in this topic. */
    @Column(name = "questions_attempted")
    @Builder.Default
    private Integer questionsAttempted = 0;

    /** Distinct problems solved (accepted at least once) in this topic. */
    @Column(name = "questions_solved")
    @Builder.Default
    private Integer questionsSolved = 0;

    @Column(name = "total_submissions")
    @Builder.Default
    private Integer totalSubmissions = 0;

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

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onWrite() {
        this.updatedAt = LocalDateTime.now();
        if (this.currentLevel == null) this.currentLevel = LearningLevel.BEGINNER.name();
    }

    public static String levelName(Double score) {
        if (score == null) return LearningLevel.BEGINNER.name();
        if (score >= 82) return LearningLevel.EXPERT.name();
        if (score >= 65) return LearningLevel.ADVANCED.name();
        if (score >= 45) return LearningLevel.INTERMEDIATE.name();
        if (score >= 25) return LearningLevel.BASIC.name();
        return LearningLevel.BEGINNER.name();
    }
}
