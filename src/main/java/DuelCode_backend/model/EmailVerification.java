package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * OTP / email verification record.
 *
 * <p>Stores a secure (BCrypt) hash of the OTP, never the plaintext value.
 * Supports REGISTRATION and LOGIN purposes. One active (unconsumed,
 * unexpired) record per email + purpose is enforced by the service layer.
 *
 * @see DuelCode_backend.service.EmailVerificationService
 */
@Entity
@Table(name = "email_verification",
    uniqueConstraints = @UniqueConstraint(name = "uk_email_verification_email_purpose", columnNames = {"email", "purpose"}),
    indexes = {
        @Index(name = "idx_email_verification_expires", columnList = "expires_at"),
        @Index(name = "idx_email_verification_user", columnList = "user_id")
    })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailVerification {

    public enum Purpose {
        REGISTRATION, LOGIN, PASSWORD_RESET
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Link to the user when the account already exists (LOGIN, PASSWORD_RESET).
     * Nullable for REGISTRATION where the account is created only after OTP verification.
     */
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 255)
    private String email;

    /**
     * BCrypt hash of the 6-digit OTP. Never plaintext.
     */
    @Column(nullable = false, length = 255)
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Purpose purpose = Purpose.REGISTRATION;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(nullable = false)
    @Builder.Default
    private int attempts = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "consumed_at")
    private LocalDateTime consumedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Returns true if the OTP has already been consumed (verified).
     */
    public boolean isConsumed() {
        return this.consumedAt != null;
    }

    /**
     * Returns true if the OTP has expired.
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(this.expiresAt);
    }

    /**
     * Returns true if the OTP is still valid (not consumed, not expired).
     */
    public boolean isValid() {
        return !isConsumed() && !isExpired();
    }
}
