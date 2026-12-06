package DuelCode_Backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Cached Judge0 language metadata. Populated/refreshed from the configured
 * Judge0 instance's {@code GET /languages} endpoint; no Judge0 IDs are
 * hardcoded in application code. {@code canonicalKey} links a Judge0 language
 * to our {@code ProgrammingLanguage} canonical names when recognized.
 */
@Entity
@Table(name = "supported_languages", uniqueConstraints = {
    @UniqueConstraint(name = "uk_supported_languages_judge0_id", columnNames = "judge0_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportedLanguage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Judge0 numeric language id, as reported by the Judge0 instance. */
    @Column(name = "judge0_id", nullable = false)
    private Integer judge0Id;

    /** Judge0 display name, e.g. "Java (OpenJDK 13.0.1)". */
    @Column(nullable = false, length = 200)
    private String name;

    /** Canonical DuelCode key: C, CPP, JAVA, PYTHON, JAVASCRIPT, or null. */
    @Column(name = "canonical_key", length = 50)
    private String canonicalKey;

    /** Whether this language is currently usable on the Judge0 instance. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    /** Where this metadata came from, e.g. "JUDGE0". */
    @Column(length = 50)
    @Builder.Default
    private String source = "JUDGE0";

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() { this.updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { this.updatedAt = LocalDateTime.now(); }
}
