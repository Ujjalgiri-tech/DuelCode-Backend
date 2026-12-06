package DuelCode_Backend.model;

import DuelCode_Backend.Enum.*;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "problems", indexes = {
    @Index(name = "idx_problems_difficulty", columnList = "difficulty"),
    @Index(name = "idx_problems_title", columnList = "title"),
    @Index(name = "idx_problems_created_by", columnList = "created_by"),
    @Index(name = "idx_problems_module_id", columnList = "module_id"),
    @Index(name = "idx_problems_active", columnList = "active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_problems_slug", columnNames = "slug")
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

    /** URL-friendly unique slug, e.g. "arrays-sum-of-elements". */
    @Column(nullable = false, length = 220)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(length = 4000)
    private String constraints;

    @Column(length = 2000)
    private String inputFormat;

    @Column(length = 2000)
    private String outputFormat;

    /** Legacy JSON array of sample input/output; kept for backward compatibility. */
    @Column(columnDefinition = "TEXT")
    private String examples;

    /** Structured examples (public samples shown to users). */
    @OneToMany(mappedBy = "problem", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Example> exampleList = new ArrayList<>();

    @Column(name = "supported_languages", columnDefinition = "TEXT")
    private String supportedLanguages; // comma-separated canonical language identifiers

    /** Language-specific starter code keyed by canonical language name (C, CPP, JAVA, PYTHON, JAVASCRIPT). */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "problem_starter_code", joinColumns = @JoinColumn(name = "problem_id"))
    @MapKeyColumn(name = "language")
    @Column(name = "starter_code", columnDefinition = "TEXT")
    @Builder.Default
    private Map<String, String> starterCode = new HashMap<>();

    /** Free-form tags, e.g. ["arrays","two-pointers"]. */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "problem_tags", joinColumns = @JoinColumn(name = "problem_id"))
    @Column(name = "tag", length = 80)
    @Builder.Default
    private Set<String> tags = new HashSet<>();

    /** Editorial / explanation shown after solving or on demand. */
    @Column(columnDefinition = "TEXT")
    private String editorial;

    @Column(name = "time_limit")
    private Integer timeLimit; // seconds

    @Column(name = "memory_limit")
    private Integer memoryLimit; // MB

    /** Active problems are visible and judgeable; inactive are hidden. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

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
        if (this.active == null) this.active = true;
        if (this.slug == null || this.slug.isBlank()) this.slug = slugify(this.title);
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /** Builds a URL-safe slug from a title. */
    public static String slugify(String title) {
        if (title == null) return "";
        String s = title.toLowerCase(java.util.Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("(^-+)|(-+$)", "");
        return s.isEmpty() ? "problem" : s;
    }
}
