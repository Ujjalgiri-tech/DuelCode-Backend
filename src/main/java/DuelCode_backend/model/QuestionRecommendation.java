package DuelCode_backend.model;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.RecommendationStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A persisted next-question recommendation produced by the adaptive engine.
 * Stores the human-readable reason (generated from the user's real measured
 * performance) and the weighted score so recommendations are transparent
 * and auditable. History is preserved: consumption changes status only.
 */
@Entity
@Table(name = "question_recommendations", indexes = {
    @Index(name = "idx_question_recommendations_user", columnList = "user_id"),
    @Index(name = "idx_question_recommendations_status", columnList = "status"),
    @Index(name = "idx_question_recommendations_problem", columnList = "question_id"),
    @Index(name = "idx_question_recommendations_user_status", columnList = "user_id, status"),
    @Index(name = "idx_question_recommendations_session", columnList = "session_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Problem problem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    private LearningSession session;

    @Column(name = "recommendation_reason", columnDefinition = "TEXT")
    private String recommendationReason;

    /** Weighted candidate score assigned by the engine (higher = better fit). */
    @Column(name = "recommendation_score")
    @Builder.Default
    private Double recommendationScore = 0.0;

    /** Skill/topic being evaluated, e.g. the problem's module name. */
    /** Null for the generic dashboard recommendation; set for module-scoped recommendations. */
    @Column(name = "module_id")
    private Long moduleId;

    /** Skill/topic being evaluated, e.g. the problem's module name. */
    @Column(name = "skill_being_evaluated", length = 200)
    private String skillBeingEvaluated;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Difficulty difficulty = Difficulty.EASY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RecommendationStatus status = RecommendationStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
        if (this.status == null) this.status = RecommendationStatus.PENDING;
        if (this.difficulty == null && this.problem != null) this.difficulty = this.problem.getDifficulty();
    }
}
