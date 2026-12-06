package DuelCode_Backend.model;

import DuelCode_Backend.Enum.*;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "contests", indexes = {
    @Index(name = "idx_contests_status", columnList = "status"),
    @Index(name = "idx_contests_start", columnList = "start_time"),
    @Index(name = "idx_contests_end", columnList = "end_time")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Contest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private ContestStatus status = ContestStatus.UPCOMING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "contest_problems",
        joinColumns = @JoinColumn(name = "contest_id"),
        inverseJoinColumns = @JoinColumn(name = "problem_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"contest_id", "problem_id"})
    )
    @Builder.Default
    private Set<Problem> problems = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "contest_participants",
        joinColumns = @JoinColumn(name = "contest_id"),
        inverseJoinColumns = @JoinColumn(name = "user_id"),
        uniqueConstraints = @UniqueConstraint(columnNames = {"contest_id", "user_id"})
    )
    @Builder.Default
    private Set<User> participants = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Effective status derived from current time + admin flag, for safe checks.
     */
    public ContestStatus effectiveStatus(LocalDateTime now) {
        if (this.status == ContestStatus.CANCELLED) {
            return ContestStatus.CANCELLED;
        }
        if (this.status == ContestStatus.ENDED) {
            return ContestStatus.ENDED;
        }
        if (now.isBefore(this.startTime)) {
            return ContestStatus.UPCOMING;
        }
        if (!now.isAfter(this.endTime)) {
            return ContestStatus.RUNNING;
        }
        return ContestStatus.ENDED;
    }

    public boolean isRegistrationOpen(LocalDateTime now) {
        ContestStatus s = effectiveStatus(now);
        return s == ContestStatus.UPCOMING || s == ContestStatus.RUNNING;
    }
}
