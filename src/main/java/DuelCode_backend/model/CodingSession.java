package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * Active coding-session tracker for a user/problem. One row per user+problem
 * (unique constraint prevents duplicates). activeSeconds is active coding
 * time only (paused or closed time is never counted).
 */
@Entity
@Table(name = "coding_sessions", uniqueConstraints = {
    @UniqueConstraint(name = "uk_coding_sessions_user_problem", columnNames = {"user_id", "problem_id"})
}, indexes = {
    @Index(name = "idx_coding_sessions_user", columnList = "user_id"),
    @Index(name = "idx_coding_sessions_problem", columnList = "problem_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodingSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "problem_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Problem problem;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** Time from opening the problem to the first real code edit. */
    @Column(name = "first_edit_at")
    private LocalDateTime firstEditAt;

    @Column(name = "last_activity_at")
    private LocalDateTime lastActivityAt;

    /** Active coding seconds (pauses excluded). */
    @Column(name = "active_seconds", nullable = false)
    @Builder.Default
    private Integer activeSeconds = 0;

    @Column(nullable = false)
    @Builder.Default
    private Boolean paused = false;

    /** Session status: NOT_STARTED, ACTIVE, PAUSED, COMPLETED. */
    @Column(length = 20, nullable = false)
    @Builder.Default
    private String status = "NOT_STARTED";

    @Column(name = "run_count", nullable = false)
    @Builder.Default
    private Integer runCount = 0;

    @Column(name = "submit_count", nullable = false)
    @Builder.Default
    private Integer submitCount = 0;

    @Column(name = "pause_seconds", nullable = false)
    @Builder.Default
    private Integer pauseSeconds = 0;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
        if (this.activeSeconds == null) this.activeSeconds = 0;
        if (this.runCount == null) this.runCount = 0;
        if (this.submitCount == null) this.submitCount = 0;
        if (this.pauseSeconds == null) this.pauseSeconds = 0;
        if (this.paused == null) this.paused = false;
        if (this.status == null) this.status = "NOT_STARTED";
    }
}
