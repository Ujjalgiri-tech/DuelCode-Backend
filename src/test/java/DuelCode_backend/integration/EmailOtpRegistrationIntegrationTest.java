package DuelCode_backend.integration;

import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.OtpVerifyRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ConflictException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.EmailVerificationRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.AuthService;
import DuelCode_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.DisabledException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * End-to-end OTP registration/login flow against a real database (H2).
 *
 * <p>Covers bugs that unit tests with mocked repositories cannot catch:
 * the @Modifying DELETE query, the transient-Role flush failure during
 * OTP verification, and the broken REGISTRATION resend path.
 */
@SpringBootTest
class EmailOtpRegistrationIntegrationTest {

    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired EmailVerificationRepository verificationRepository;

    /** Captures plaintext OTPs instead of sending email (no SMTP in tests). */
    @MockBean EmailService emailService;

    private RegisterRequest registerRequest(String email) {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("OTP Integration User");
        req.setEmail(email);
        req.setPassword("Secret@123");
        // username intentionally omitted -> must be auto-derived
        return req;
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest req = new LoginRequest();
        req.setIdentifier(email);
        req.setPassword(password);
        return req;
    }

    private OtpVerifyRequest verifyRequest(String email, String otp) {
        OtpVerifyRequest req = new OtpVerifyRequest();
        req.setEmail(email);
        req.setOtp(otp);
        return req;
    }

    private String capturedOtp(String email, String purpose) {
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce())
            .sendOtp(eq(email), otp.capture(), eq(purpose), any());
        return otp.getValue();
    }

    @Test
    void registerVerifyLoginFlowWorksEndToEnd() {
        String email = "otp-" + System.nanoTime() + "@example.com";

        // 1. Registration creates an UNVERIFIED user + sends an OTP
        authService.register(registerRequest(email));
        String otp = capturedOtp(email, "registration");

        Long pendingId = userRepository.findByEmail(email).orElseThrow().getId();
        User pending = userRepository.findByIdWithRoles(pendingId).orElseThrow();
        assertFalse(pending.isEmailVerified(), "must not be verified before OTP entry");
        assertNotNull(pending.getUsername(), "username must be auto-derived when omitted");
        assertTrue(pending.getRoles().stream().anyMatch(r -> "ROLE_USER".equals(r.getName())));

        // 2. Password login is blocked until the email is verified
        assertThrows(DisabledException.class,
            () -> authService.login(loginRequest(email, "Secret@123")));

        // 3. Wrong OTP is rejected and the attempt is counted
        String wrongOtp = "000000".equals(otp) ? "111111" : "000000";
        assertThrows(InvalidRequestException.class,
            () -> authService.completeRegistrationOtp(verifyRequest(email, wrongOtp)));
        EmailVerification ev = verificationRepository
            .findByEmailAndPurpose(email, EmailVerification.Purpose.REGISTRATION).orElseThrow();
        assertEquals(1, ev.getAttempts(), "wrong OTP must increment attempts");

        // 4. Resend inside the cooldown window is blocked
        assertThrows(InvalidRequestException.class,
            () -> authService.resendOtp(email, "REGISTRATION"));

        // 5. Correct OTP verifies the account and issues a JWT
        AuthResponse verified = authService.completeRegistrationOtp(verifyRequest(email, otp));
        assertNotNull(verified.getToken());
        assertTrue(verified.getToken().split("\\.").length == 3);

        User active = userRepository.findByIdWithRoles(
            userRepository.findByEmail(email).orElseThrow().getId()).orElseThrow();
        assertTrue(active.isEmailVerified());
        assertEquals("OTP Integration User", active.getFullName());
        assertTrue(active.getRoles().stream().anyMatch(r -> "ROLE_USER".equals(r.getName())),
            "ROLE_USER must survive OTP verification (no transient Role)");

        // 6. Password login works after verification
        AuthResponse login = authService.login(loginRequest(email, "Secret@123"));
        assertNotNull(login.getToken());

        // 7. Duplicate registration is rejected
        assertThrows(ConflictException.class,
            () -> authService.register(registerRequest(email)));

        // 8. Passwordless OTP login works for the verified account
        authService.requestLoginOtp(email);
        String loginOtp = capturedOtp(email, "login");
        AuthResponse otpLogin = authService.verifyLoginOtp(email, loginOtp);
        assertNotNull(otpLogin.getToken());
    }
}
