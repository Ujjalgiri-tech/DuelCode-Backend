package DuelCode_backend.model;

import DuelCode_backend.Enum.OtpDeliveryStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Delivery status for a single OTP email request. Stores no OTP value or hash
 * and no email address, so polling by the opaque requestId never exposes
 * account information. The challenge itself stays in email_verification.
 */
@Entity
@Table(name = "otp_deliveries",
    uniqueConstraints = @UniqueConstraint(name = "uk_otp_deliveries_request", columnNames = "request_id"),
    indexes = {
        @Index(name = "idx_otp_deliveries_status", columnList = "status"),
        @Index(name = "idx_otp_deliveries_created", columnList = "created_at")
    })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    @Column(nullable = false, length = 40)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OtpDeliveryStatus status = OtpDeliveryStatus.ACCEPTED;

    /** Safe internal error code; never a raw SMTP/exception message. */
    @Column(name = "error_code", length = 60)
    private String errorCode;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = OtpDeliveryStatus.ACCEPTED;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
