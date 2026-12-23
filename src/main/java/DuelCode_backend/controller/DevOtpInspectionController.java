package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.OtpVerification;
import DuelCode_backend.service.EmailVerificationService;
import DuelCode_backend.service.OtpAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Local-development OTP inspection endpoint.
 *
 * <p>Available ONLY with the dev or local profile for ROLE_ADMIN. The plaintext
 * code is returned only when otp.dev-exposure.enabled=true is explicitly set
 * for that local profile; otherwise only metadata is returned. Never enabled
 * by default in production.
 */
@Profile({"dev", "local"})
@RestController
@RequestMapping("/api/dev/otp")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class DevOtpInspectionController {

    private final EmailVerificationService emailVerificationService;
    private final OtpAuditService otpAuditService;

    @GetMapping
    public ApiResponse<List<OtpRecordDto>> listRecords(@RequestParam String email) {
        boolean exposeCode = emailVerificationService.isDevExposureActive();
        List<EmailVerification> records = emailVerificationService.listVerificationRecords(email);
        List<OtpRecordDto> dtos = records.stream().map(r -> new OtpRecordDto(
            r.getId(),
            r.getUserId(),
            r.getEmail(),
            r.getPurpose().name(),
            r.getCreatedAt(),
            r.getExpiresAt(),
            r.getVerifiedAt(),
            r.getConsumedAt(),
            r.getAttempts(),
            r.isExpired(),
            r.isConsumed(),
            r.isValid(),
            exposeCode && r.getConsumedAt() == null ? r.getDevOtpCode() : null
        )).collect(Collectors.toList());
        return ApiResponse.success(HttpStatus.OK.value(), dtos, "OTP verification metadata for " + email);
    }

    @GetMapping("/audit")
    public ApiResponse<List<AuditRecordDto>> audit(@RequestParam String email) {
        List<AuditRecordDto> dtos = otpAuditService.findByEmail(email).stream().map(a -> new AuditRecordDto(
            a.getId(), a.getOtpId(), a.getPurpose() == null ? null : a.getPurpose().name(),
            a.getStatus().name(), a.getAttemptedAt(), a.getVerifiedAt(), a.getFailureReason()
        )).collect(Collectors.toList());
        return ApiResponse.success(HttpStatus.OK.value(), dtos, "OTP verification audit for " + email);
    }

    /** DTO for dev OTP inspection — no hashes; code only in explicit dev mode. */
    public record OtpRecordDto(
            Long id,
            Long userId,
            String email,
            String purpose,
            java.time.LocalDateTime createdAt,
            java.time.LocalDateTime expiresAt,
            java.time.LocalDateTime verifiedAt,
            java.time.LocalDateTime consumedAt,
            int attempts,
            boolean expired,
            boolean consumed,
            boolean valid,
            String devOtpCode
    ) {}

    public record AuditRecordDto(
            Long id,
            Long otpId,
            String purpose,
            String status,
            java.time.LocalDateTime attemptedAt,
            java.time.LocalDateTime verifiedAt,
            String failureReason
    ) {}
}
