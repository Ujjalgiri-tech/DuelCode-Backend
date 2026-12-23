package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Per-user level assignment tracking.
 * One user cannot receive duplicate level numbers.
 * Historical assignments remain unchanged.
 */
@Entity
@Table(name = "user_levels", uniqueConstraints = {
    @UniqueConstraint(name = "uk_user_levels_user_level", columnNames = {"user_id", "level_number"})
}, indexes = {
    @Index(name = "idx_user_levels_user_status", columnList = "user_id, level_status"),
    @Index(name = "idx_user_levels_question", columnList = "question_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLevel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User user;

    @Column(nullable = false)
    private Integer levelNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Problem question;

    private String difficulty; // EASY, MEDIUM, HARD as string

    @Column(nullable = false, length = 20)
    private String levelStatus; // LOCKED, AVAILABLE, IN_PROGRESS, COMPLETED, MASTERED

    @Column(length = 500)
    private String recommendationReason;

    @Column(name = "score")
    private Double score; // performance score for the level

    @Column(name = "xp_earned")
    private Integer xpEarned;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "last_evaluation_id")
    private Long lastEvaluationId;
}