package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI question generation tracking.
 * Tracks generated/recommended questions and their validation status.
 */
@Entity
@Table(name = "ai_question_generations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIQuestionGeneration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "level_id", nullable = false)
    private UserLevel level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "generated_question_id")
    private Problem generatedQuestion;

    @Column(length = 100)
    private String modelIdentifier; // e.g. "gpt-4o", "claude-3.5"

    @Column(length = 20)
    private String validationStatus; // VALID, INVALID, PENDING, REJECTED

    @Column(columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "validated_at")
    private LocalDateTime validatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.validatedAt = LocalDateTime.now();
    }
}