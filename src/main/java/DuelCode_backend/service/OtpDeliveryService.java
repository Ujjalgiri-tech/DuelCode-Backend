package DuelCode_backend.service;

import DuelCode_backend.Enum.OtpDeliveryStatus;
import DuelCode_backend.dto.OtpDeliveryDTO;
import DuelCode_backend.exception.EmailDeliveryException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.OtpDelivery;
import DuelCode_backend.repository.OtpDeliveryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tracks OTP email delivery as a state machine: ACCEPTED -> PROCESSING -> SENT
 * or FAILED. The plaintext OTP is only held in memory for the queued task and
 * is never logged or persisted here. When async is enabled, dispatch starts
 * only after the caller's OTP transaction commits, on the bounded mailExecutor.
 * Failures are persisted on the delivery row instead of being lost silently.
 */
@Service
public class OtpDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(OtpDeliveryService.class);
    public static final long RESEND_COOLDOWN_SECONDS = 60;

    private final OtpDeliveryRepository deliveryRepository;
    private final EmailService emailService;
    private final ThreadPoolTaskExecutor mailExecutor;
    private final TransactionTemplate txTemplate;
    private final boolean asyncEnabled;
    private final int otpExpirationMinutes;

    public OtpDeliveryService(OtpDeliveryRepository deliveryRepository,
                              EmailService emailService,
                              @Qualifier("mailExecutor") ThreadPoolTaskExecutor mailExecutor,
                              PlatformTransactionManager transactionManager,
                              @Value("${otp.delivery.async:true}") boolean asyncEnabled,
                              @Value("${otp.expiration-minutes:5}") int otpExpirationMinutes) {
        this.deliveryRepository = deliveryRepository;
        this.emailService = emailService;
        this.mailExecutor = mailExecutor;
        this.txTemplate = new TransactionTemplate(transactionManager);
        this.asyncEnabled = asyncEnabled;
        this.otpExpirationMinutes = Math.max(1, otpExpirationMinutes);
    }

    /** Creates a delivery row and schedules (or performs) the SMTP send. */
    public OtpDeliveryDTO dispatch(String email, String otp, String purpose, LocalDateTime expiresAt) {
        String requestId = UUID.randomUUID().toString();
        OtpDelivery saved = deliveryRepository.save(OtpDelivery.builder()
            .requestId(requestId)
            .purpose(purpose)
            .status(OtpDeliveryStatus.ACCEPTED)
            .expiresAt(expiresAt)
            .build());

        if (!asyncEnabled) {
            return deliverInline(saved.getId(), email, otp, purpose, expiresAt);
        }

        Runnable submit = () -> enqueue(saved.getId(), email, otp, purpose, expiresAt);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // Send only after the OTP challenge and delivery row commit.
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    submit.run();
                }
            });
        } else {
            submit.run();
        }
        return toDto(saved);
    }

    /** Generic accepted response used when no email is sent (unknown email or cooldown). */
    public OtpDeliveryDTO genericAccepted(String purpose, String message, long retryAfterSeconds) {
        return OtpDeliveryDTO.builder()
            .requestId(null)
            .status(OtpDeliveryStatus.ACCEPTED.name())
            .purpose(purpose)
            .message(message)
            .retryAfterSeconds(Math.max(0, retryAfterSeconds))
            .expiresInSeconds((long) otpExpirationMinutes * 60)
            .updatedAt(LocalDateTime.now())
            .build();
    }

    public OtpDeliveryDTO acceptedWithoutTracking(String purpose, String message) {
        return OtpDeliveryDTO.builder()
            .requestId(null)
            .status(OtpDeliveryStatus.SENT.name())
            .purpose(purpose)
            .message(message)
            .retryAfterSeconds(RESEND_COOLDOWN_SECONDS)
            .expiresInSeconds((long) otpExpirationMinutes * 60)
            .updatedAt(LocalDateTime.now())
            .build();
    }

    /** Public polling endpoint; returns only status metadata for an opaque request id. */
    public OtpDeliveryDTO poll(String requestId) {
        OtpDelivery d = deliveryRepository.findByRequestId(requestId)
            .orElseThrow(() -> new ResourceNotFoundException("Delivery request not found"));
        if (d.getStatus() == OtpDeliveryStatus.ACCEPTED && d.getCreatedAt() != null
                && d.getCreatedAt().isBefore(LocalDateTime.now().minusSeconds(120))) {
            // Worker never picked up the task (for example a restart right after commit).
            d.setStatus(OtpDeliveryStatus.FAILED);
            d.setErrorCode("DELIVERY_TIMEOUT");
            d.setCompletedAt(LocalDateTime.now());
            d.setUpdatedAt(LocalDateTime.now());
            d = deliveryRepository.save(d);
        }
        return toDto(d);
    }

    private OtpDeliveryDTO deliverInline(Long id, String email, String otp, String purpose, LocalDateTime expiresAt) {
        markStatus(id, OtpDeliveryStatus.PROCESSING, null);
        try {
            emailService.sendOtp(email, otp, purpose, expiresAt);
            markStatus(id, OtpDeliveryStatus.SENT, null);
        } catch (EmailDeliveryException e) {
            markStatus(id, OtpDeliveryStatus.FAILED, classify(e.getMessage()));
        } catch (Exception e) {
            markStatus(id, OtpDeliveryStatus.FAILED, "DELIVERY_FAILED");
        }
        return deliveryRepository.findById(id).map(this::toDto)
            .orElseGet(() -> OtpDeliveryDTO.builder()
                .requestId(null).status(OtpDeliveryStatus.FAILED.name()).purpose(purpose)
                .message(messageFor(OtpDeliveryStatus.FAILED)).errorCode("DELIVERY_FAILED")
                .updatedAt(LocalDateTime.now()).build());
    }

    private void enqueue(Long id, String email, String otp, String purpose, LocalDateTime expiresAt) {
        Runnable task = () -> {
            try {
                markStatus(id, OtpDeliveryStatus.PROCESSING, null);
                emailService.sendOtp(email, otp, purpose, expiresAt);
                markStatus(id, OtpDeliveryStatus.SENT, null);
                log.info("OTP delivery completed (deliveryId={}, purpose={})", id, purpose);
            } catch (EmailDeliveryException e) {
                markStatus(id, OtpDeliveryStatus.FAILED, classify(e.getMessage()));
                log.warn("OTP delivery failed (deliveryId={}, purpose={}, code={})",
                    id, purpose, classify(e.getMessage()));
            } catch (Exception e) {
                markStatus(id, OtpDeliveryStatus.FAILED, "DELIVERY_FAILED");
                log.warn("OTP delivery failed (deliveryId={}, purpose={}, error={})",
                    id, purpose, e.getClass().getSimpleName());
            }
        };
        try {
            mailExecutor.execute(task);
        } catch (Exception e) {
            markStatus(id, OtpDeliveryStatus.FAILED, "QUEUE_FAILED");
            log.warn("OTP delivery could not be queued (deliveryId={}, error={})", id, e.getClass().getSimpleName());
        }
    }

    private void markStatus(Long id, OtpDeliveryStatus status, String errorCode) {
        try {
            txTemplate.executeWithoutResult(tx -> {
                OtpDelivery d = deliveryRepository.findById(id).orElse(null);
                if (d == null) return;
                if (d.getStatus() == OtpDeliveryStatus.SENT || d.getStatus() == OtpDeliveryStatus.FAILED) return;
                d.setStatus(status);
                d.setErrorCode(errorCode);
                d.setUpdatedAt(LocalDateTime.now());
                if (status == OtpDeliveryStatus.SENT || status == OtpDeliveryStatus.FAILED) {
                    d.setCompletedAt(LocalDateTime.now());
                }
                deliveryRepository.save(d);
            });
        } catch (Exception e) {
            log.warn("Could not persist OTP delivery status (deliveryId={}, error={})", id, e.getClass().getSimpleName());
        }
    }

    private String classify(String message) {
        String m = message == null ? "" : message.toLowerCase();
        if (m.contains("not configured")) return "SMTP_NOT_CONFIGURED";
        if (m.contains("authentication")) return "SMTP_AUTH_FAILED";
        if (m.contains("rejected") || m.contains("deliver")) return "SMTP_SEND_FAILED";
        return "DELIVERY_FAILED";
    }

    private OtpDeliveryDTO toDto(OtpDelivery d) {
        long retry = RESEND_COOLDOWN_SECONDS;
        if (d.getCreatedAt() != null) {
            long elapsed = Math.max(0, Duration.between(d.getCreatedAt(), LocalDateTime.now()).getSeconds());
            retry = Math.max(0, RESEND_COOLDOWN_SECONDS - elapsed);
        }
        long expiresIn = 0;
        if (d.getExpiresAt() != null) {
            expiresIn = Math.max(0, Duration.between(LocalDateTime.now(), d.getExpiresAt()).getSeconds());
        }
        return OtpDeliveryDTO.builder()
            .requestId(d.getRequestId())
            .status(d.getStatus().name())
            .purpose(d.getPurpose())
            .message(messageFor(d.getStatus()))
            .errorCode(d.getStatus() == OtpDeliveryStatus.FAILED ? d.getErrorCode() : null)
            .retryAfterSeconds(retry)
            .expiresInSeconds(expiresIn)
            .updatedAt(d.getUpdatedAt())
            .build();
    }

    private String messageFor(OtpDeliveryStatus status) {
        return switch (status) {
            case ACCEPTED -> "Your request was accepted. Email delivery is starting.";
            case PROCESSING -> "Your code is being sent. Please wait a moment.";
            case SENT -> "Your verification code was sent. Check your inbox and spam folder.";
            case FAILED -> "We couldn't send your email right now. Please try again later.";
        };
    }
}
