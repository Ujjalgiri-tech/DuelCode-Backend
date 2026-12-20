package DuelCode_backend.model;

import DuelCode_backend.Enum.AssessmentType;
import DuelCode_backend.Enum.LearningSessionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A guided learning session: either the one-time INITIAL_ASSESSMENT that
 * establishes a starting level, or an ongoing ADAPTIVE_LEARNING session
 * driven by next-question recommendations.
 */
@Entity
@Table(name = "learning_sessions", indexes = {
    @Index(name = "idx_learning_sessions_user", columnList = "user_id"),
    @Index(name = "idx_learning_sessions_status", columnList = "session_status")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_status", nullable = false, length = 20)
    @Builder.Default
    private LearningSessionStatus sessionStatus = LearningSessionStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_type", nullable = false, length = 30)
    @Builder.Default
    private AssessmentType assessmentType = AssessmentType.ADAPTIVE_LEARNING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "session", fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    private List<LearningAttempt> learningAttempts;

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) this.startedAt = LocalDateTime.now();
        if (this.sessionStatus == null) this.sessionStatus = LearningSessionStatus.ACTIVE;
        if (this.assessmentType == null) this.assessmentType = AssessmentType.ADAPTIVE_LEARNING;
    }
}
