package DuelCode_backend.service;

import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.OtpVerification;
import DuelCode_backend.repository.OtpVerificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Records safe OTP verification audit events. Never stores OTP values/hashes.
 */
@Service
@RequiredArgsConstructor
public class OtpAuditService {

    private final OtpVerificationRepository otpVerificationRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long otpId, String email, EmailVerification.Purpose purpose,
                       OtpVerification.Status status, String failureReason, LocalDateTime verifiedAt) {
        OtpVerification audit = OtpVerification.builder()
            .otpId(otpId)
            .email(email)
            .purpose(purpose)
            .status(status)
            .failureReason(failureReason)
            .verifiedAt(verifiedAt)
            .attemptedAt(LocalDateTime.now())
            .build();
        otpVerificationRepository.save(audit);
    }

    @Transactional(readOnly = true)
    public java.util.List<OtpVerification> findByEmail(String email) {
        return otpVerificationRepository.findByEmailOrderByAttemptedAtDesc(email);
    }

    @Transactional(readOnly = true)
    public java.util.List<OtpVerification> findByOtpId(Long otpId) {
        return otpVerificationRepository.findByOtpIdOrderByAttemptedAtDesc(otpId);
    }
}
