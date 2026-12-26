package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Public status of an OTP email request. Contains no OTP and no account data. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpDeliveryDTO {
    private String requestId;
    private String status; // ACCEPTED, PROCESSING, SENT, FAILED
    private String purpose;
    private String message;
    /** Safe error code when status is FAILED. */
    private String errorCode;
    /** Seconds to wait before requesting another code. */
    private Long retryAfterSeconds;
    /** Seconds until the stored OTP expires. */
    private Long expiresInSeconds;
    private LocalDateTime updatedAt;
}
