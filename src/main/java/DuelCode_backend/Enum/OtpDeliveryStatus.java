package DuelCode_backend.Enum;

/** Lifecycle of an OTP email delivery attempt, tracked independently of the OTP challenge. */
public enum OtpDeliveryStatus {
    ACCEPTED,
    PROCESSING,
    SENT,
    FAILED
}
