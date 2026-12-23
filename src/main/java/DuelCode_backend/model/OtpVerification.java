package DuelCode_backend.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Audit record for OTP verification activity.
 *
 * <p>Keeps a historical trail of successful verifications, incorrect codes,
 * expired codes, reused codes and exceeded attempt limits. It stores only
 * safe metadata and a short failure description, never the OTP value or hash.
 */
@Entity
@Table(name = "otp_verification", indexes = {
    @Index(name = "idx_otp_verification_otp", columnList = "otp_id"),
    @Index(name = "idx_otp_verification_email", columnList = "email"),
    @Index(name = "idx_otp_verification_purpose", columnList = "purpose"),
    @Index(name = "idx_otp_verification_status", columnList = "status"),
    @Index(name = "idx_otp_verification_attempted", columnList = "attempted_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpVerification {

    public enum Status {
        SUCCESS,
        INCORRECT,
        EXPIRED,
        REUSED,
        ATTEMPTS_EXCEEDED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifier of the OTP challenge that was checked. */
    @Column(name = "otp_id")
    private Long otpId;

    @Column(nullable = false, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private EmailVerification.Purpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(name = "attempted_at", nullable = false)
    private LocalDateTime attemptedAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    /** Safe, non-sensitive explanation such as "Incorrect OTP". */
    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @PrePersist
    protected void onCreate() {
        if (this.attemptedAt == null) {
            this.attemptedAt = LocalDateTime.now();
        }
    }
}
