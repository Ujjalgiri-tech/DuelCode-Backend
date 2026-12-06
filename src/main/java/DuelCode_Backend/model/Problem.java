package DuelCode_Backend.model;

import DuelCode_Backend.Enum.*;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "problems", indexes = {
    @Index(name = "idx_problems_difficulty", columnList = "difficulty"),
    @Index(name = "idx_problems_title", columnList = "title"),
    @Index(name = "idx_problems_created_by", columnList = "created_by")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Problem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(length = 2000)
    private String constraints;

    @Column(length = 2000)
    private String inputFormat;

    @Column(length = 2000)
    private String outputFormat;

    @Column(columnDefinition = "TEXT")
    private String examples; // JSON array of sample input/output

    @Column(name = "supported_languages", columnDefinition = "TEXT")
    private String supportedLanguages; // comma-separated language identifiers

    @Column(name = "time_limit")
    private Integer timeLimit; // seconds

    @Column(name = "memory_limit")
    private Integer memoryLimit; // MB

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private Module module;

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
}
