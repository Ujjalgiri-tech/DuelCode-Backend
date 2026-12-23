package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * OTP challenge record (one active challenge per email + purpose).
 *
 * <p>Stores a BCrypt hash of the OTP, never the plaintext value in production.
 * Supports REGISTRATION, LOGIN, PASSWORD_RESET and EMAIL_CHANGE purposes.
 * Purpose separation is enforced by every verification method: an OTP created
 * for one purpose cannot verify another purpose.
 *
 * <p>When local development visibility is explicitly enabled (dev/local
 * profile + otp.dev-exposure.enabled=true), the plaintext code is also stored
 * in {@link #devOtpCode} for local inspection. That column stays NULL in
 * production.
 *
 * @see DuelCode_backend.service.EmailVerificationService
 */
@Entity
@Table(name = "email_verification",
    uniqueConstraints = @UniqueConstraint(name = "uk_email_verification_email_purpose", columnNames = {"email", "purpose"}),
    indexes = {
        @Index(name = "idx_email_verification_expires", columnList = "expires_at"),
        @Index(name = "idx_email_verification_user", columnList = "user_id"),
        @Index(name = "idx_email_verification_lookup", columnList = "email, purpose, consumed_at, expires_at"),
        @Index(name = "idx_email_verification_status", columnList = "consumed_at")
    })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailVerification {

    public enum Purpose {
        REGISTRATION, LOGIN, PASSWORD_RESET, EMAIL_CHANGE
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Link to the user when the account already exists (LOGIN, PASSWORD_RESET,
     * EMAIL_CHANGE, and REGISTRATION after the pending user row is created).
     */
    @Column(name = "user_id")
    private Long userId;

    /** For EMAIL_CHANGE this is the NEW email address being verified. */
    @Column(nullable = false, length = 255)
    private String email;

    /** BCrypt hash of the 6-digit OTP. Never plaintext in production. */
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

    /**
     * Development-only plaintext OTP for local database inspection.
     * Always NULL unless a dev/local profile AND otp.dev-exposure.enabled=true.
     */
    @Column(name = "dev_otp_code", length = 10)
    private String devOtpCode;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public boolean isConsumed() {
        return this.consumedAt != null;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(this.expiresAt);
    }

    public boolean isValid() {
        return !isConsumed() && !isExpired();
    }
}
