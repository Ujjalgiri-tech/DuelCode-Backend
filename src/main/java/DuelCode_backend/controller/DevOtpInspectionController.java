package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.service.EmailVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Dev-only OTP inspection endpoint.
 *
 * <p>Available ONLY with the {@code dev} profile and only to users with
 * {@code ROLE_ADMIN}. Never exposed in production. Never returns plaintext OTPs
 * or OTP hashes — only verification metadata (timestamps, attempt counts, purpose).
 *
 * <p>This is strictly separated from production authentication logic.
 */
@Profile("dev")
@RestController
@RequestMapping("/api/dev/otp")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class DevOtpInspectionController {

    private final EmailVerificationService emailVerificationService;

    /**
     * Lists OTP verification metadata for an email (no plaintext OTPs, no hashes).
     */
    @GetMapping
    public ApiResponse<List<OtpRecordDto>> listRecords(@RequestParam String email) {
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
            r.isValid()
        )).collect(Collectors.toList());
        return ApiResponse.success(HttpStatus.OK.value(), dtos, "OTP verification metadata for " + email);
    }

    /** DTO for dev OTP inspection — no sensitive OTP data. */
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
            boolean valid
    ) {}
}
