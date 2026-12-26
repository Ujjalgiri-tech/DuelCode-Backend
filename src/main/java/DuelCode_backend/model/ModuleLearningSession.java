package DuelCode_backend.model;

import DuelCode_backend.Enum.LearningSessionStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Backend-owned sequential learning session for one user + one module.
 * The current question is assigned by the Python adaptive engine and changes
 * only after the backend verifies an officially evaluated ACCEPTED submission.
 */
@Entity
@Table(name = "module_learning_sessions",
    uniqueConstraints = @UniqueConstraint(name = "uk_module_learning_session_user_module",
        columnNames = {"user_id", "module_id"}),
    indexes = {
        @Index(name = "idx_module_session_user", columnList = "user_id"),
        @Index(name = "idx_module_session_module", columnList = "module_id")
    })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleLearningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Module module;

    @Enumerated(EnumType.STRING)
    @Column(name = "session_status", nullable = false, length = 20)
    @Builder.Default
    private LearningSessionStatus sessionStatus = LearningSessionStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_problem_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Problem currentProblem;

    @Column(name = "current_accepted", nullable = false)
    @Builder.Default
    private boolean currentAccepted = false;

    /** True when a custom Run produced the expected output for a sample input. */
    @Column(name = "current_run_verified")
    @Builder.Default
    private Boolean currentRunVerified = Boolean.FALSE;

    /** Null-safe read: existing rows created before this column existed store NULL. */
    public boolean isCurrentRunVerified() {
        return Boolean.TRUE.equals(currentRunVerified);
    }

    /** 1-based position of the currently assigned question in this session. */
    @Column(name = "question_number", nullable = false)
    @Builder.Default
    private int questionNumber = 1;

    @Column(name = "current_assigned_at")
    private LocalDateTime currentAssignedAt;

    @Column(name = "started_at", nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.startedAt == null) this.startedAt = now;
        if (this.updatedAt == null) this.updatedAt = now;
        if (this.sessionStatus == null) this.sessionStatus = LearningSessionStatus.ACTIVE;
        if (this.questionNumber <= 0) this.questionNumber = 1;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
