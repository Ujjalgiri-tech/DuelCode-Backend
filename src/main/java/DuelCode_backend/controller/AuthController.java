package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.ChangePasswordRequest;
import DuelCode_backend.dto.FirstLoginChangePasswordRequest;
import DuelCode_backend.dto.ForgotPasswordRequest;
import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.OAuth2ExchangeRequest;
import DuelCode_backend.dto.OtpDeliveryDTO;
import DuelCode_backend.dto.OtpLoginRequest;
import DuelCode_backend.dto.OtpVerifyRequest;
import DuelCode_backend.dto.RefreshTokenRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.dto.ResendOtpRequest;
import DuelCode_backend.dto.ResetPasswordRequest;
import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.security.OAuth2HandoffService;
import DuelCode_backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/auth")
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final OAuth2HandoffService oAuth2HandoffService;

    /** Logout / token invalidation. Revokes the presented JWT by blacklisting its JTI. */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(extractToken(request));
        return ApiResponse.success();
    }

    /**
     * Register a new local user with email + password.
     * Creates an unverified account and sends an OTP. No JWT is returned;
     * the user must verify the OTP via /api/auth/verify-email before logging in.
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.success(HttpStatus.CREATED.value(), null,
            "Registration successful. An OTP has been sent to your email. Please verify to activate your account.");
    }

    /**
     * Complete OTP-based registration. Verifies the OTP, marks the email verified,
     * activates the account, and issues a JWT.
     */
    @PostMapping("/verify-email")
    public ApiResponse<AuthResponse> verifyEmail(@Valid @RequestBody OtpVerifyRequest request) {
        AuthResponse response = authService.completeRegistrationOtp(request);
        return ApiResponse.success(HttpStatus.OK.value(), response, "Email verified. Account activated and logged in.");
    }

    /** Resend an OTP for registration, login or password reset (respects cooldown). */
    @PostMapping("/resend-otp")
    public ApiResponse<OtpDeliveryDTO> resendOtp(@Valid @RequestBody ResendOtpRequest request) {
        OtpDeliveryDTO delivery = authService.resendOtp(request.getEmail(), request.getPurpose());
        return ApiResponse.success(HttpStatus.OK.value(), delivery, delivery.getMessage());
    }

    /** Login with email-or-username + password. Requires email-verified, active account. */
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    /**
     * Step 1 of email OTP login: sends an OTP to the user's registered email.
     * The account must exist, be active, and be email-verified.
     */
    @PostMapping("/request-login-otp")
    public ApiResponse<Void> requestLoginOtp(@Valid @RequestBody OtpLoginRequest request) {
        authService.requestLoginOtp(request.getEmail());
        return ApiResponse.success(HttpStatus.OK.value(), null, "An OTP has been sent to your email.");
    }

    /**
     * Step 2 of email OTP login: verifies the OTP and returns a JWT.
     * Consumes the OTP record.
     */
    @PostMapping("/verify-login-otp")
    public ApiResponse<AuthResponse> verifyLoginOtp(@Valid @RequestBody OtpVerifyRequest request) {
        AuthResponse response = authService.verifyLoginOtp(request.getEmail(), request.getOtp());
        return ApiResponse.success(HttpStatus.OK.value(), response, "OTP verified. Logged in.");
    }

    /** Step 1 of password reset: sends a reset OTP when an active account exists. */
    @PostMapping("/forgot-password")
    public ApiResponse<OtpDeliveryDTO> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        OtpDeliveryDTO delivery = authService.requestPasswordReset(request.getEmail());
        return ApiResponse.success(HttpStatus.OK.value(), delivery, delivery.getMessage());
    }

    /** Public polling endpoint for the status of an OTP email delivery. */
    @GetMapping("/otp-delivery/{requestId}")
    public ApiResponse<OtpDeliveryDTO> otpDeliveryStatus(@PathVariable String requestId) {
        OtpDeliveryDTO delivery = authService.getOtpDeliveryStatus(requestId);
        return ApiResponse.success(HttpStatus.OK.value(), delivery, delivery.getMessage());
    }

    /** Step 2 of password reset: verify OTP and set the new password. */
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.success(HttpStatus.OK.value(), null,
            "Password reset successful. You can now sign in with your new password.");
    }

    /**
     * Exchange a single-use OAuth2 handoff code (issued by the OAuth2 success
     * handler) for the DuelCode JWT + user profile. The code is removed on
     * first use, so replays are rejected.
     */
    @PostMapping("/oauth2/exchange")
    public ApiResponse<AuthResponse> exchangeOAuth2Code(@Valid @RequestBody OAuth2ExchangeRequest request) {
        String jwt = oAuth2HandoffService.consume(request.getCode());
        if (jwt == null) {
            throw new InvalidRequestException("Invalid or expired sign-in code");
        }
        return ApiResponse.success(authService.authenticateOAuth2HandoffToken(jwt));
    }

    /** Refresh an access token. */
    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refresh(request.getRefreshToken());
        return ApiResponse.success(HttpStatus.OK.value(), response, "Token refreshed.");
    }

    /** Change the authenticated user's password. Requires current password. */
    @PostMapping("/change-password")
    public ApiResponse<AuthResponse> changePassword(Authentication authentication,
                                                    @Valid @RequestBody ChangePasswordRequest request) {
        String email = authentication.getName();
        if (email == null || email.isBlank()) {
            throw new ResourceNotFoundException("User not found");
        }
        AuthResponse response = authService.changePassword(email, request);
        return ApiResponse.success(HttpStatus.OK.value(), response, "Password changed successfully.");
    }

    /**
     * First-login password change for accounts flagged mustChangePassword
     * (e.g. the dev admin bootstrap account). Public by design: those accounts
     * cannot obtain a JWT until the password is rotated, so the current
     * password is verified here instead of a bearer token.
     */
    @PostMapping("/change-password-on-first-login")
    public ApiResponse<AuthResponse> changePasswordOnFirstLogin(
            @Valid @RequestBody FirstLoginChangePasswordRequest request) {
        AuthResponse response = authService.changePasswordOnFirstLogin(request);
        return ApiResponse.success(HttpStatus.OK.value(), response, "Password changed successfully.");
    }

    /** Returns the currently authenticated user's non-sensitive profile. */
    @GetMapping("/me")
    public ApiResponse<UserDTO> me(Authentication authentication) {
        String userEmail = authentication.getName();
        User user = userRepository.findByEmailWithRoles(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + userEmail));
        return ApiResponse.success(UserDTO.from(user));
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
