package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.EmailChangeRequest;
import DuelCode_backend.dto.EmailChangeVerifyRequest;
import DuelCode_backend.service.EmailChangeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Authenticated email change endpoints. Identity comes from SecurityContext. */
@RestController
@RequestMapping("/api/users/me/email")
@RequiredArgsConstructor
public class EmailChangeController {

    private final EmailChangeService emailChangeService;

    @PostMapping("/request")
    public ApiResponse<Void> requestEmailChange(Authentication authentication,
                                                @Valid @RequestBody EmailChangeRequest request) {
        emailChangeService.requestEmailChange(authentication.getName(), request.getNewEmail());
        return ApiResponse.success(HttpStatus.OK.value(), null,
            "Verification code sent to the new email address.");
    }

    @PostMapping("/resend")
    public ApiResponse<Void> resendEmailChange(Authentication authentication,
                                               @Valid @RequestBody EmailChangeRequest request) {
        emailChangeService.resendEmailChange(authentication.getName(), request.getNewEmail());
        return ApiResponse.success(HttpStatus.OK.value(), null,
            "A new verification code was sent to the new email address.");
    }

    @PostMapping("/verify")
    public ApiResponse<AuthResponse> verifyEmailChange(Authentication authentication,
                                                       @Valid @RequestBody EmailChangeVerifyRequest request) {
        AuthResponse response = emailChangeService.verifyEmailChange(
            authentication.getName(), request.getNewEmail(), request.getOtp());
        return ApiResponse.success(HttpStatus.OK.value(), response,
            "Email updated successfully. Your session token was refreshed.");
    }
}
