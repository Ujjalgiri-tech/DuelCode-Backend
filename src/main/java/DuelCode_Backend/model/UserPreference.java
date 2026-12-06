package DuelCode_Backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Per-user preferences: theme, default language, editor font size, editor
 * theme, notifications, privacy. Persisted backend-side; NOT security-sensitive.
 */
@Entity
@Table(name = "user_preferences")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "default_language", length = 50)
    @Builder.Default
    private String defaultLanguage = "python";

    @Column(name = "editor_font_size")
    @Builder.Default
    private Integer editorFontSize = 14;

    @Column(name = "editor_theme", length = 20)
    @Builder.Default
    private String editorTheme = "system";

    @Column(name = "theme", length = 20)
    @Builder.Default
    private String theme = "system";

    @Column(name = "email_notifications")
    @Builder.Default
    private Boolean emailNotifications = true;

    @Column(name = "challenge_notifications")
    @Builder.Default
    private Boolean challengeNotifications = true;

    @Column(name = "submission_notifications")
    @Builder.Default
    private Boolean submissionNotifications = true;

    @Column(name = "newsletter")
    @Builder.Default
    private Boolean newsletter = false;

    @Column(name = "profile_visibility", length = 20)
    @Builder.Default
    private String profileVisibility = "public";

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() { this.updatedAt = LocalDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { this.updatedAt = LocalDateTime.now(); }
}
